# Infrastructure

Ce qui assemble et déploie tous les services :

- `docker-compose.yml` : le serveur. Traefik (certificats Let's Encrypt), PostgreSQL + PostGIS, Keycloak, App QG, backend et service de décision.
- `docker-compose.local.yml` : le poste de développement. PostgreSQL et Keycloak seulement.
- `postgres/` : création des bases et des rôles SQL. Les tables viennent des migrations du backend.
- `keycloak/` : realm `sdmis` (rôles et clients) et script de préparation de la console. `keycloak/theme/` : page de connexion ([`README`](keycloak/theme/README.md)). `keycloak/local/` : compte de démonstration, absent de l'image du serveur.
- Les images de l'App QG et des services Java viennent de `frontend/Dockerfile` et `java/Dockerfile`.

À venir :

- Préparation d'OSRM sur un extrait limité à la Métropole de Lyon, pour économiser le disque et la mémoire (choix W27).
- Scripts de sauvegarde de la base.

Les images seront publiées sur GitHub Container Registry (ghcr.io).

## Sur son poste

```bash
cd infra
./compose.sh dev up -d --build
```

| Service | Adresse | Comptes |
| --- | --- | --- |
| PostgreSQL | `localhost:5432`, base `sdmis` | `sdmis_app` ou `sdmis_decision`, mot de passe `local` |
| Keycloak | `http://localhost:8081`, realm `sdmis` | console `/admin/` : `admin`, mot de passe `local` |

L'App QG lancée sur `http://localhost:4200` peut s'y connecter avec le compte `demo-operator`, mot de passe `local-password`. Six pompiers, `demo-firefighter-1` à `demo-firefighter-6`, ont le même mot de passe. Pour les alerter : `FIREFIGHTER_MOBILIZATION_ENABLED=true` au lancement du backend. Sur une base créée avant ces comptes, tout remettre à zéro : le realm n'est importé qu'une fois. Le compte `pompier` (administrateur et opérateur), mot de passe `pinpon`, existe partout, serveur compris (`keycloak/realm-sdmis.json`). Port déjà pris : `PORT_LOCAL_POSTGRES` et `PORT_LOCAL_KEYCLOAK`. Tout remettre à zéro : `./compose.sh dev down -v`.

Il faut dotenvx et la clé de lecture : [`docs/secrets.md`](../docs/secrets.md). Sous Windows, lancer la commande dans Git Bash ou WSL.

## Sur le VPS du projet

Mêmes commandes que dans `docs/installation.md`, avec `./compose.sh prod` à la place de `docker compose` : `./compose.sh prod up -d`, `./compose.sh prod ps`. Tant que les images ne sont pas publiées (#20) : `./compose.sh prod up -d --build --remove-orphans`.

`BACKEND_PROFILES=demo` ajoute les casernes et les véhicules de démonstration. Pour repasser à une base réelle, il faut repartir d'une base vide.

## Sur un autre serveur

Pour installer le système sur d'autres serveurs : [`docs/installation.md`](../docs/installation.md). Idée de tunnel IPsec pour la passerelle (non définie) : [`docs/tunnel-passerelle.md`](../docs/tunnel-passerelle.md).
