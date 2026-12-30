# Spécifications Techniques Générales (STG)

**Projet :** Système de gestion et de suivi des incidents pour le SDMIS de Lyon (4IRC, projet scientifique)
**Version :** 0.4, 29/12/2026 (alignement sur le code et la CI : secrets, tests, DTO Zod, déploiement sur tag ; reprise sur incident, §10)
**Version 0.3 :** 28/12/2026 (simulation détaillée, §3.4)
**Version 0.2 :** 22/12/2026 (alignement sur le SFD v0.9 et le schéma v0.5)
**Version 0.1 :** 11/12/2026 (première version dans le dépôt : structure et décisions déjà prises)
**Sources :** SFD v0.10 (`SFD.md`), choix techniques v1.19 (`choix-techniques.md`), schéma de la base v0.6 (`schema-base-de-donnees.md`), retours du jalon (`jalon-validation.md`)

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
10. Reprise sur incident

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
| App QG | Angular ; carte Leaflet et OpenFreeMap, vue 3D CesiumJS (W2 à W4) | `frontend/` |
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

Côté App QG, toute donnée reçue ou envoyée passe par un **DTO Zod** : un schéma donne le type et vérifie la donnée. Une réponse inattendue donne une erreur claire dès sa réception ([`architecture.md`](architecture.md) §6).

**Engagement des véhicules (UC03, UC04).** `POST /interventions/{id}/validation` reçoit la liste complète des véhicules à envoyer, proposés ou ajoutés ; `POST /interventions/{id}/rejection` refuse la proposition ; `POST /interventions` engage des véhicules choisis à la main. Si un autre opérateur a été plus rapide, ou si un véhicule n'est plus libre, la réponse est `409` et **rien n'est envoyé**, même pour les véhicules encore libres.

### 3.2 Temps réel vers l'App QG

WebSocket + STOMP, un sujet par type d'objet (`/topic/incidents`, `/topic/vehicles`, `/topic/interventions`…), jeton Keycloak dans la trame `CONNECT` (W16). Les actions de l'opérateur restent en REST.

Adresse : `/ws/control-room`, réservée aux opérateurs et aux administrateurs, en lecture seule. À chaque connexion, l'App QG s'abonne, charge l'état complet par l'API, puis applique les messages reçus. Une position ou un statut plus ancien que celui affiché est ignoré.

| Sujet | `type` du message | Contenu |
| --- | --- | --- |
| `/topic/vehicles` | `VEHICLE_MOVED` | `vehicleId`, `coordinates`, `speedKmh`, `headingDeg`, `recordedAt` |
| `/topic/vehicles` | `VEHICLE_STATUS_CHANGED` | `vehicleId`, `status`, `version` |
| `/topic/interventions` | `INTERVENTION_CHANGED` | `interventionId`, `incidentId` ; l'App QG recharge les propositions, les ordres sans réponse et les équipages |
| `/topic/incidents` | `INCIDENT_CHANGED` | `incidentId` ; l'App QG recharge les incidents ouverts, traduits dans sa langue |

### 3.3 App Pompier

HTTPS sur la 4G, en-tête `Idempotency-Key` sur chaque `POST`, clé gardée 24 h (C16). Notifications par Firebase Cloud Messaging : la notification ne contient qu'un type et un identifiant, le détail est lu par l'API (C17).

**Alertes (UC07).** À l'engagement, le backend alerte autant de pompiers qu'il en manque à chaque véhicule, en commençant par sa caserne. Une tâche vérifie les délais chaque seconde : après 2 minutes sans réponse, le pompier suivant est alerté. S'il n'y a plus personne, l'App QG propose de relancer ou d'accepter un équipage réduit. Le retour du véhicule, sa panne ou l'annulation libère l'équipage. Désactivé par défaut (`FIREFIGHTER_MOBILIZATION_ENABLED`).

**Connexion.** Client Keycloak `firefighter-app`, retour dans l'application par `fr.cpe.sdmis.firefighter:/signed-in` (🤝 adresse à confirmer par l'équipe Mobile).

### 3.4 Simulation

La simulation joue le monde extérieur : les appels au 18, les autres opérateurs, les pompiers et les camions. Elle passe **par les mêmes interfaces que les vrais acteurs** et n'écrit jamais en base (CDC §3.1). Passer de la simulation à la réalité ne change donc rien dans le backend ni dans l'App QG (CDC §4.1).

Elle est faite de deux programmes : le **module de simulation** (`java/simulation`) et le **simulateur de camions** (`iot/`, SFD décision 22).

#### Comment elle se connecte

```mermaid
flowchart LR
    T(["👤 Testeur"])
    OP(["👤 Opérateur QG"])
    subgraph SIM["Module de simulation"]
        PAGE["Page web de pilotage"]
        ENGINE["Moteur de scénario"]
    end
    TRUCKS["Simulateur de camions (iot/)"]
    RADIO["micro:bit dédié, micro:bit serveur, passerelle"]
    QG["App QG"]
    API["Backend"]

    T --> PAGE --> ENGINE
    ENGINE -. "appel affiché sur la page" .-> OP
    OP -- "saisie" --> QG --> API
    ENGINE -- "HTTPS, opérateurs simulés" --> API
    ENGINE -- "HTTPS, pompiers simulés" --> API
    TRUCKS -- "série" --> RADIO
    RADIO -- "HTTPS" --> API
```

| Acteur joué | Par où | Compte et droits |
| --- | --- | --- |
| Opérateurs du QG (UC15) | API de l'App QG : `POST /incidents`, puis modification de la gravité | Rôle `simulated_operator` : ces deux actions seulement, et la gravité de ses propres incidents. Il ne valide aucune intervention (RG06) |
| Appels au 18 (UC15) | Page de la simulation, lue par l'opérateur humain, qui saisit l'incident dans l'App QG | Aucun |
| Pompiers (UC21) | API de l'App Pompier (`contrat/openapi.yaml`) | Rôle `firefighter`, comme un vrai pompier |
| Camions et App Terrain (UC16) | Radio : même chaîne que les vrais véhicules (§4.1) | Un ID radio et une clé par véhicule |

- **Alertes :** un pompier simulé n'a pas de téléphone, donc pas de notification Firebase. La simulation lit ses alertes et les missions ouvertes par l'API, toutes les 5 s environ (`schema-base-de-donnees.md`, H21, à valider).
- **Connexion :** jetons Keycloak obtenus par mot de passe direct, sur des comptes de test et hors production seulement (C32). La simulation ne tourne que sur une base de démonstration (`schema-base-de-donnees.md` §8.10).
- **Pas de lien direct entre les deux programmes.** Le simulateur de camions apprend sa mission par la trame ORDRE DE MISSION (type, gravité, position), comme un vrai camion.

#### Ce qu'elle simule

| Élément | Comportement | Réglages du testeur |
| --- | --- | --- |
| Incidents | Type, position dans Lyon et Villeurbanne, gravité, heure | Scénario, fréquence, incident ajouté à la main |
| Évolution des incidents | Aggravation : gravité en hausse. Extinction : gravité en baisse. Propagation : nouvel incident à côté. La clôture reste à l'opérateur (UC06) | Étapes du scénario |
| Opérateurs | Une partie des incidents est déclarée par l'API, le reste est affiché comme un appel | Nombre d'opérateurs, proportion (0 % : tout passe par l'humain) |
| Pompiers | Disponibilité, réponse aux alertes après un délai, absence de réponse, renfort, compte rendu, inscription aux missions | Taux de présence et de réponse, réponse forcée |
| Camions | Positions toutes les 10 s, trajet, acquittement des ordres, statuts jusqu'au retour en caserne | Interface du simulateur de camions |

Elle **ne simule pas** la passerelle, le micro:bit serveur ni le service de décision : ce sont les vrais. La fausse passerelle (`tools/`) est un outil de test à part, qui saute la radio.

#### Scénarios rejouables

- Un **scénario** est un fichier versionné (M18) : incidents fixés à l'avance, avec leur heure depuis le départ et leur évolution, et incidents tirés au hasard dans des limites choisies.
- Chaque scénario porte une **graine aléatoire** : lancé deux fois, il crée les mêmes incidents, aux mêmes instants depuis le départ.
- Les incidents et les pompiers utilisent **deux tirages séparés** : la réponse d'un pompier ne change jamais les incidents suivants.
- Seule l'entrée est identique d'un essai à l'autre. La suite dépend du système réel (radio, trajets, choix de l'opérateur).
- *Proposition, à valider :* la simulation tourne en temps réel, sans accélération, car le délai de 2 minutes (RG08) et la radio sont réels.

#### Page de pilotage

Petite page web séparée de l'App QG (M6), servie par le module de simulation, en français et en anglais. Elle permet de choisir un scénario, démarrer, arrêter, régler les taux, ajouter un incident et forcer la réponse d'un pompier. Elle affiche aussi les appels que l'opérateur humain doit saisir.

*Proposition, à valider :* module en Spring Boot, comme le backend, sans aucun accès à PostgreSQL.

#### Ce qu'elle apporte de plus

La simulation n'a pas plus de droits que les acteurs réels. Elle permet en revanche de provoquer à volonté des situations rares ou impossibles à rejouer avec de vrais moyens :

| Apport | Ce qu'on montre | Ticket |
| --- | --- | --- |
| **Scénarios rejouables** | Comparer deux versions du système sur les mêmes incidents, et répéter la démonstration | #17 |
| **Manque de personnel** | Pompiers absents ou sans réponse : le suivant est alerté après 2 minutes (RG08) | #49 |
| **Pannes et pertes radio** | Trames perdues ou véhicule en panne : renvois (RG11) et réaction du QG (RG24) | #52 |
| **Test de charge** | Beaucoup d'incidents et de réponses en même temps, avec l'affichage au QG en moins de 2,5 s (RG13) | #17, #49 |

### 3.5 Backend ↔ service de décision (`LISTEN/NOTIFY`)

Pas d'appel HTTP entre les deux (CDC §4.4) : ils partagent la base (W17). `LISTEN` / `NOTIFY` est une fonction **de PostgreSQL** (depuis la version 9.0), **pas de PostGIS** :

1. le service de décision s'abonne au canal `incident_to_process` (`LISTEN`), sur une connexion dédiée, hors du pool ;
2. le backend, dans la transaction qui écrit l'incident, envoie `pg_notify('incident_to_process', '{"v":1,"incidentId":123}')` ;
3. PostgreSQL remet le message aux abonnés **au commit** seulement ;
4. le message n'est pas stocké : un abonné déconnecté le perd. Les **deux** côtés relisent donc la base toutes les 30 s : le service pour les calculs manqués, le backend pour les propositions pas encore poussées au QG.

Une notification ne sert donc que de sonnette : à chaque sonnerie, au démarrage et toutes les 30 s, les deux côtés exécutent **la même lecture** de la base. Rien ne se perd si l'un des deux était arrêté.

**Choix des véhicules** : parmi les véhicules disponibles du bon type, le plus proche de l'incident (dernière position connue, sinon la caserne ; à vol d'oiseau pour l'instant). Deux préférences : un véhicule qui n'est pas déjà proposé ailleurs, et une autre caserne à moins de 1 km d'écart si le plus proche est le dernier de la sienne (RG05). Ce qui manque est signalé.

Le service écrit la proposition puis notifie `proposal_ready` ; le backend l'inscrit au journal et prévient le QG (§3.2). Détail : `schema-base-de-donnees.md` §8.9.

### 3.6 Passerelle ↔ backend

En HTTPS sur Internet, avec un jeton Keycloak obtenu par client credentials (client `gateway`, C32).

| Sens | Moyen | Contenu |
| --- | --- | --- |
| Montée | `POST /api/v1/gateway/frames` | `{ "frame": "<base64>", "receivedAt": "…" }`, trame en clair (C18). `receivedAt` : heure de réception radio, sur une horloge synchronisée (NTP) |
| Descente | WebSocket ouvert par la passerelle (`/ws/gateway`) | ORDRE DE MISSION, ANNULATION et ACK à émettre (C19). Messages : `contrat/messages.md` |

Le backend émet les ACK (C20), y compris pour un STATUT reçu deux fois.

**Suivi d'un ordre.** Chaque ordre est gardé dans `sent_frame` jusqu'à sa réponse. Abandon de la passerelle après 4 émissions, ou 15 s sans réponse : l'App QG affiche le véhicule concerné sous l'incident (`GET /vehicle-orders?status=FAILED`). Un ACK tardif retire l'alerte.

**Annulation (RG23).** `POST /interventions/{id}/cancellation`, tant qu'aucun véhicule n'est sur place. Les véhicules pas encore partis redeviennent disponibles, les autres rentrent, et tous reçoivent la trame ANNULATION.

Un tunnel IPsec ou WireGuard entre la passerelle et le serveur est une idée à approfondir : `tunnel-passerelle.md`.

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

STATUT, ORDRE DE MISSION et ANNULATION sont acquittés ; sans ACK au bout de 2 s, renvoi, 3 fois au plus, soit 4 émissions (RG11). POSITION et TÉLÉMÉTRIE ne le sont pas.

**Renvoi légitime ou rejeu malveillant** (jalon, point 5). *Proposition, à valider par l'équipe IoT :* un renvoi garde le **même n° de séquence** mais est **rechiffré avec l'horodatage d'émission du moment**. Son nonce est donc nouveau, et le micro:bit serveur l'accepte. Un rejeu réémet une trame captée, avec un ancien couple (séquence, horodatage), que l'attaquant ne peut pas changer sans casser l'étiquette : le micro:bit serveur le rejette (couple déjà vu, ou horodatage trop ancien). Le backend, lui, écarte les doublons par le n° de séquence (`schema-base-de-donnees.md` §8.5).

**D'où vient l'heure.** Le micro:bit n'a pas d'horloge : le PC auquel il est relié lui envoie l'heure par la liaison série, à l'ouverture du port puis toutes les 10 s. Avant de l'avoir reçue, il n'émet rien (`contrat/radio.md` §3, *à valider par l'équipe IoT*).

Reste à préciser par l'équipe IoT : la taille de la fenêtre d'acceptation.

## 5. Données

### 5.1 Base

PostgreSQL + PostGIS (W6), JPA / Hibernate + Hibernate Spatial (W12), migrations Flyway dans `java/backend`, seul propriétaire du schéma (W11). Rôles SQL `sdmis_app` (backend), `sdmis_decision` (service de décision, droits limités par colonne : il ne peut pas valider une intervention), `keycloak` (base dédiée, W24). Positions dans une table classique indexée (W9). Sauvegarde `pg_dump` quotidienne (W15).

### 5.2 Modèle de données

**Référence unique : [`schema-base-de-donnees.md`](schema-base-de-donnees.md)** : vocabulaire des données (§0), modèle conceptuel (§2.1, image [`modele-conceptuel-donnees.png`](modele-conceptuel-donnees.png)), tables, contraintes, correspondance avec les cas d'usage.

## 6. Sécurité

Keycloak, un realm `sdmis` exporté en JSON (C31). Flux : code d'autorisation + PKCE pour l'App QG et l'App Pompier, client credentials pour la passerelle et pour le backend (`backend-admin`, création des comptes, UC13), mot de passe direct pour les comptes de test de la simulation, hors production seulement (C32). Rôles `operator`, `administrator`, `firefighter`, `simulated_operator`, et comptes techniques `gateway`, `simulation` (C33). OWASP Top 10, échanges chiffrés (CDC §5.2). Analyse statique SonarCloud (C35), à mettre en place.

- **App QG :** connexion avec `keycloak-js`, jetons gardés en mémoire seulement. Toute donnée échangée est vérifiée par un schéma (§3.1).
- **API :** tout est refusé par défaut, chaque route déclare son rôle ([`architecture.md`](architecture.md) §5). Un test (`AccessRulesTest`) liste les rôles de chaque route et vérifie que tous les autres sont refusés : une route ajoutée sans y figurer le fait échouer.
- **Keycloak :** seuls le realm `sdmis` et ses pages de connexion sont publics. La console d'administration passe par un tunnel SSH. La page de connexion est celle de Keycloak, aux couleurs du SDMIS, claire ou sombre selon l'appareil ou le choix de la personne (`infra/keycloak/theme/`) : l'App QG ne voit jamais le mot de passe.
- **Essais de mot de passe :** après 5 échecs, le compte est bloqué 1 minute, puis plus longtemps, 5 minutes au plus. Le blocage reste court exprès : quelqu'un qui se trompe volontairement ne doit pas priver un opérateur de son compte. Traefik refuse aussi plus de 5 envois du formulaire par seconde et par adresse (`429`), avec une marge de 20.
- **Données personnelles (C36) :** comptes, incidents déclarés, disponibilité et réponses des pompiers, identifiants de téléphone (transmis à Firebase) et adresses IP des journaux, effacés à la main au plus tard le 15/01/2028, un an après la fin du projet. Ensuite, données fictives seulement. Pas de bandeau de cookies : seuls ceux de la connexion et celui du thème choisi (`sdmis.theme`) sont utilisés. La page « Mentions légales » se lit sans compte, depuis la page de connexion ; la compléter dès qu'une nouvelle donnée ou un nouveau service extérieur (Firebase) est ajouté.
- **Secrets (C9) :** chiffrés dans le dépôt avec dotenvx (`infra/.env.development`, `infra/.env.production`), clés de lecture hors dépôt. Secrets de la CI dans GitHub Actions Secrets. Chez un client, un `.env` classique hors dépôt. Guide : [`secrets.md`](secrets.md).

## 7. Qualité

| Partie | Tests | Style et règles |
| --- | --- | --- |
| Java | JUnit 6, Mockito, AssertJ (C37) ; Testcontainers avec l'image PostGIS (W37) ; JaCoCo, seuil 70 % sur les services métier (C39) | Spotless, Checkstyle, ArchUnit (sens des appels entre couches) |
| App QG | Vitest ; Playwright prévu pour quelques parcours complets (W39) | TypeScript strict, oxlint, Prettier |
| Trames radio | Vecteurs communs à tous les langages : `contrat/frames.json` | |

Les règles vérifiées automatiquement sont dans [`architecture.md`](architecture.md) §8. Journaux en texte en local, en JSON en production (C40).

## 8. Intégration et déploiement continus

GitHub Actions sur les runners de GitHub (C7, C8), images sur ghcr.io (W34).

| Moment | Ce qui se passe | État |
| --- | --- | --- |
| Avant un push | Style et types du code modifié, sur le poste | En place |
| Pull request | Compilation, tests et style des dossiers modifiés, recherche de secrets. Fusion impossible si un contrôle échoue | En place |
| Fusion dans `develop` | Les mêmes contrôles, puis construction des images sans publication | Contrôles en place, images à faire (#20) |
| Tag `v*` sur `main` | Images publiées avec le numéro de version, puis déploiement sur le VPS par SSH | À faire (#20) |

**Le serveur ne change que sur un tag**, jamais sur une fusion : on sait toujours quelle version tourne. Un problème se corrige par un nouveau tag.

Règles : [`CONTRIBUTING.md`](../CONTRIBUTING.md). Vitesse de la CI et choix écartés : [`ci.md`](ci.md).

## 9. Infrastructure

### 9.1 Serveur

VPS de l'équipe, compte `cpe-projet`, Docker rootless, **6 Go de mémoire** pour tous les conteneurs, ports publiés `127.0.0.1:20000` à `20999` (W32, `infra/AGENTS.md`). Pour un serveur du client, 8 Go sont conseillés (`installation.md`).

### 9.2 Conteneurs

Docker + Docker Compose (W31), Traefik avec Let's Encrypt (W21, W22), healthchecks et Spring Actuator (W35).

- **Trois profils Compose**, `edge`, `data` et `compute`, pour pouvoir répartir les services sur plusieurs serveurs ([`installation.md`](installation.md) §6).
- **PostgreSQL n'est pas accessible depuis Internet** : réseau Docker interne, aucun port publié. La simulation n'est pas sur ce réseau.
- **En place au 29/12 :** Traefik, Keycloak, PostgreSQL, App QG, backend et service de décision.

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

Le module de simulation n'est pas compté : sa limite est à fixer avant de le lancer sur le VPS. Les limites seront ajustées après les premières mesures (`docker stats`).

## 10. Reprise sur incident

Ce que le système doit faire quand un élément tombe (CDC §5.2). Ce sont les comportements décidés : une partie reste à coder, dans les tickets de chaque service.

| Panne | Réponse du système | Détail |
| --- | --- | --- |
| Trame radio perdue (STATUT, ORDRE DE MISSION, ANNULATION) | Renvoi toutes les 2 s, 3 fois au plus. Si un ordre échoue, le QG est prévenu | §4.4 |
| API injoignable depuis la passerelle | Trames gardées dans un tampon, renvoyées dans l'ordre à son retour | Choix M11 |
| WebSocket de la passerelle coupé | Reconnexion automatique, puis renvoi des ordres encore en attente | `contrat/messages.md` §1 |
| Notification perdue entre le backend et le service de décision | Les deux relisent la base toutes les 30 s | §3.5 |
| OSRM en panne | Distance à vol d'oiseau, calculée par PostGIS | Choix W27 |
| Requête de l'App Pompier envoyée deux fois | `Idempotency-Key` : l'action n'est faite qu'une fois | §3.3 |
| Deux opérateurs sur le même objet | Le second reçoit `409 Conflict` | §3.1 |
| Conteneur arrêté par une erreur | Redémarrage automatique par Docker | `infra/docker-compose.yml` |
| Base perdue | Restauration de la sauvegarde quotidienne : 7 jours gardés, copie hors du VPS | Choix W15 |
