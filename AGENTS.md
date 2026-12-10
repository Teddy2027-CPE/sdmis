# Consignes pour les agents IA

Ce fichier s'adresse aux agents de code (Claude Code, Codex, Cursor, Copilot…). Chaque dossier a aussi son propre `AGENTS.md` : lis celui du dossier où tu travailles en plus de celui-ci.

## Le projet

Système de gestion des incidents du SDMIS de Lyon (projet scolaire 4IRC, CPE Lyon). Une opératrice déclare un incident sur l'App QG ; le service de décision propose des véhicules ; les pompiers reçoivent l'alerte sur l'App Pompier ; les véhicules remontent leur position et leur état par radio (micro:bit → passerelle → backend).

Références : spécification fonctionnelle `docs/SFD.md`, spécification technique `docs/STG.md`, choix techniques `docs/choix-techniques.md`. En cas de doute, ces documents font foi ; signale toute contradiction au lieu de trancher seul.

## Où se trouve quoi

| Dossier | Contenu |
| --- | --- |
| `contrat/` | Contrat OpenAPI, codes statut, vecteurs de test des trames radio |
| `java/` | Projet Maven parent : `commun`, `backend`, `decision`, `simulation`, `passerelle` |
| `frontend/` | App QG (Angular) |
| `mobile/` | App Pompier et App Terrain (Kotlin Multiplatform) |
| `iot/` | Firmware des micro:bit |
| `infra/` | Docker Compose, Traefik, Keycloak, OSRM, sauvegardes |
| `docs/` | SFD, STG, choix techniques |

## Règles d'architecture à ne jamais casser

1. **Le backend est seul propriétaire du schéma de la base.** Toute modification passe par une migration Flyway dans `java/backend`. Aucun autre service ne crée ni ne modifie de table.
2. **Le service de décision ne fait aucun appel HTTP** et n'expose aucun port. Il dialogue avec le backend uniquement par la base (`LISTEN/NOTIFY` sur `incident_a_traiter` et `proposition_prete`), avec un rattrapage périodique.
3. **La simulation n'écrit jamais en base** et n'a pas d'identifiants PostgreSQL. Elle passe par les mêmes interfaces que le monde réel (trames radio, API de l'App Pompier, API de l'App QG).
4. **Le backend ne sait pas si un véhicule est simulé** : aucun traitement ne doit dépendre du drapeau `simule`, sauf l'affichage.
5. **Aucun secret dans le dépôt** : mots de passe, secrets Keycloak, clés radio et comptes de service vont dans `.env` (hors dépôt). Mets à jour `.env.example` quand tu ajoutes une variable.

## Conventions communes

- API REST sous `/api/v1`, JSON.
- Dates : ISO 8601 en UTC (`2026-12-09T14:30:00Z`). Affichage en heure de Paris côté front seulement.
- Coordonnées : WGS84, `{ "lat": 45.7640, "lon": 4.8357 }` en degrés décimaux.
- Erreurs : RFC 9457 (`application/problem+json`).
- Concurrence : champ `version` sur les ressources modifiables, `409 Conflict` si la version est périmée.
- `POST` de l'App Pompier : en-tête `Idempotency-Key` obligatoire.
- Code, noms métier et documentation en français quand c'est le vocabulaire du domaine (`incident`, `caserne`, `affectation`).

## Façon de travailler

- **Contrat d'abord** : si un changement touche une route utilisée par l'équipe Mobile ou le format des trames, modifie `contrat/` dans la même pull request, avant le code.
- **Un changement transverse = une pull request** (par exemple migration + backend + service de décision).
- Ajoute ou adapte les tests avec chaque changement de code. Lance les tests du dossier modifié avant de rendre la main.
- Ne touche pas aux dossiers sans rapport avec la demande.

## Git

- **Ne crée aucun commit et ne pousse rien sans demande explicite** de la personne avec qui tu travailles.
- **N'ajoute aucune ligne `Co-Authored-By`** ni aucune autre attribution à un agent IA dans les commits ou les pull requests.
- Jamais de push direct sur `main` : une branche, puis une pull request.
- Messages de commit en français, à l'impératif, courts (« Ajouter la route de déclaration d'incident »).
