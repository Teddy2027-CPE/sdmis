# Installer le système sur ses propres serveurs

Ce guide s'adresse à qui veut faire tourner le système ailleurs que sur le VPS du projet : sur un serveur unique, ou réparti sur plusieurs serveurs.

> **À tenir à jour.** Les fichiers de `infra/` sont en cours d'écriture : ce guide décrit l'installation visée. En place aujourd'hui : Traefik, PostgreSQL, Keycloak, App QG, backend et service de décision. Pas encore là : OSRM, sauvegarde, Firebase. Toute modification de `infra/` qui change une étape doit modifier ce guide dans la même pull request. Les noms exacts des variables sont dans `.env.example`.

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

**Nom de domaine** : quatre enregistrements DNS `A` vers l'IP du serveur :

| Nom | Sert |
| --- | --- |
| `qg.<domaine>` | App QG |
| `api.<domaine>` | API et WebSockets |
| `auth.<domaine>` | Keycloak |
| `<domaine>` | Raccourci, renvoie vers l'App QG |

Les trois premières adresses se changent une par une avec `CONTROL_ROOM_HOST`, `API_HOST` et `AUTH_HOST` dans le `.env`. L'App QG et l'API n'ayant pas la même adresse, le backend doit autoriser les appels du navigateur (CORS) pour l'adresse exacte de l'App QG, et aucune autre.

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
   | Mots de passe PostgreSQL | Un pour l'administrateur `postgres`, puis un par rôle : `sdmis_app`, `sdmis_decision`, `keycloak`. Lus seulement à la création de la base |
   | Compte administrateur Keycloak | Utilisé une seule fois, au premier démarrage |
   | Secrets des clients Keycloak | `gateway`, `backend-admin` |
   | Compte de service Firebase | Fichier JSON en base64, dans `FIREBASE_ACCOUNT_BASE64`. Vide : pas de notification |
   | Alertes des pompiers | `FIREFIGHTER_MOBILIZATION_ENABLED=true` quand l'App Pompier est installée |
   | Destination des sauvegardes | Stockage hors du serveur |

   Pour générer un mot de passe : `openssl rand -hex 32`.

   Pour un premier essai, mettre l'adresse de test de Let's Encrypt dans `LETSENCRYPT_SERVER` (elle est dans `.env.example`) : le nombre de vrais certificats par semaine est limité. Ensuite, remettre la vraie adresse et supprimer les certificats de test : `docker compose rm -sf traefik && docker volume rm sdmis_certificates`.
4. **Préparer les données d'OSRM** sur une autre machine (la préparation demande plus de mémoire que l'exécution) avec le script de `infra/`, puis copier le résultat dans le volume d'OSRM. Pour couvrir une autre zone que la métropole de Lyon, changer l'extrait OpenStreetMap de départ.
5. **Démarrer** :
   ```bash
   docker compose pull
   docker compose up -d
   ```
   Tant que les images ne sont pas publiées sur ghcr.io, remplacer la première commande par `docker compose build`.

   Au premier démarrage, le backend crée le schéma de la base (migrations Flyway) et Keycloak importe le realm `sdmis` (une seule fois : modifier `realm-sdmis.json` ne change pas un realm déjà créé, voir §9 pour la page de connexion). Le service de décision attend que le backend soit prêt.
6. **Vérifier** :
   ```bash
   docker compose ps
   ```
   Tous les services doivent être `healthy`. Ouvrir ensuite `https://qg.<domaine>` : la page de connexion du SDMIS s'affiche, avec un certificat valide.
7. **Créer le premier administrateur.** La console de Keycloak n'est pas exposée sur Internet ; on y accède par un tunnel SSH. Une seule fois, sur le serveur, faire passer la connexion des administrateurs par ce tunnel :
   ```bash
   docker compose exec keycloak /opt/keycloak/bin/prepare-console.sh
   ```
   Puis, depuis son poste (le port doit être le même des deux côtés, celui de `KEYCLOAK_PORT_ADMIN`) :
   ```bash
   ssh -L 20081:127.0.0.1:20081 utilisateur@serveur
   ```
   et ouvrir `http://localhost:20081/admin/`. Le compte du `.env` est temporaire : créer un administrateur permanent dans le realm `master`, puis supprimer le premier. Ensuite, dans le realm `sdmis`, créer un utilisateur avec le rôle `administrator` ; les autres comptes se créent ensuite depuis l'App QG (UC13). **Avec de vraies données, supprimer d'abord le compte `pompier`** : c'est un administrateur de test, dont le mot de passe est public.
8. **Configurer la passerelle** : lui donner l'URL `https://api.<domaine>` et le secret du client `gateway`.

## 5. Serveur sans accès root

Avec Docker en mode *rootless*, un compte ordinaire ne peut pas ouvrir les ports 80 et 443. Il faut :

- publier Traefik sur des ports au-dessus de 1024, avec `PORT_HTTP` et `PORT_HTTPS` (le projet utilise `20080` et `20443`) ;
- indiquer le socket Docker du compte dans `DOCKER_SOCKET` (`/run/user/<uid>/docker.sock`) ;
- demander à l'administrateur du serveur une redirection `:80 → :20080` et `:443 → :20443` ;
- activer le *lingering* du compte (`loginctl enable-linger <compte>`) pour que les conteneurs redémarrent avec le serveur.

Limites connues :

- Traefik ne voit pas l'adresse IP réelle des visiteurs : la limite d'envois du formulaire de connexion est donc commune à tout le monde.
- La redirection ne vaut que pour le trafic venu d'Internet : depuis le serveur lui-même, `https://qg.<domaine>` est refusé. Les services se joignent par le réseau Docker (`http://keycloak:8080`), pas par l'adresse publique.
- Les limites de mémoire par conteneur (`mem_limit`) peuvent être ignorées. Pour le vérifier : `docker info` affiche alors `Cgroup Driver: none`. La mémoire de Keycloak est donc aussi bornée par sa JVM.

**Sur le VPS du projet**, la redirection est une table nftables à part, pilotée par l'administrateur : `sudo cpe-web ouvrir`, `sudo cpe-web fermer`, `sudo cpe-web etat`.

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
  docker compose --profile data up -d   # serveur Données
  docker compose --profile compute up -d    # serveur Calcul
  docker compose --profile edge up -d   # serveur Frontal
  ```
  Le profil passé en option remplace ceux de `COMPOSE_PROFILES`. Le plus simple est de ne laisser que le bon profil dans le `.env` de chaque serveur.
  Les adresses des autres serveurs (hôte de PostgreSQL, URL d'OSRM) se règlent aussi dans ce fichier.
- **Reste à faire** : `docker-compose.yml` ne publie pas encore PostgreSQL sur l'adresse privée et n'active pas TLS. Seul le montage sur un serveur a été essayé.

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
| Keycloak ou PostgreSQL ne devient jamais `healthy` | `docker compose logs postgres` : un mot de passe changé dans le `.env` après la création de la base n'est pas repris |
| La page de connexion n'est pas aux couleurs du SDMIS | Realm créé avant le thème : dans la console (§4), realm `sdmis`, *Realm settings*, *Themes*, choisir `sdmis` pour *Login theme* |
| Un compte n'est bloqué qu'après 30 échecs de mot de passe | Realm créé avant ce réglage : dans la console (§4), realm `sdmis`, *Realm settings*, *Security defenses*, *Brute force detection* : *Max login failures* 5, *Wait increment* 1 minute, *Max wait* 5 minutes |
| Le compte de test `pompier` n'existe pas | Realm créé avant ce compte : l'ajouter avec la commande sous ce tableau |
| « Too Many Requests » à la connexion | Trop d'envois du formulaire en même temps (limite dans `infra/docker-compose.yml`) : attendre quelques secondes |
| « Cette page de connexion a expiré » | Page restée ouverte pendant un redémarrage de Keycloak, ou adresse de connexion mise en favori : ouvrir `https://qg.<domaine>`, et garder cette adresse en favori |
| Pas de bouton « Retour à l'application » sur une page d'erreur | Realm créé avant ce bouton : dans la console (§4), realm `sdmis`, *Clients*, `control-room-app`, mettre `https://qg.<domaine>/` dans *Home URL* |
| La console de Keycloak tourne en boucle ou affiche une 404 | `prepare-console.sh` n'a pas été lancé (§4), ou le tunnel utilise un autre port |
| Le service de décision ne propose rien | `docker compose logs decision` ; vérifier qu'il joint PostgreSQL et OSRM |
| Pas de temps de trajet réalistes | OSRM arrêté ou données absentes : le service passe au calcul à vol d'oiseau |
| La passerelle n'envoie rien | Secret du client `gateway`, ou URL de l'API |
| Les pompiers ne sont pas alertés | `FIREFIGHTER_MOBILIZATION_ENABLED` n'est pas à `true` |
| L'App Pompier refuse la connexion | Realm créé avant elle : dans la console (§4), créer le client `firefighter-app` comme dans `infra/keycloak/realm-sdmis.json` |
| Les téléphones ne sonnent pas | Colonne `result` de la table `push_notification`. Compte de service Firebase absent ou invalide : `docker compose logs backend` |

Ajouter le compte `pompier` à un realm qui existe déjà, depuis `infra/` (mot de passe de l'administrateur de Keycloak demandé) :

```bash
docker compose exec keycloak /opt/keycloak/bin/kcadm.sh config credentials --server http://localhost:8080 --realm master --user admin
python3 -c "import json; print(json.dumps({'ifResourceExists': 'SKIP', 'users': [user for user in json.load(open('keycloak/realm-sdmis.json'))['users'] if user['username'] == 'pompier']}))" \
  | docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh create partialImport -r sdmis -o -f -
```
