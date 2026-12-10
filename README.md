# SDMIS Lyon : gestion des incidents

Projet 4IRC Projet Scientifique (CPE Lyon). Système de gestion et de suivi des incidents pour le SDMIS de Lyon : déclaration des incidents, proposition automatique des moyens, suivi des véhicules par radio et notification des pompiers.

Ce dépôt contient tout le projet, avec un dossier par service. Chaque service reste un projet séparé, compilé et livré dans son propre conteneur (CDC §4.4).

## Organisation

| Dossier | Contenu | Équipe |
| --- | --- | --- |
| [`contrat/`](contrat/) | Contrat OpenAPI, codes statut, vecteurs de test des trames radio | Les deux |
| [`java/commun/`](java/) | Codec des trames, codes statut, DTO | Web |
| [`java/backend/`](java/) | API REST et WebSocket, migrations Flyway | Web |
| [`java/decision/`](java/) | Service de décision | Web |
| [`java/simulation/`](java/) | Simulation des incidents et des véhicules | À attribuer |
| [`java/passerelle/`](java/) | Passerelle radio ↔ API | Mobile |
| [`frontend/`](frontend/) | App QG (Angular + Leaflet) | Web |
| [`mobile/`](mobile/) | App Pompier et App Terrain (Kotlin Multiplatform) | Mobile |
| [`iot/`](iot/) | Firmware des micro:bit | Mobile |
| [`infra/`](infra/) | Docker Compose, Traefik, Keycloak, OSRM, sauvegardes | Web |
| [`docs/`](docs/) | SFD, STG, choix techniques | Les deux |

## Règles d'équipe

- **Pas de push direct sur `main`** : tout passe par une pull request relue par au moins une autre personne.
- **Un changement transverse tient dans une seule pull request** (schéma de base, contrat d'API, format de trame).
- **On modifie `contrat/` avant le code** qui l'implémente.
- **Aucun secret dans le dépôt** : fichier `.env` hors dépôt, `.env.example` versionné.
- Messages de commit et documentation en français.

## Agents IA

Les consignes pour les agents de code (Claude Code, Codex, Cursor, Copilot…) sont dans [`AGENTS.md`](AGENTS.md), et dans le `AGENTS.md` de chaque dossier.
