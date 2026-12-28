# Spécifications Techniques Générales (STG)

**Projet :** Système de gestion et de suivi des incidents pour le SDMIS de Lyon (4IRC – Projet scientifique)
**Version :** 0.2, 22/12/2026 (alignement sur le SFD v0.9 et le schéma v0.5)
**Version 0.1 :** 11/12/2026 (première version dans le dépôt : structure et décisions déjà prises)
**Sources :** SFD v0.9 (`SFD.md`), choix techniques v1.16 (`choix-techniques.md`), schéma de la base v0.5 (`schema-base-de-donnees.md`), retours du jalon (`jalon-validation.md`)

> Cette version rassemble ce qui est **décidé** dans `choix-techniques.md`, avec les numéros de section auxquels les autres documents renvoient. Ce qui n'est pas encore décidé est signalé « à définir » ou « proposition, à valider ». Le détail de chaque choix reste dans `choix-techniques.md`, qui fait foi en cas d'écart.

## Sommaire

1. Objet
2. Architecture
3. Interfaces entre les services
4. Radio
5. Données
6. Sécurité
7. Qualité
8. Intégration et déploiement continus
9. Infrastructure

---

## 1. Objet

La STG décrit **comment** le système est construit. Le **quoi** est dans le SFD.

## 2. Architecture

| Service | Technologie | Dossier |
| --- | --- | --- |
| Backend et API | Spring Boot, Java 25 (W1) | `java/backend` |
| Service de décision | Spring Boot sans couche web (W25) | `java/decision` |
| Simulation (incidents, opérateurs, pompiers) | Java (CDC §4.4) | `java/simulation` |
| Simulateur de camions | Programme relié en série à un micro:bit dédié (langage à choisir) | `iot/` |
| App QG | Angular, Leaflet, tuiles OpenStreetMap (W2 à W4) | `frontend/` |
| App Pompier, App Terrain | Kotlin Multiplatform (M1, M2) | `mobile/` |
| Firmware des micro:bit | MicroPython + module C pour AES-CCM (M4) | `iot/` |
| Passerelle | Python, pyserial (M3) | `passerelle/` |
| Base | PostgreSQL + PostGIS (W6) | `infra/` |
| Authentification | Keycloak, realm `sdmis` (C31) | `infra/` |
| Temps de trajet | OSRM, extrait de la Métropole de Lyon (W27) | `infra/` |

Monodépôt `sdmis`, un dossier par service ; chaque service exécutable a sa propre image (C2, CDC §4.4).

## 3. Interfaces entre les services

### 3.1 API REST

REST + JSON sous `/api/v1` (C10, C12). Erreurs RFC 9457 (C13). Dates ISO 8601 en UTC, coordonnées WGS84 en `lat` / `lon` (C14, C15). Verrou optimiste : champ `version`, `409 Conflict` (W13). Contrat OpenAPI écrit avant le code pour les routes de l'équipe Mobile, dans `contrat/` ; généré par springdoc pour les routes internes de l'App QG (C11).

### 3.2 Temps réel vers l'App QG

WebSocket + STOMP, un sujet par type d'objet (`/topic/incidents`, `/topic/vehicules`, `/topic/interventions`…), jeton Keycloak dans la trame `CONNECT` (W16). Les actions de l'opérateur restent en REST.

### 3.3 App Pompier

HTTPS sur la 4G, en-tête `Idempotency-Key` sur chaque `POST`, clé gardée 24 h (C16). Notifications par Firebase Cloud Messaging : la notification ne contient qu'un type et un identifiant, le détail est lu par l'API (C17).

### 3.4 Simulation

La simulation n'écrit jamais en base (CDC §3.1). Le module `java/simulation` passe par l'API de l'App QG (opérateurs simulés) et par l'API de l'App Pompier (pompiers simulés), avec des comptes Keycloak aux droits limités (C32). Les véhicules simulés passent par la radio, depuis le simulateur de camions et son micro:bit dédié (SFD décision 22).

### 3.5 Backend ↔ service de décision (`LISTEN/NOTIFY`)

Pas d'appel HTTP entre les deux (CDC §4.4) : ils partagent la base (W17). `LISTEN` / `NOTIFY` est une fonction **de PostgreSQL** (depuis la version 9.0), **pas de PostGIS** :

1. le service de décision s'abonne au canal `incident_a_traiter` (`LISTEN`), sur une connexion dédiée, hors du pool ;
2. le backend, dans la transaction qui écrit l'incident, envoie `pg_notify('incident_a_traiter', '{"v":1,"incidentId":123}')` ;
3. PostgreSQL remet le message aux abonnés **au commit** seulement ;
4. le message n'est pas stocké : un abonné déconnecté le perd. Les **deux** côtés relisent donc la base toutes les 30 s : le service pour les calculs manqués, le backend pour les propositions pas encore poussées au QG.

Le service écrit la proposition puis notifie `proposition_prete` ; le backend la pousse au QG (§3.2). Détail : `schema-base-de-donnees.md` §8.9.

### 3.6 Passerelle ↔ backend

En HTTPS sur Internet, avec un jeton Keycloak obtenu par client credentials (client `passerelle`, C32).

| Sens | Moyen | Contenu |
| --- | --- | --- |
| Montée | `POST /api/v1/passerelle/trames` | `{ "trame": "<base64>", "recueLe": "…" }`, trame en clair (C18). `recueLe` : heure de réception radio, sur une horloge synchronisée (NTP) |
| Descente | WebSocket ouvert par la passerelle (`/ws/passerelle`) | ORDRE DE MISSION, ANNULATION et ACK à émettre (C19). Messages : `contrat/messages.md` |

Le backend émet les ACK (C20). Un tunnel IPsec ou WireGuard entre la passerelle et le serveur est une idée à approfondir : `tunnel-passerelle.md`.

## 4. Radio

### 4.1 Chaîne

App Terrain → (série, en clair) → micro:bit embarqué → (radio, chiffré) → micro:bit serveur → (série, en clair) → passerelle → (HTTPS) → backend. Les véhicules simulés partent du simulateur de camions, par la série, vers un micro:bit dédié, puis suivent la même chaîne.

### 4.2 Trames

Format fonctionnel : SFD §10.2. Paquet radio de **40 octets** configuré sur tous les micro:bit : 18 octets d'en-tête et d'étiquette, **22 octets de données au plus** (C22). Le CRC-16 reste dans la trame en clair, pour la liaison série ; il ne passe pas par la radio (C24).

Encodage exact, liaison série (M8) et paramètres radio (M7) : `contrat/radio.md`. *Proposition du 28/12, à valider par l'équipe IoT.*

### 4.3 Chiffrement et clés

| Point | Décision |
| --- | --- |
| Où | Sur les micro:bit seulement ; App Terrain, passerelle et backend ne voient que des trames en clair (C23) |
| Algorithme | AES-128-CCM, par l'accélération matérielle du micro:bit via un module C appelé depuis MicroPython (C24, M4) |
| Nonce | ID radio, sens (montée / descente), n° de séquence et horodatage ; ne se répète jamais avec la même clé (C26) |
| Clés | Une clé par véhicule, **dérivée d'une clé maître** (C27). L'ID radio est **en clair** dans l'en-tête radio : le micro:bit serveur s'en sert pour dériver la clé du véhicule. Aucune clé dans le dépôt, ni dans le backend, ni dans la passerelle |

La fonction de dérivation précise (par exemple AES de l'ID radio avec la clé maître) est à définir par l'équipe IoT (Théo Bazin).

### 4.4 Acquittement, renvoi et rejeu

STATUT, ORDRE DE MISSION et ANNULATION sont acquittés ; sans ACK au bout de 2 s, renvoi, 3 fois au plus (RG11). POSITION et TÉLÉMÉTRIE ne le sont pas.

**Renvoi légitime ou rejeu malveillant** (jalon, point 5). *Proposition, à valider par l'équipe IoT :* un renvoi garde le **même n° de séquence** mais est **rechiffré avec l'horodatage d'émission du moment**. Son nonce est donc nouveau, et le micro:bit serveur l'accepte. Un rejeu réémet une trame captée, avec un ancien couple (séquence, horodatage), que l'attaquant ne peut pas changer sans casser l'étiquette : le micro:bit serveur le rejette (couple déjà vu, ou horodatage trop ancien). Le backend, lui, écarte les doublons par le n° de séquence (`schema-base-de-donnees.md` §8.5). Reste à préciser : d'où vient l'heure (le micro:bit n'a pas d'horloge) et la taille de la fenêtre d'acceptation.

## 5. Données

### 5.1 Base

PostgreSQL + PostGIS (W6), JPA / Hibernate + Hibernate Spatial (W12), migrations Flyway dans `java/backend`, seul propriétaire du schéma (W11). Rôles SQL `sdmis_app` (backend), `sdmis_decision` (service de décision, droits limités par colonne : il ne peut pas valider une intervention), `keycloak` (base dédiée, W24). Positions dans une table classique indexée (W9). Sauvegarde `pg_dump` quotidienne (W15).

### 5.2 Modèle de données

**Référence unique : [`schema-base-de-donnees.md`](schema-base-de-donnees.md)** : vocabulaire des données (§0), modèle conceptuel (§2.1, image [`modele-conceptuel-donnees.png`](modele-conceptuel-donnees.png)), tables, contraintes, correspondance avec les cas d'usage.

## 6. Sécurité

Keycloak, un realm `sdmis` exporté en JSON (C31). Flux : code d'autorisation + PKCE pour l'App QG et l'App Pompier, client credentials pour la passerelle et pour le backend (`backend-admin`, création des comptes, UC13), mot de passe direct pour les comptes de test de la simulation, hors production seulement (C32). Rôles `operateur`, `administrateur`, `pompier`, `operateur_simule`, et comptes techniques `passerelle`, `simulation` (C33). OWASP Top 10, échanges chiffrés (CDC §5.2). Secrets dans `.env`, hors dépôt (C9). Analyse statique SonarCloud (C35).

## 7. Qualité

JUnit 5, Mockito, AssertJ (C37) ; Testcontainers avec l'image PostGIS (W37) ; JaCoCo, seuil 70 % sur les services métier (C39) ; Vitest et Playwright pour l'App QG (W39). Journaux en texte en local, en JSON en production (C40).

## 8. Intégration et déploiement continus

GitHub Actions sur les runners de GitHub (C7, C8), images sur ghcr.io (W34). Déclencheurs et règles : `CONTRIBUTING.md`.

## 9. Infrastructure

### 9.1 Serveur

VPS de l'équipe, compte `cpe-projet`, Docker rootless, **6 Go de mémoire** pour tous les conteneurs, ports publiés `127.0.0.1:20000` à `20999` (W32, `infra/AGENTS.md`). Pour un serveur du client, 8 Go sont conseillés (`installation.md`).

### 9.2 Conteneurs

Docker + Docker Compose (W31), Traefik avec Let's Encrypt (W21, W22), healthchecks et Spring Actuator (W35).

### 9.3 Budget mémoire

*Proposition, à valider* : environ 4 Go au total, pour garder une marge sur les 6 Go du VPS.

| Service | Limite proposée |
| --- | --- |
| PostgreSQL + PostGIS | 1 Go |
| Keycloak | 768 Mo |
| Backend | 768 Mo |
| Service de décision | 512 Mo |
| OSRM (extrait de la Métropole) | 512 Mo |
| Traefik | 128 Mo |
| App QG (serveur de fichiers statiques) | 64 Mo |
| Sauvegarde | 64 Mo |
| **Total** | **environ 3,8 Go** |

Les limites seront ajustées après les premières mesures (`docker stats`).
