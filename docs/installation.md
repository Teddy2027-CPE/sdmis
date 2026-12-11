# Installer le système sur ses propres serveurs

Ce guide s'adresse à qui veut faire tourner le système ailleurs que sur le VPS du projet : sur un serveur unique, ou réparti sur plusieurs serveurs.

> **À tenir à jour.** Les fichiers de `infra/` sont en cours d'écriture : ce guide décrit l'installation visée. Toute modification de `infra/` qui change une étape doit modifier ce guide dans la même pull request. Les noms exacts des variables sont dans `.env.example`.

## 1. Ce qui tourne

| Service | Rôle | Doit joindre | Exposé sur Internet |
| --- | --- | --- | --- |
| Traefik | Point d'entrée HTTPS, certificats Let's Encrypt | App QG, backend, Keycloak | Oui (80, 443) |
| App QG (nginx) | Fichiers de l'application Angular | — | Par Traefik |
| Backend | API REST, WebSockets, alertes | PostgreSQL, Keycloak, OSRM, Firebase (FCM) | Par Traefik |
| Keycloak | Comptes et connexion | Sa base PostgreSQL | Par Traefik, sauf la console `/admin` |
| Service de décision | Calcul des propositions | PostgreSQL, OSRM | Non |
| PostgreSQL + PostGIS | Base `sdmis` et base `keycloak` | — | **Jamais** |
| OSRM | Temps de trajet routier | — | Non |
| Sauvegarde | `pg_dump` quotidien | PostgreSQL, un stockage hors du serveur | Non |

Hors serveur : le PC passerelle (relié au micro:bit serveur) et, en démonstration, le PC de la simulation. Ils joignent le serveur par HTTPS.

## 2. Prérequis

**Serveur** (installation sur un seul serveur) :

- Linux 64 bits, Debian 12 ou 13 conseillé ;
- 4 vCPU, **8 Go de RAM** (les conteneurs utilisent environ 4 Go, STG §9.3), 40 Go de disque ;
- Docker Engine et le plugin Docker Compose v2 ;
- une adresse IP publique fixe.

**Réseau** :

- ports **TCP 80 et 443** ouverts en entrée ;
- en sortie : `ghcr.io` (images), Let's Encrypt (certificats), `fcm.googleapis.com` (notifications) ;

**Nom de domaine** : trois enregistrements DNS `A` vers l'IP du serveur :

| Nom | Sert |
| --- | --- |
| `qg.<domaine>` | App QG |
| `api.<domaine>` | API et WebSockets |
| `auth.<domaine>` | Keycloak |

**Comptes externes** : un projet Firebase (compte de service pour les notifications de l'App Pompier).

## 3. Choisir un montage

| Montage | Quand | Section |
| --- | --- | --- |
| Un seul serveur, avec root | Cas le plus simple, conseillé | §4 |
| Un seul serveur, compte sans root | Serveur partagé, comme le VPS du projet | §4 puis §5 |
| Plusieurs serveurs | Séparer la base, ou OSRM qui consomme beaucoup de mémoire | §4 puis §6 |

## 4. Installation sur un seul serveur

1. **Installer Docker** depuis le dépôt officiel de Docker (pas le paquet `docker.io` de Debian, souvent trop ancien), puis vérifier :
   ```bash
   docker compose version
   ```
2. **Récupérer les fichiers d'infrastructure** (seul le dossier `infra/` est nécessaire sur le serveur) :
   ```bash
   git clone https://github.com/Teddy2027-CPE/sdmis.git
   cd sdmis/infra
   ```
3. **Créer le fichier de configuration** et le remplir :
   ```bash
   cp ../.env.example .env
   chmod 600 .env
   ```

   | À renseigner | Exemple ou remarque |
   | --- | --- |
   | Domaine | `sdmis.exemple.fr` (les trois sous-domaines en découlent) |
   | Adresse mail Let's Encrypt | Reçoit les avertissements d'expiration |
   | Mots de passe PostgreSQL | Un par rôle : `sdmis_app`, `sdmis_decision`, `keycloak` |
   | Compte administrateur Keycloak | Utilisé une seule fois, au premier démarrage |
   | Secrets des clients Keycloak | `passerelle`, `backend-admin` |
   | Compte de service Firebase | Chemin du fichier JSON, hors dépôt |
   | Destination des sauvegardes | Stockage hors du serveur |

   Pour générer un mot de passe : `openssl rand -base64 32`.
4. **Préparer les données d'OSRM** sur une autre machine (la préparation demande plus de mémoire que l'exécution) avec le script de `infra/`, puis copier le résultat dans le volume d'OSRM. Pour couvrir une autre zone que la métropole de Lyon, changer l'extrait OpenStreetMap de départ.
5. **Démarrer** :
   ```bash
   docker compose pull
   docker compose up -d
   ```
   Au premier démarrage, le backend crée le schéma de la base (migrations Flyway) et Keycloak importe le realm `sdmis`. Le service de décision attend que le backend soit prêt.
6. **Vérifier** :
   ```bash
   docker compose ps
   ```
   Tous les services doivent être `healthy`. Ouvrir ensuite `https://qg.<domaine>` : la page de connexion de Keycloak s'affiche, avec un certificat valide.
7. **Créer le premier administrateur.** La console de Keycloak n'est pas exposée sur Internet ; on y accède par un tunnel SSH, depuis son poste :
   ```bash
   ssh -L 8443:127.0.0.1:<port de Keycloak> utilisateur@serveur
   ```
   puis `https://localhost:8443/admin`. Créer un utilisateur avec le rôle `administrateur` ; les autres comptes se créent ensuite depuis l'App QG (UC13).
8. **Configurer la passerelle** : lui donner l'URL `https://api.<domaine>` et le secret du client `passerelle`.

## 5. Serveur sans accès root

Avec Docker en mode *rootless*, un compte ordinaire ne peut pas ouvrir les ports 80 et 443. Il faut :

- publier Traefik sur des ports au-dessus de 1024 (le projet utilise `20080` et `20443`) ;
- demander à l'administrateur du serveur une redirection `:80 → :20080` et `:443 → :20443` ;
- activer le *lingering* du compte (`loginctl enable-linger <compte>`) pour que les conteneurs redémarrent avec le serveur.

Limite connue : Traefik ne voit pas l'adresse IP réelle des visiteurs.

## 6. Plusieurs serveurs

Un découpage possible :

| Serveur | Services | Pourquoi |
| --- | --- | --- |
| Frontal | Traefik, App QG, backend, Keycloak | Seul serveur exposé sur Internet |
| Données | PostgreSQL + PostGIS, sauvegarde | Isoler les données, les sauvegarder à part |
| Calcul | Service de décision, OSRM | OSRM est le plus gourmand en mémoire |

**Règles à respecter :**

- **Réseau privé entre les serveurs.** Utiliser le réseau privé de l'hébergeur s'il en propose un ; sinon, un tunnel IPsec ou WireGuard entre serveurs. **Ne jamais ouvrir PostgreSQL (5432) ni OSRM sur Internet.**
- **PostgreSQL** : écouter uniquement sur l'adresse privée (`listen_addresses`) ; dans `pg_hba.conf`, une ligne `hostssl` par rôle et par serveur source (`sdmis_app` depuis le frontal, `sdmis_decision` depuis le calcul, `keycloak` depuis le frontal) ; TLS activé.
- **Connexion directe pour le service de décision.** Il attend les notifications de la base (`LISTEN/NOTIFY`) : pas de *pooler* en mode transaction (PgBouncer) entre lui et PostgreSQL.
- **OSRM** est appelé par le backend et par le service de décision : il doit être joignable depuis les deux serveurs, sur le réseau privé.
- **Ordre de démarrage** : base, puis backend (il applique les migrations), puis service de décision. `depends_on` ne fonctionne qu'à l'intérieur d'un même fichier Compose : entre serveurs, il faut démarrer dans cet ordre, ou compter sur le redémarrage automatique (`restart: unless-stopped`).
- Sur chaque serveur, on lance seulement ses services, avec le profil Compose correspondant :
  ```bash
  docker compose --profile donnees up -d   # serveur Données
  docker compose --profile calcul up -d    # serveur Calcul
  docker compose --profile frontal up -d   # serveur Frontal
  ```
  Les adresses des autres serveurs (hôte de PostgreSQL, URL d'OSRM) se règlent dans le `.env` de chacun.

## 7. Sauvegarde et restauration

- Un `pg_dump` est fait chaque jour ; 7 jours sont gardés, avec une copie hors du serveur.
- Restaurer :
  ```bash
  docker compose stop backend decision keycloak
  # restaurer le fichier de sauvegarde voulu avec pg_restore (script dans infra/)
  docker compose start backend decision keycloak
  ```
- Tester une restauration sur un autre serveur au moins une fois : une sauvegarde jamais restaurée n'est pas une sauvegarde.
- Le fichier `.env` et le compte de service Firebase ne sont pas dans la sauvegarde de la base : les garder dans un gestionnaire de secrets.

## 8. Mettre à jour

```bash
docker compose pull
docker compose up -d
```

Les migrations de la base s'appliquent au redémarrage du backend. Faire une sauvegarde juste avant.

## 9. En cas de problème

| Symptôme | Piste |
| --- | --- |
| Certificat invalide | DNS pas encore propagé, ou port 80 fermé (Let's Encrypt en a besoin) : `docker compose logs traefik` |
| Le service de décision ne propose rien | `docker compose logs decision` ; vérifier qu'il joint PostgreSQL et OSRM |
| Pas de temps de trajet réalistes | OSRM arrêté ou données absentes : le service passe au calcul à vol d'oiseau |
| La passerelle n'envoie rien | Secret du client `passerelle`, ou URL de l'API |
| Les pompiers ne reçoivent pas d'alerte | Compte de service Firebase absent ou invalide : `docker compose logs backend` |
