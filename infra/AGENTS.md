# Consignes : `infra/`

## Environnement de déploiement

Le VPS de déploiement isole le projet dans un compte dédié, `cpe-projet`, avec **Docker en mode rootless**. Conséquences :

- **Ports publiés : uniquement `127.0.0.1:20000` à `20999`**, sauf `20080` et `20443` (Traefik), qui reçoivent le trafic public de 80 et 443. Tout autre port est bloqué par le pare-feu.
- **Mémoire totale : 6 Go** pour tous les conteneurs, sur le VPS de l'équipe (choix W32). Fixe une limite à chaque service (budget dans `docs/STG.md` §9.3), et aussi dans l'application (tas de la JVM) : Docker rootless ignore ici `mem_limit`. Les 8 Go de `docs/installation.md` sont la configuration conseillée pour un serveur du client, pas celle du VPS.
- **Volumes nommés uniquement.** Un montage d'un dossier de l'hôte (`./data:/var/lib/...`) hérite de droits qui le rendent illisible dans le conteneur. Même piège avec `COPY` dans un Dockerfile, même avec `--chmod` : passer par `RUN --mount=type=bind` et `install`, comme dans `keycloak/Dockerfile`.
- Pas d'accès au socket Docker de l'hôte : Traefik utilise le socket rootless du compte.

## Règles

- **Aucun secret en clair dans les fichiers versionnés** : `.env.development` et `.env.production` sont chiffrés avec dotenvx, `.env.keys` reste hors dépôt. Tiens `.env.example` à jour : il sert aux installations chez un client, avec un `.env` classique.
- Lance Compose par `./compose.sh dev` ou `./compose.sh prod`, pas par `dotenvx run` seul : sans `--strict`, dotenvx démarre même sans la clé, avec le texte chiffré comme mot de passe.
- PostgreSQL n'est **pas** exposé hors du réseau Docker. Rôles SQL distincts : `sdmis_app` (backend), `sdmis_decision` (service de décision), `keycloak` (base dédiée de Keycloak).
- La simulation n'est pas sur le même réseau que PostgreSQL.
- Keycloak : seuls `/realms/sdmis/` et `/resources/` sont publics. Ni `/admin`, ni le realm `master`. Un client qui appelle l'API d'administration a besoin de la portée `kc-admin-api`.
- Le service de décision démarre après le backend (`depends_on` avec healthcheck), car les migrations Flyway s'appliquent au démarrage du backend.
- OSRM : préparer le graphe (`osrm-extract`, `osrm-partition`, `osrm-customize`) hors du VPS ; seul `osrm-routed` y tourne.
- **Garde `docs/installation.md` à jour** : tout changement de `infra/` qui modifie une étape d'installation (variable, port, script, ordre de démarrage) le met à jour dans la même pull request.
- Prévois des profils Compose `edge`, `data` et `compute`, pour pouvoir répartir les services sur plusieurs serveurs (`docs/installation.md` §6). Aucune adresse de service en dur : hôte de PostgreSQL et URL d'OSRM viennent du `.env`.
- **Workflows GitHub Actions** (`.github/workflows/`, modèle dans `CONTRIBUTING.md`) :
  - un seul workflow `ci.yml` pour tous les dossiers : un job par dossier, choisi par `changes` et résumé par `ci-passed` ; un workflow `release` sur les tags `v*` (à faire, #20) ;
  - cache des dépendances (`actions/setup-java`, `setup-node` et `gradle/actions/setup-gradle` avec cache), runners `ubuntu-latest` uniquement ;
  - images publiées sur ghcr.io avec le tag de version (`v0.2.0`) et `latest` ; jamais d'image publiée depuis une pull request ;
  - déploiement uniquement depuis le workflow `release`, par SSH avec la clé dédiée au compte `cpe-projet` (secret GitHub Actions), puis `./compose.sh prod pull && ./compose.sh prod up -d` (la clé de lecture est déjà sur le serveur) ;
  - actions tierces épinglées sur une version précise, permissions du `GITHUB_TOKEN` réduites au strict nécessaire (`packages: write` seulement pour la publication).
- Ne modifie rien sur un serveur sans demande explicite : ce dossier décrit l'infra, il ne l'applique pas tout seul.
