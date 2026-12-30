# Choix techniques

**Projet :** Système de gestion et de suivi des incidents pour le SDMIS de Lyon (4IRC – Projet scientifique)
**Version :** 1.19, 29/12/2026 (DTO Zod pour l'App QG, JUnit 6, sujets temps réel en anglais)
**Version 1.18 :** 28/12/2026 (simulation : page web et scénarios rejouables)
**Version 1.17 :** 28/12/2026 (code et base en anglais, textes en français et en anglais, architecture du code : [`architecture.md`](architecture.md))
**Version 1.16 :** 22/12/2026 (alignement sur le schéma v0.5 : canal `incident_to_process`, dernière position dans `vehicle_radio_state`, rôle `operateur_simule`, ordre des verrous)
**Version 1.15 :** 11/12/2026 (monodépôt, module `commun` sans publication, OSRM limité à la Métropole de Lyon, VPS à 6 Go, simulateur de camions)
**Version 1.14 :** 11/12/2026 (firmware : MicroPython + module C pour AES-CCM matériel)
**Sources :** cahier des charges du 10/11/2026 (CDC), SFD v0.5, schéma d'architecture v5
**Annexe :** le détail de chaque point est dans [STG-points-a-definir.md](STG-points-a-definir.md). Les numéros entre crochets (ex. [C3]) y renvoient. Seule différence : la forge est désormais GitHub, et non plus GitLab.

**Mode d'emploi :** pour chaque ligne, l'équipe inscrit sa décision dans la colonne « Techno retenue ».
- 🔒 **Imposé** : exigé par le cahier des charges, il n'y a pas d'autre choix.
- ✅ **Décidé** : déjà choisi par l'équipe.
- 🤝 **À valider avec l'équipe Mobile** : le choix engage les deux équipes.
- ⚠️ **À arbitrer** : les deux équipes ont noté des choix incompatibles (voir §4).
- Une colonne vide : c'est à l'équipe de décider. Les options sont données sans ordre de préférence.

---

## 1. Commun (les deux équipes)

### Organisation et forge

| Élément | Options possibles | Techno retenue | Statut |
|---|---|---|---|
| Forge | — | ✅ **GitHub** | Décidé (le CDC §4.3 demande une forge, et cite GitLab seulement comme exemple) |
| Organisation des dépôts [C2] | Monodépôt avec un dossier par service ; un dépôt par service dans une organisation GitHub | **Monodépôt** `sdmis` avec un dossier par service ; chaque service reste un projet séparé, livré dans son propre conteneur (CDC §4.4) | ✅ Décidé (11/12, remplace « multi-dépôts ») |
| Séparation des services | Simulation et service de décision dans des projets distincts de l'app web, pas de monolithe | 🔒 Services séparés | Imposé (CDC §4.4) |
| CI/CD [C7] | GitHub Actions ; Jenkins ; GitLab CI en miroir du dépôt GitHub ; CircleCI | **GitHub Actions** | Décidé |
| Exécution de la CI [C8] | Runners hébergés par GitHub ; runners auto-hébergés (sur un PC ou le VPS) | **Runners GitHub** | Décidé |
| Branches et revues [C6] | Branches de fonctionnalité + pull requests ; trunk-based ; Git Flow | **Branches de fonctionnalité + pull request**, 1 approbation, que l'auteur peut contourner pour fusionner sa propre pull request (22/12), CI verte obligatoire (protection de `main` et `develop`) | ✅ Décidé (Web), à appliquer aussi côté Mobile |
| Gestion des secrets [C9] | GitHub Actions Secrets ; fichier `.env` hors dépôt ; fichier chiffré dans le dépôt (dotenvx, SOPS) ; coffre (Vault) | **dotenvx** : `.env.development` et `.env.production` chiffrés dans le dépôt, clés hors dépôt et connues des cinq membres de l'équipe. GitHub Actions Secrets pour la CI. Chez un client : `.env` classique hors dépôt. Vault écarté : un serveur de plus à exploiter pour une dizaine de secrets | Décidé |
| Code partagé entre services [C3] | Module partagé (ex. codec radio, codes de statut) ; copie du code ; aucun partage | **Module Maven `java/common`** (codec radio **sans chiffrement**, codes statut, DTO), utilisé directement par les autres modules du projet Maven parent, **sans publication**. Les codecs des autres langages (Kotlin, firmware) ne partagent pas de code : ils se testent avec les vecteurs de `contrat/frames.json`. Le chiffrement est dans le firmware des micro:bit (C23) | ✅ Décidé (11/12, remplace la publication sur GitHub Packages) |

### Langages communs

| Élément | Options possibles | Techno retenue | Statut |
|---|---|---|---|
| Langage de la simulation et du service de décision | — | 🔒 **Java** | Imposé (CDC §4.4) |
| Version de Java [C5] | Java 17 ; 21 ; 25 (versions LTS) | **Java 25** | Décidé |
| Outil de build Java [C4] | Maven ; Gradle | **Libre par projet** (Maven pour les projets Web) | Décidé |

### Contrats d'API entre les équipes

| Élément | Options possibles | Techno retenue | Statut |
|---|---|---|---|
| Style d'API [C10] | REST + JSON ; GraphQL ; gRPC | **REST + JSON** | Décidé |
| Description du contrat [C11] | OpenAPI écrit avant le code ; OpenAPI généré depuis le code ; documentation libre | **OpenAPI écrit avant le code** pour les routes utilisées par l'équipe Mobile (App Pompier, passerelle), versionné dans `contrat/` ; **généré** (springdoc) pour les routes internes à l'App QG | ✅ Décidé (validé le 10/12 : sans impact côté Web) |
| Versionnement de l'API [C12] | Préfixe d'URL (`/api/v1`) ; en-tête HTTP ; aucun | **Préfixe d'URL `/api/v1`** | ✅ Décidé |
| Format des erreurs [C13] | RFC 9457 (Problem Details) ; format maison | **RFC 9457** (supporté nativement par Spring : `ProblemDetail`) | ✅ Décidé |
| Format des dates et coordonnées [C14, C15] | ISO 8601 ou horodatage Unix ; UTC ou heure locale ; WGS84 | **API : ISO 8601 en UTC** (`2026-12-09T14:30:00Z`) ; affichage en heure de Paris côté front. **Coordonnées : WGS84**, `lat`/`lon` en degrés décimaux. (Radio : horodatage Unix et lat/lon ×10⁷, cf. SFD §10.2) | ✅ Décidé (validé le 10/12 : sans impact côté Web) |
| Renvoi des requêtes de l'App Pompier [C16] | Clé d'idempotence en en-tête ; identifiant unique dans le corps ; aucun | **En-tête `Idempotency-Key`** (UUID généré par l'App Pompier), conservé 24 h côté backend | ✅ Décidé (validé le 10/12 : sans impact côté Web) |
| Notifications vers les téléphones [C17] | Web Push (VAPID) ; Firebase Cloud Messaging ; WebSocket ou SSE application ouverte ; polling | **Firebase Cloud Messaging (FCM)**. App : bibliothèque **KMPNotifier** dans `commonMain`. Backend : **SDK Firebase Admin Java**, compte de service Firebase rangé dans les secrets (C9). Le jeton FCM du téléphone est envoyé au backend et lié au compte Keycloak du pompier. **iOS** : APNs seulement si iOS est visé (compte Apple Developer payant) ; sinon Android seul, via l'APK (M16). Web Push (VAPID) est écarté pour l'App Pompier, mais reste une **option non décidée** pour l'interface web des opérateurs. | ✅ Décidé (10/12) |
| Passerelle → API (montée) [C18] | Trame brute transmise telle quelle ; trame décodée envoyée en JSON | **Trame brute en clair** (base64 dans un JSON `{ "frame": "...", "receivedAt": "..." }`), déjà déchiffrée par le micro:bit serveur. Le backend la décode avec le module partagé, sans déchiffrement ni clé radio. Entre la passerelle et l'API, la confidentialité repose sur le HTTPS. `receivedAt` est l'heure de réception **radio**, pas celle de l'envoi : le backend s'en sert pour corriger l'heure d'un terminal déréglé (RG27). | ✅ Décidé (10/12) |
| API → passerelle (descente) [C19] | WebSocket ; SSE ; long polling ; polling ; file de messages | **WebSocket** ouvert par la passerelle (authentifié par jeton Keycloak), qui reçoit les trames ORDRE DE MISSION, ANNULATION et ACK à émettre | ✅ Décidé (validé le 10/12 : sans impact côté Web) |
| Émetteur de l'ACK radio [C20] | Backend ; passerelle | **Backend** : l'ACK prouve que la trame a été reçue et enregistrée par le système, pas seulement reçue par radio. Il descend en clair jusqu'au micro:bit serveur, qui le chiffre avant l'émission | ✅ Décidé (validé le 10/12 : sans impact côté Web) |

### Protocole radio et chiffrement

| Élément | Options possibles | Techno retenue | Statut |
|---|---|---|---|
| Matériel radio | — | 🔒 **micro:bit** | Imposé (CDC §4.2.1) |
| Exigences du protocole | Messages variés, périodiques et à la demande, robustes aux pertes, avec intégrité, authenticité et confidentialité | 🔒 | Imposé (CDC §4.2.2) |
| Taille du paquet radio [C22] | 32 octets (valeur par défaut) ; jusqu'à 251 octets | **40 octets** : 18 octets hors données + **22 octets de données maximum**. La taille du paquet radio doit être **configurée à 40 octets** sur tous les micro:bit (embarqués et serveur), au-dessus des 32 par défaut | ✅ Décidé (11/12). Toutes les trames du SFD §10.2 tiennent (POSITION 14, TÉLÉMÉTRIE jusqu'à 22, STATUT 7, ORDRE DE MISSION 12, ANNULATION 2, ACK 2). SFD §10.2 aligné le 22/12 |
| Où chiffrer [C23] | De bout en bout (App Terrain ↔ backend) ; sur chaque micro:bit ; sur la passerelle | **Sur les micro:bit** : le micro:bit embarqué chiffre avant l'émission radio, le micro:bit serveur déchiffre à la réception (et l'inverse pour la descente). L'App Terrain, la passerelle et le backend manipulent des trames **en clair** | ✅ Décidé (10/12, imposé par M. Chomienne ; remplace la décision « de bout en bout » du 09/12) |
| Algorithme de chiffrement [C24] | AES-128-CCM ; AES-128-GCM ; ChaCha20-Poly1305 ; AES-CTR + HMAC ; XTEA ou Speck (légers) | **AES-128-CCM**, exécuté par l'**accélération matérielle** du micro:bit via un module maison en C appelé depuis MicroPython (M4) | ✅ Décidé (11/12), **responsable : Théo Bazin**. Avec un AEAD, le CRC-16 devient inutile sur la radio. Proposition du 28/12, à valider par Théo : il reste dans la trame en clair, pour la liaison série (`contrat/radio.md` §2) |
| Nonce et anti-rejeu [C26] | N° de séquence seul ; séquence + horodatage ; compteur 32 bits | **N° de séquence + horodatage** | ✅ Décidé (11/12), **responsable : Théo Bazin**. ⚠️ Le nonce doit aussi inclure l'ID radio et le **sens** (montée/descente) pour ne jamais se répéter avec la même clé |
| Gestion des clés [C27] | Une clé commune ; une clé par véhicule ; dérivation depuis une clé maître | **Dérivation depuis une clé maître** | ✅ Décidé (11/12). Les clés sont stockées **dans les micro:bit** (embarqués et serveur) ; le backend n'en détient aucune |

### Authentification et sécurité

| Élément | Options possibles | Techno retenue | Statut |
|---|---|---|---|
| Serveur d'authentification | — | 🔒 **Keycloak** | Imposé (CDC §5.2) |
| Bonnes pratiques de sécurité | — | 🔒 **OWASP Top 10**, échanges chiffrés | Imposé (CDC §5.2) |
| Organisation Keycloak [C31] | Un realm ; un realm par environnement | **Un realm `sdmis`**, exporté en JSON dans le dépôt ; une instance Keycloak par environnement (local, VPS) | ✅ Décidé |
| Flux d'authentification [C32] | Code d'autorisation + PKCE ; client credentials ; mot de passe direct | **App QG** : code d'autorisation + PKCE (client public). **App Pompier** : code d'autorisation + PKCE. **Passerelle** : client credentials. **Backend** : client credentials (`backend-admin`), pour créer les comptes par l'API d'administration (UC13). **Simulation** (pompiers simulés) : client dédié avec mot de passe direct sur des comptes de test, activé uniquement hors production. | ✅ Décidé (validé le 10/12 : sans impact côté Web) |
| Connexion de l'App QG à Keycloak | keycloak-js ; keycloak-angular ; angular-oauth2-oidc | **keycloak-js** : bibliothèque officielle de Keycloak, sans couche en plus. Jetons gardés en mémoire seulement | ✅ Décidé (28/12) |
| Rôles [C33] | Liste à définir (ex. opérateur, administrateur, pompier, comptes techniques) | `operator`, `administrator`, `firefighter`, `simulated_operator` (déclarer un incident et modifier la gravité des siens) ; comptes techniques : `gateway`, `simulation` | ✅ Décidé |
| Analyse statique [C35] | SonarQube ; SonarCloud ; GitHub CodeQL ; SpotBugs ; aucune | **SonarCloud** (gratuit pour les dépôts publics, intégré à GitHub Actions) | ✅ Décidé (bonus, CDC §5.2) |

### Qualité et documentation

| Élément | Options possibles | Techno retenue | Statut |
|---|---|---|---|
| Tests unitaires de l'API et du backend | — | 🔒 Obligatoires | Imposé (CDC §5.1) |
| Framework de tests Java [C37] | JUnit ; TestNG ; avec Mockito, AssertJ | **JUnit 6 + Mockito + AssertJ** (versions fournies par Spring Boot 4) | ✅ Décidé |
| Mesure de couverture [C39] | JaCoCo avec un seuil ; sans seuil | **JaCoCo**, seuil 70 % sur les services métier (bloquant en CI), rapport envoyé à SonarCloud | ✅ Décidé |
| Journaux [C40] | Texte ; JSON ; centralisation (Loki, ELK) | **Texte en local, JSON en production** (sortie standard, lue par `docker logs`) ; pas de centralisation | ✅ Décidé |
| Documentation | Installation, architecture et utilisation | 🔒 Obligatoire | Imposé (CDC §5.1) |
| Format de la documentation [C41] | Markdown dans le dépôt ; wiki GitHub ; GitHub Pages (MkDocs) | **Markdown dans le dépôt** (`docs/`), cohérent avec le SFD | ✅ Décidé |
| Diagrammes [C42] | Mermaid ; PlantUML ; C4 (Structurizr) ; draw.io | **Mermaid** (déjà utilisé dans le SFD, affiché par GitHub) | ✅ Décidé |
| Tableau des charges [C43] | — | 🔒 Obligatoire | Imposé (CDC §5.1) |

---

## 2. Équipe Web (serveur + web)

| Élément | Options possibles | Techno retenue | Statut |
|---|---|---|---|
| Backend + API [W1] | Spring Boot (Java) ; Flask, FastAPI ou Django (Python) ; Laravel ou Symfony (PHP) ; Express ou NestJS (Node.js) | **Spring Boot** (Java 25) : réutilise le module partagé (codec radio, DTO), intégration Keycloak native (`spring-boot-starter-oauth2-resource-server`) | ✅ Décidé |
| Front App QG [W2] | Vue ; React ; Angular ; rendu serveur (Thymeleaf, Jinja, Twig) | **Angular** (dernière version stable) | ✅ Décidé |
| Traduction de l'App QG | Transloco ; ngx-translate ; `@angular/localize` | **Transloco** : change de langue sans recharger la page (`@angular/localize` demande une version compilée par langue). Français et anglais. Un test échoue si une clé manque dans une langue, et les textes sont chargés avant le premier affichage | ✅ Décidé (28/12) |
| Données échangées par l'App QG | Types générés depuis l'API ; schémas écrits à la main ; schémas générés | **DTO Zod écrits à la main** : un schéma donne le type et vérifie la donnée à l'exécution, ce que des types générés ne font pas. Obligatoire pour toute entrée et sortie, contrôlé par oxlint | ✅ Décidé (29/12) |
| Bibliothèque de carte [W3] | Leaflet ; MapLibre GL ; OpenLayers ; Google Maps ; Mapbox | **Leaflet** pour la carte à plat, affichée par défaut (+ `leaflet.markercluster` si beaucoup de marqueurs). **CesiumJS** pour la vue 3D, chargé seulement à la demande : seule bibliothèque essayée qui lit le modèle 3D de la Métropole (deck.gl échoue sur son format) | ✅ Décidé (Leaflet conseillé par le CDC §4.4 ; vue 3D : 30/12) |
| Fond de carte [W4] | Tuiles OpenStreetMap ; OpenFreeMap ; IGN ; MapTiler ; Stadia ; Mapbox ; serveur de tuiles hébergé | À plat : **OpenFreeMap** (données OpenStreetMap, gratuit, sans clé) avec un style à nos couleurs ; tuiles OpenStreetMap en secours sans WebGL. En 3D : **photomaillage 2023 de la Métropole de Lyon** (Licence Ouverte 2.0, sans clé), lu directement sur `data.grandlyon.com`. Aucun des deux ne garantit sa disponibilité. Sources citées sur la carte à l'ouverture de l'application, puis dans les mentions légales, comme le permet OpenStreetMap | ✅ Décidé (30/12, remplace les tuiles OpenStreetMap) |
| Géocodage des adresses [W5] | API Adresse (BAN) ; Nominatim ; Google Geocoding | **API Adresse (BAN)** : gratuite, sans clé, précise sur la France, autocomplétion | ✅ Décidé |
| Base de données [W6] | PostgreSQL (+ PostGIS) ; MySQL / MariaDB ; MongoDB | **PostgreSQL + PostGIS** : calculs de distance en SQL, `LISTEN/NOTIFY` pour le service de décision (W17), contraintes d'exclusion sur les créneaux (W13) | ✅ Décidé |
| Accès aux données [W12] | ORM (JPA / Hibernate, SQLAlchemy, Doctrine…) ; requêtes SQL directes | **JPA / Hibernate** (+ Hibernate Spatial pour les types géographiques) ; SQL natif pour les requêtes spatiales complexes | ✅ Décidé |
| Migrations de schéma [W11] | Flyway ; Liquibase ; Alembic ; scripts SQL manuels | **Flyway**. Le backend est **seul propriétaire du schéma** ; le service de décision ne fait pas de migration. | ✅ Décidé |
| Stockage des positions GPS [W9] | Table classique ; table partitionnée ; TimescaleDB ; InfluxDB | **Table classique** `vehicle_position` indexée sur (véhicule, horodatage) + dernière position dans `vehicle_radio_state` pour la carte (séparée de `vehicle`, pour ne pas gêner le verrou optimiste). Pas de partitionnement ; purge quotidienne à 7 jours hors intervention. Volume : 50 véhicules × 1 trame / 10 s ≈ 430 000 lignes / jour, sans difficulté pour PostgreSQL. | ✅ Décidé |
| Accès concurrents [W13] | Verrou optimiste ; verrou pessimiste ; contraintes SQL | **Verrou optimiste** (`@Version`) sur incidents, interventions et véhicules (deux opérateurs sur la même proposition) + **contraintes SQL** : contrainte d'exclusion `tstzrange` pour RG19 et RG20 (pas de chevauchement de créneaux), et dernière place d'une mission planifiée (UC19, 2b). Les `UPDATE` natifs incrémentent aussi `version`, et toutes les transactions verrouillent dans le même ordre (`schema-base-de-donnees.md` §1) | ✅ Décidé |
| Temps réel vers le QG [W16] | SSE ; WebSocket ; polling (≤ 2 s pour tenir RG13) | **WebSocket + STOMP** (Spring WebSocket côté serveur, `@stomp/rx-stomp` côté Angular). Sujets par type d'objet (`/topic/incidents`, `/topic/vehicles`, `/topic/interventions`…). Jeton Keycloak transmis dans l'en-tête de la trame STOMP `CONNECT` et vérifié par un intercepteur. Les actions de l'opérateur restent en REST. | ✅ Décidé |
| Backend ↔ service de décision [W17] | Base partagée (polling ou `LISTEN/NOTIFY`) ; RabbitMQ ; Kafka ; Redis ; MQTT | **Base partagée + `LISTEN/NOTIFY`** : le backend insère l'incident et notifie `incident_to_process` ; le service écrit la proposition et notifie `proposal_ready` ; le backend la pousse au QG en WebSocket (W16). Pas de composant en plus à héberger. Relecture périodique (toutes les 30 s) au démarrage et en secours, car une notification émise pendant une coupure est perdue. | ✅ Décidé. 🔒 Pas d'appel HTTP (CDC §4.4) |
| Service de décision : langage | — | 🔒 **Java** | Imposé (CDC §4.4) |
| Service de décision : framework [W25] | Java pur ; Spring Boot sans couche web ; Quarkus | **Spring Boot sans couche web** (`spring.main.web-application-type=none`) : même outillage que le backend (JPA, tests, configuration), sans exposer de port HTTP | ✅ Décidé |
| Calcul de distance [W27] | À vol d'oiseau ; temps de trajet routier (OSRM, GraphHopper) | **Temps de trajet routier avec OSRM** dès la première version : conteneur OSRM auto-hébergé sur le VPS, **extrait limité à la Métropole de Lyon** (pour économiser le disque et la mémoire), profil voiture ; le service de décision appelle la route `table` d'OSRM pour classer les véhicules candidats. **Repli à vol d'oiseau** (PostGIS `ST_Distance`) si OSRM ne répond pas. La préparation de la carte se fait une fois, hors du VPS, en CI ou en local ; avec l'extrait de la Métropole, OSRM tient dans le budget mémoire de la STG §9.3. | ✅ Décidé (Métropole seule : 11/12, remplace Rhône-Alpes) |
| Hébergement de Keycloak [W24] | Conteneur avec sa propre base ; base partagée avec l'application | **Conteneur Keycloak**, base dédiée `keycloak` (utilisateur distinct) dans le même serveur PostgreSQL, pour économiser la mémoire du VPS | ✅ Décidé |
| Reverse proxy [W22] | Traefik ; Nginx ; Caddy | **Traefik** : routage par labels Docker Compose, HTTPS Let's Encrypt automatique, WebSocket géré nativement | ✅ Décidé |
| Certificats HTTPS [W21] | Let's Encrypt ; auto-signé ; `mkcert` (local) | **Let's Encrypt** sur le VPS (géré par Traefik) ; **mkcert** en local | ✅ Décidé. 🔒 Échanges chiffrés (CDC §5.2) |
| Conteneurs [W31] | Docker + Docker Compose ; Kubernetes (k3s) ; installation directe | **Docker + Docker Compose** (un fichier pour le local, un pour le VPS) | ✅ Décidé. 🔒 Préparé pour le cloud (CDC §4.3) |
| Hébergement [W32] | VPS (OVH, Scaleway, Hetzner…) ; machine de l'école ; poste local | **VPS existant de l'équipe** : compte dédié `cpe-projet`, Docker en mode rootless, **6 Go de mémoire** pour tous les conteneurs, ports publiés limités à `127.0.0.1:20000` à `20999` (détails dans `infra/AGENTS.md`, budget par service dans la STG §9.3). Les 8 Go de `docs/installation.md` sont la configuration conseillée pour un serveur du client | ✅ Décidé (11/12 : 6 Go, remplace « 8 Go ou plus ») |
| Registre d'images [W34] | GitHub Container Registry (ghcr.io) ; Docker Hub | **GitHub Container Registry** (ghcr.io) : même authentification que GitHub Actions | ✅ Décidé |
| Supervision [W35] | Healthchecks Docker ; Spring Actuator ; Prometheus + Grafana | **Spring Actuator** (`/actuator/health`) + **healthchecks Docker** ; Prometheus + Grafana en bonus | ✅ Décidé |
| Sauvegardes [W15] | `pg_dump` planifié ; réplication ; sauvegarde du volume | **`pg_dump` quotidien** (conteneur cron), 7 jours conservés, copie hors du VPS ; procédure de restauration testée et documentée | ✅ Décidé. 🔒 Reprise sur incident (CDC §5.2) |
| Tests d'intégration [W37] | Testcontainers ; base en mémoire (H2) ; environnement de test partagé | **Testcontainers** (image PostGIS) : H2 ne connaît ni PostGIS ni `LISTEN/NOTIFY` | ✅ Décidé |
| Tests du front [W39] | Vitest ; Jest ; Playwright ; Cypress | **Vitest** (lanceur par défaut des versions récentes d'Angular) pour les tests unitaires ; **Playwright** pour quelques parcours de bout en bout (déclarer un incident, valider une proposition) | ✅ Décidé |

---

## 3. Équipe Mobile (applications, micro:bit, passerelle ; simulation : équipe la plus en avance)

| Élément | Options possibles | Techno retenue | Statut |
|---|---|---|---|
| App Pompier [M1] | PWA (Vue, React…) ; Android natif (Kotlin) ; Flutter ; React Native ; Kotlin Multiplatform (KMP) | **Kotlin Multiplatform (KMP)** | ✅ Décidé |
| Authentification App Pompier [M13] | kotlin-multiplatform-oidc ; AppAuth natif (Android + iOS) ; flux codé à la main avec Ktor | **Bibliothèque OIDC dédiée**, choisie après vérification de sa pérennité (maintenance, dernières versions) | ✅ Décidé (bibliothèque précise à nommer). 🔒 Keycloak |
| Alertes d'urgence sur le téléphone | — | Notification en **priorité haute**, **canal Android dédié** aux alertes, demande de la **permission de notifier** au premier lancement (Android 13+), demande d'**exclusion de l'optimisation de batterie**. Aucune donnée sensible dans la notification : seulement un identifiant, le détail est récupéré en HTTPS. Sans réponse, le backend relance ou passe au pompier suivant (RG08). | ✅ Décidé (10/12) |
| Coupures 4G passagères [M14] | File locale des actions et renvoi ; simple message d'échec | **Message d'échec** affiché au pompier | ✅ Décidé |
| Bouton « Y aller » [M15] | Lien Google Maps ; lien Waze ; schéma `geo:` | **Liens Google Maps et Waze** | ✅ Décidé |
| Distribution de l'App Pompier [M16] | PWA installée depuis le navigateur ; APK installé à la main ; stores | **APK téléchargé depuis un lien web** | ✅ Décidé |
| App Terrain (terminal du véhicule) [M2] | Java + JavaFX ; page web avec Web Serial ; Python ; appli Android USB ; KMP | **Kotlin Multiplatform (KMP)** | ✅ Décidé |
| Bibliothèque série [M2, M3] | jSerialComm (JVM) ; pyserial (Python) ; Web Serial (navigateur) ; bibliothèque USB-série Android | **Passerelle : pyserial.** App Terrain : à choisir | ✅ Décidé pour la passerelle (11/12). App Terrain : à choisir (dépend de la cible KMP : bureau ou Android) |
| Lecture du GPS [M5] | Récepteur GPS USB (NMEA) ; module GPS sur GPIO ; GPS simulé | | À choisir |
| Firmware micro:bit [M4] | MicroPython ; MakeCode ; C++ (CODAL) | **MicroPython** pour la logique, avec un **module maison en C** pour AES-128-CCM, qui utilise l'accélération matérielle (C24) | ✅ Décidé (11/12). 🔒 micro:bit. ⚠️ Un module C se compile dans le firmware MicroPython : il faut recompiler et flasher un MicroPython personnalisé sur tous les micro:bit |
| Paramètres radio [M7] | Canal, groupe, puissance, débit | **Canal 80, groupe 18, puissance 7, 1 Mbit/s**, paquets de 40 octets (`contrat/radio.md` §4) | Proposé (28/12), à valider par Théo Bazin après un essai radio |
| Format sur la liaison série [M8] | Ligne texte (hex ou base64) ; SLIP ; COBS ; octet de longueur | **Une ligne hexadécimale par trame**, à 115 200 bauds (`contrat/radio.md` §3). En octets bruts, le code `0x03` d'une trame STATUT arrêterait le programme MicroPython | Proposé (28/12), à valider par Théo Bazin |
| PC passerelle [M3] | Java ; Python | **Python** (lecture du port série avec **pyserial**) | ✅ Décidé (11/12, remplace Java). Hors du périmètre Java imposé (CDC §4.4). La passerelle transmet les trames sans les décoder : elle n'a pas besoin du module partagé Java (C3) |
| Tampon de la passerelle [M11] | Aucun ; en mémoire ; sur disque (SQLite) | **Tampon** des trames reçues quand l'API est indisponible, renvoyées dans l'ordre à son retour (type à préciser : en mémoire ou sur disque) | ✅ Décidé (10/12). 🔒 Reprise sur incident (CDC §5.2) |
| Simulation : langage | — | 🔒 **Java** | Imposé (CDC §4.4) |
| Simulation : équipe responsable | Équipe Web ; équipe Mobile | **L'équipe la plus en avance** au moment de la commencer | ✅ Décidé (10/12) |
| Simulation : interface [M6] | JavaFX ; Swing ; ligne de commande ; petite page web séparée | **Petite page web séparée** de l'App QG (STG §3.4) | ✅ Décidé (28/12) |
| Simulation : règle d'usage | Ne passe que par les cas d'usage normaux, jamais en direct dans la base QG | 🔒 | Imposé (CDC §3.1) |
| Simulation des véhicules | Dans le module de simulation ; à part | **Simulateur de camions** : programme sur PC relié en série à un micro:bit dédié, qui simule plusieurs véhicules. Ses trames suivent la même chaîne qu'un vrai véhicule (chiffrement, micro:bit serveur, passerelle, backend). Le module de simulation Java garde les incidents, les opérateurs et les pompiers simulés | ✅ Décidé (11/12, avec les enseignants). Réalisé par Théo Bazin (IoT). Langage du programme à choisir |
| Déplacements simulés [M17] | Ligne droite ; itinéraire routier (OSRM, GraphHopper) | | À choisir par le simulateur de camions (l'équipe Web héberge déjà un OSRM, voir W27) |
| Évolution des incidents [M18] | Règles probabilistes ; scénarios scriptés (JSON, YAML) | **Scénarios en fichier, avec un tirage aléatoire reproductible** (graine fixe) : le même scénario lancé deux fois crée les mêmes incidents (STG §3.4) | ✅ Décidé (28/12). JSON ou YAML : à choisir avec le code |
| Tests [M23] | JUnit ; Kotlin Test ; banc d'essai radio manuel | | À choisir |

---

## 4. Points à arbitrer entre les équipes

Aucun : tous les points ont été tranchés le 10/12.

---

## 5. Répartition

- **Service de décision** : équipe **Web** (décidé le 10/12).
- **Simulation** (incidents, opérateurs, pompiers) : prise par **l'équipe la plus en avance** (décidé le 10/12). Ses lignes restent dans la partie Mobile.
- **Simulateur de camions** : **Théo Bazin**, côté IoT (décidé le 11/12).
