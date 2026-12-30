# SDMIS Lyon : gestion des incidents

Projet 4IRC Projet Scientifique (CPE Lyon). Système de gestion et de suivi des incidents pour le SDMIS de Lyon : déclaration des incidents, proposition automatique des moyens, suivi des véhicules par radio et notification des pompiers.

Ce dépôt contient tout le projet, avec un dossier par service. Chaque service reste un projet séparé, compilé et livré dans son propre conteneur (CDC §4.4).

## Tester l'application

App QG : <https://qg.sdmis.christopher-bondier.com>

| Identifiant | Mot de passe | Droits |
| --- | --- | --- |
| `pompier` | `pinpon` | Administrateur et opérateur : toutes les pages |

Le même compte marche aussi en local. Il est public exprès : projet scolaire, données inventées. N'y mettre aucune vraie donnée.

## Organisation

| Dossier | Contenu | Équipe |
| --- | --- | --- |
| [`contrat/`](contrat/) | Contrat OpenAPI, codes statut, vecteurs de test des trames radio | Les deux |
| [`java/common/`](java/) | Codec des trames, codes statut, DTO | Web |
| [`java/backend/`](java/) | API REST et WebSocket, migrations Flyway | Web |
| [`java/decision/`](java/) | Service de décision | Web |
| [`java/simulation/`](java/) | Simulation des incidents, des opérateurs et des pompiers | Web |
| [`passerelle/`](passerelle/) | Passerelle radio ↔ API (Python) | Mobile |
| [`frontend/`](frontend/) | App QG (Angular + Leaflet) | Web |
| [`mobile/`](mobile/) | App Pompier et App Terrain (Kotlin Multiplatform) | Mobile |
| [`iot/`](iot/) | Firmware des micro:bit et simulateur de camions | Mobile |
| [`infra/`](infra/) | Docker Compose, Traefik, Keycloak, OSRM, sauvegardes | Web |
| [`tools/`](tools/) | Outils de test : fausse passerelle | Web |
| [`docs/`](docs/) | SFD, STG, choix techniques, schéma de la base | Les deux |

## Règles d'équipe

Règles de travail, nommage des branches et convention des messages de commit : [`CONTRIBUTING.md`](CONTRIBUTING.md).

Suivi des tâches : [Kanban du projet](https://github.com/orgs/Teddy2027-CPE/projects/1), une issue par tâche (règles dans `CONTRIBUTING.md`).

## Agents IA

Les consignes pour les agents de code (Claude Code, Codex, Cursor, Copilot…) sont dans [`AGENTS.md`](AGENTS.md), et dans le `AGENTS.md` de chaque dossier.
