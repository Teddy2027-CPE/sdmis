# Infrastructure

Ce qui assemble et déploie tous les services :

- `docker-compose.yml` : PostgreSQL + PostGIS, Keycloak, backend, service de décision, OSRM, App QG, Traefik.
- Traefik avec certificats Let's Encrypt.
- Realm Keycloak `sdmis` exporté en JSON.
- Préparation d'OSRM sur un extrait limité à la Métropole de Lyon.
- Scripts de sauvegarde de la base.

Les images sont publiées sur GitHub Container Registry (ghcr.io).
