# Infrastructure

Ce qui assemble et déploie tous les services :

- `docker-compose.yml` : le serveur. Traefik (certificats Let's Encrypt), PostgreSQL + PostGIS, Keycloak et une page provisoire.
- `docker-compose.local.yml` : le poste de développement. PostgreSQL et Keycloak seulement.
- `postgres/` : création des bases et des rôles SQL. Les tables viennent des migrations du backend.
- `keycloak/` : realm `sdmis` (rôles et clients) et script de préparation de la console.
- `page-provisoire/` : tient la place de l'App QG et de l'API jusqu'à leur première image.

À venir : backend, service de décision, App QG, ainsi que :

- Préparation d'OSRM sur un extrait limité à la Métropole de Lyon, pour économiser le disque et la mémoire (choix W27).
- Scripts de sauvegarde de la base.

Les images seront publiées sur GitHub Container Registry (ghcr.io).

## Sur son poste

```bash
cd infra
docker compose -f docker-compose.local.yml up -d --build
```

| Service | Adresse | Comptes |
| --- | --- | --- |
| PostgreSQL | `localhost:5432`, base `sdmis` | `sdmis_app` ou `sdmis_decision`, mot de passe `local` |
| Keycloak | `http://localhost:8081`, realm `sdmis` | console `/admin/` : `admin`, mot de passe `local` |

L'App QG lancée sur `http://localhost:4200` peut s'y connecter. Port déjà pris : `PORT_LOCAL_POSTGRES` et `PORT_LOCAL_KEYCLOAK`. Tout remettre à zéro : `docker compose -f docker-compose.local.yml down -v`.

## Sur un serveur

Pour installer le système sur d'autres serveurs : [`docs/installation.md`](../docs/installation.md). Idée de tunnel IPsec pour la passerelle (non définie) : [`docs/tunnel-passerelle.md`](../docs/tunnel-passerelle.md).
