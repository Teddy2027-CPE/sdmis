# Consignes pour les agents IA

Ce fichier s'adresse aux agents de code (Claude Code, Codex, Cursor, Copilot…). Chaque dossier a aussi son propre `AGENTS.md` : lis celui du dossier où tu travailles en plus de celui-ci.

## Le projet

Système de gestion des incidents du SDMIS de Lyon (projet scolaire 4IRC, CPE Lyon). Une opératrice déclare un incident sur l'App QG ; le service de décision propose des véhicules ; les pompiers reçoivent l'alerte sur l'App Pompier ; les véhicules remontent leur position et leur état par radio (micro:bit → passerelle → backend).

Références : spécification fonctionnelle `docs/SFD.md`, spécification technique `docs/STG.md`, choix techniques `docs/choix-techniques.md`, architecture du code `docs/architecture.md`, schéma de la base `docs/schema-base-de-donnees.md`. En cas de doute, ces documents font foi ; signale toute contradiction au lieu de trancher seul.

## Où se trouve quoi

| Dossier | Contenu |
| --- | --- |
| `contrat/` | Contrat OpenAPI, codes statut, vecteurs de test des trames radio |
| `java/` | Projet Maven parent : `common`, `backend`, `decision`, `simulation` |
| `passerelle/` | Passerelle radio ↔ API, en Python |
| `frontend/` | App QG (Angular) |
| `mobile/` | App Pompier et App Terrain (Kotlin Multiplatform) |
| `iot/` | Firmware des micro:bit et simulateur de camions |
| `infra/` | Docker Compose, Traefik, Keycloak, OSRM, sauvegardes |
| `tools/` | Outils de test (fausse passerelle, répartition des tests de la CI), en Python |
| `docs/` | SFD, STG, choix techniques, schéma de la base |

## Règles d'architecture à ne jamais casser

1. **Le backend est seul propriétaire du schéma de la base.** Toute modification passe par une migration Flyway dans `java/backend`. Aucun autre service ne crée ni ne modifie de table.
2. **Le service de décision ne fait aucun appel HTTP au backend** et n'expose aucun port. Seul appel admis : OSRM, avec repli à vol d'oiseau. Il dialogue avec le backend uniquement par la base (`LISTEN/NOTIFY` sur `incident_to_process` et `proposal_ready`), avec un rattrapage périodique.
3. **La simulation n'écrit jamais en base** et n'a pas d'identifiants PostgreSQL. Elle passe uniquement par les interfaces du monde réel (CDC §3.1, SFD §11) : les véhicules simulés par la radio (simulateur de camions dans `iot/`, relié en série à un micro:bit dédié), les opérateurs simulés par l'API de l'App QG (déclaration d'incidents), les pompiers simulés par l'API de l'App Pompier, chacun avec un compte Keycloak aux droits limités. Une partie des incidents simulés est affichée sur son interface et saisie par l'opérateur humain.
4. **Le backend ne sait pas si un véhicule est simulé** : aucun traitement ne doit dépendre du drapeau `simulated`, sauf l'affichage.
5. **Aucun secret en clair dans le dépôt** : mots de passe, secrets Keycloak, clés radio et comptes de service sont chiffrés avec dotenvx dans `infra/.env.development` et `infra/.env.production` (guide : `docs/secrets.md`). N'affiche jamais une valeur déchiffrée ni `infra/.env.keys`. Mets à jour `.env.example` quand tu ajoutes une variable.

## Conventions communes

- API REST sous `/api/v1`, JSON.
- Dates : ISO 8601 en UTC (`2026-12-09T14:30:00Z`). Affichage en heure de Paris côté front seulement.
- Coordonnées : WGS84, `{ "lat": 45.7640, "lon": 4.8357 }` en degrés décimaux.
- Erreurs : RFC 9457 (`application/problem+json`).
- Concurrence : champ `version` sur les ressources modifiables, `409 Conflict` si la version est périmée.
- `POST` de l'App Pompier : en-tête `Idempotency-Key` obligatoire.
- **Vocabulaire** : un seul nom par élément, celui du glossaire du SFD (`docs/SFD.md` §2), avec son nom anglais pour le code. Un nouveau terme s'ajoute d'abord au glossaire.
- **Aucun texte affiché en dur** : chaque texte ajouté ou modifié existe en **français et en anglais** dans la même pull request, y compris les erreurs de l'API et les libellés en base. Où l'écrire : [`docs/architecture.md`](docs/architecture.md) §2.
- **Code entièrement en anglais** (fichiers, classes, variables, tables, routes, JSON) ; documentation en français. Couches, noms et composants : [`docs/architecture.md`](docs/architecture.md).

## Façon de travailler

Les règles d'équipe (pull requests, contrat d'abord, tests, branches, messages de commit) sont dans [`CONTRIBUTING.md`](CONTRIBUTING.md) : lis-les et suis-les. En plus :

- Lance les tests du dossier modifié avant de rendre la main.
- Ne touche pas aux dossiers sans rapport avec la demande.

## Git

- **Ne crée aucun commit et ne pousse rien sans demande explicite** de la personne avec qui tu travailles.
- **N'ajoute aucune ligne `Co-Authored-By`** ni aucune autre attribution à un agent IA dans les commits ou les pull requests.
- Branches et messages de commit : voir [`CONTRIBUTING.md`](CONTRIBUTING.md).
