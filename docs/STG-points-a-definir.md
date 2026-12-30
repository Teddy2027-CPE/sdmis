# Points techniques à définir pour la STG, par équipe

**Projet :** Système de gestion et de suivi des incidents pour le SDMIS de Lyon (4IRC – Projet scientifique)
**Version :** 0.6 – 10/12/2026 (chiffrement sur les micro:bit décidé, C23)
**Version précédente :** 0.4 – 09/12/2026 (recommandations retirées : les choix appartiennent à l'équipe ; forge GitHub)
**Sources :** cahier des charges du 10/11/2026 (CDC), SFD v0.6 du 09/12/2026, schéma d'architecture v5
**Objet :** annexe de [choix-techniques.md](choix-techniques.md). Elle liste les choix techniques à trancher avant de rédiger les Spécifications Techniques Générales (STG), répartis par équipe. Pour chaque point : les options courantes et ce que le CDC impose. Aucune option n'est recommandée : les choix appartiennent à l'équipe.

**Légende de la colonne « Imposé ? »**
- **Oui (CDC §x)** : le cahier des charges l'exige.
- **Conseillé (CDC §x)** : le cahier des charges le suggère sans l'imposer.
- **Équipe** : déjà décidé par l'équipe (SFD ou schéma), à confirmer en STG.
- **Non** : libre, à décider.

**Numérotation :** C = commun, W = équipe Web, M = équipe Mobile.

**Choix déjà faits :** la forge est **GitHub** ; le chiffrement des trames radio se fait **sur les micro:bit** (C23, décision du 10/12 qui remplace celle du 09/12).

---

## Répartition par équipe

| Équipe | Périmètre |
|---|---|
| **Commun** | Contrats entre les équipes : API, format des trames radio et chiffrement, Keycloak (realm, clients, rôles), forge et CI/CD, conventions de tests et de documentation |
| **Équipe Web** (serveur + web) | Backend et API, App QG (web + carte), base de données, service de décision, Keycloak, reverse proxy, déploiement |
| **Équipe Mobile** (applications, micro:bit, passerelle) | App Pompier, App Terrain, firmware micro:bit, PC passerelle, simulation |

**Répartition à confirmer par l'équipe :**
- Service de décision dans l'équipe Web : il partage la base de données avec le backend et ne communique pas en HTTP (CDC §4.4).
- Simulation dans l'équipe Mobile : elle pilote le micro:bit, joue le rôle de l'App Terrain par radio et celui des pompiers via l'API de l'App Pompier.

**Ce qui relie les deux équipes :** le contrat d'API (App Pompier et passerelle ↔ API), le format des trames radio (App Terrain et simulation → backend) et la configuration Keycloak.

---

## Rappel des contraintes déjà fixées


| Contrainte | Origine |
|---|---|
| Simulation et service de décision (partie automatique de l'App QG) **en Java**, comme **services distincts** de l'application web, sans appel HTTP nécessaire pour fonctionner, pas de monolithe | CDC §4.4 |
| Forge logicielle avec CI/CD (compilation, tests unitaires et d'intégration, déploiement automatique). GitLab.com cité en exemple (l'équipe a choisi GitHub), runners hébergés ou locaux. Déploiement cloud préparé, pas forcément effectif | CDC §4.3 |
| Authentification par un **serveur Keycloak** | CDC §5.2 |
| Bonnes pratiques **OWASP Top 10**, échanges chiffrés (API, réseau, éventuellement radio), résistance aux pannes et reprise sur incident | CDC §5.2 |
| Radio **micro:bit** : un émetteur alimenté par la simulation, un récepteur relié en série à une machine connectée à Internet | CDC §4.2.1 |
| Protocole radio : messages variés, envois périodiques et à la demande, robustesse aux pertes, intégrité, authenticité, confidentialité | CDC §4.2.2 |
| La simulation ne passe que par les cas d'usage normaux (pas d'écriture directe en base QG) | CDC §3.1 |
| Livrables : documentation d'installation, d'architecture, d'utilisation, tests unitaires API/backend, tableau des charges | CDC §5.1 |
| App Terrain 100 % radio, App Pompier 100 % 4G en HTTPS, passerelle PC entre micro:bit serveur et API | Équipe (SFD v0.5, schéma v5) |
| Trames binaires de 32 octets maximum (en-tête 6 o, données ≤ 24 o, CRC-16), positions toutes les 10 s, ACK + 3 renvois | Équipe (SFD §10.2, RG10, RG11) |
| Carte rafraîchie en 2,5 s maximum | Équipe (RG13) |

---


# Partie A — Commun (décisions à prendre ensemble)

Ces points engagent les deux équipes : ce sont les contrats entre elles. À trancher en premier, en réunion commune, puis figés dans la STG. Toute modification passe par les deux équipes.


## A.1 Organisation, outillage et forge

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| C1 | Liste définitive des composants déployables | Backend web + API, front QG, service de décision, simulation, passerelle, App Pompier, App Terrain, BDD, Keycloak, reverse proxy | Oui pour la séparation décision / simulation / web (CDC §4.4), Équipe pour le reste |
| C2 | Organisation des dépôts | Monodépôt avec un dossier par service ; un dépôt par service (organisation GitHub) | Non |
| C3 | Code partagé entre services Java | Copier le code ; module Maven/Gradle partagé (`commons`) ; aucun partage | Non |
| C4 | Outil de build Java | Maven ; Gradle | Non |
| C5 | Version de Java | Java 17, 21 ou 25 (LTS) | Java oui (CDC §4.4), version non |
| C6 | Stratégie de branches et revues | GitHub Flow (branches + pull requests) ; trunk-based ; Git Flow | Non |
| C7 | Étapes de la chaîne CI/CD (GitHub Actions, Jenkins ou autre) | Étapes exigées : compilation, tests unitaires, tests d'intégration, déploiement automatique. Étapes possibles en plus : analyse de qualité, construction d'images, détection de secrets | Oui (CDC §4.3) |
| C8 | Runners | Runners hébergés par GitHub ; runners auto-hébergés (sur un PC ou le VPS) | Au choix (CDC §4.3) |
| C9 | Gestion des secrets | GitHub Actions Secrets ; fichier `.env` hors dépôt ; coffre (Vault) | Non |


## A.2 Contrats d'API entre les équipes

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| C10 | Style d'API | REST ; GraphQL ; gRPC | Conseillé (CDC §4.4) |
| C11 | Description du contrat | OpenAPI 3 écrit d'abord (contract first) ; généré depuis le code (springdoc) | Oui (CDC §4.1 : définir les interfaces) |
| C12 | Versionnement | Préfixe `/api/v1` ; en-tête | Non |
| C13 | Format des erreurs | Format maison ; RFC 9457 (Problem Details) | Non |
| C14 | Format et précision des données échangées | Coordonnées : degrés décimaux ou entiers ×10⁷ ; dates : ISO 8601 ou horodatage Unix ; identifiants : numériques ou UUID | Non |
| C15 | Fuseau horaire et format des dates | Stockage en UTC ou en heure locale ; fuseau d'affichage ; système de coordonnées (WGS84 ou autre) | Non |
| C16 | Idempotence des requêtes de l'App Pompier (RG11) | Clé d'idempotence en en-tête ; identifiant client unique dans le corps | Partiel (RG11) |
| C17 | Notifications vers l'App Pompier (alerte, missions, réponse au renfort) | Web Push (VAPID) ; Firebase Cloud Messaging ; polling ; SSE app ouverte | Non |
| C18 | Interface passerelle → API (montée) | La passerelle envoie la trame brute (base64) ; elle la décode et envoie du JSON | Non |
| C19 | Interface API → passerelle (descente : ordre de mission, annulation, ACK) | La passerelle interroge l'API (polling court) ; SSE ou WebSocket ouvert par la passerelle ; long polling | Non |
| C20 | Qui génère l'ACK radio | Le backend (accusé « métier ») ; la passerelle (accusé « transport ») | Non |
| C21 | Interface simulation → système | Interface testeur que l'opérateur lit puis saisit ; accès API avec droits limités | Oui (CDC §3.1) |


## A.3 Format des trames radio et chiffrement

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| C22 | Taille du paquet radio | 32 octets (défaut micro:bit) ; jusqu'à 251 octets (`radio.config(length=…)`) | Équipe (SFD §10.2) |
| C23 | Où chiffrer | Décidé le 10/12 : sur les micro:bit (le micro:bit embarqué chiffre, le micro:bit serveur déchiffre, et l'inverse pour la descente). L'App Terrain, la passerelle et le backend manipulent des trames en clair. Remplace la décision du 09/12 (de bout en bout) | Équipe (décidé, imposé par l'enseignant). Répond à l'exigence de confidentialité, intégrité, authenticité sur la radio (CDC §4.2.2) |
| C24 | Algorithme | AES-128-CCM ; AES-128-GCM ; ChaCha20-Poly1305 ; AES-CTR + HMAC tronqué ; XTEA / Speck (légers) | Non |
| C25 | Budget d'octets avec chiffrement | Dépend de la taille du paquet (C22) et de l'algorithme (C24) : l'étiquette d'authentification réduit la place disponible pour les données (24 octets dans le SFD). À vérifier pour chaque trame, en particulier TÉLÉMÉTRIE (22 octets) | Non. **Point à valider** : impact sur le SFD §10.2, qui n'est pas modifié tant que l'équipe n'a pas tranché |
| C26 | Nonce et protection contre le rejeu | Numéro de séquence seul ; séquence + horodatage ; compteur 32 bits | Partiel (authenticité, CDC §4.2.2) |
| C27 | Gestion des clés | Clé commune à tous ; clé par véhicule ; dérivation depuis une clé maître | Non |
| C28 | Correspondance ID radio ↔ véhicule en base | Où stocker l'ID radio (2 octets) et comment l'associer au véhicule ; gestion des codes de statut et de capteur | Non |
| C29 | Liste définitive des codes capteurs (trame TÉLÉMÉTRIE) | Exemples du SFD §10.2 : eau, carburant, température moteur, batterie | Non |
| C30 | Vecteurs de test du protocole | Fichier de trames de référence partagé ; tests propres à chaque composant ; aucun | Non |


## A.4 Keycloak et sécurité commune

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| C31 | Organisation Keycloak | Un realm ; un realm par environnement | Keycloak oui (CDC §5.2) |
| C32 | Clients Keycloak et flux OAuth 2 / OIDC | Code d'autorisation + PKCE ; client credentials ; mot de passe direct (retiré d’OAuth 2.1) | Non |
| C33 | Rôles | Rôles humains (opérateur, administrateur, pompier) ; comptes techniques (passerelle, simulation) ; finesse des droits | Partiel (RG12, CDC §3.1 : droits limités pour la simulation) |
| C34 | Durée des jetons et sessions mobiles | Durée du jeton d'accès ; durée de la session et du jeton de rafraîchissement sur l'App Pompier | Non |
| C35 | Analyse statique (SAST) | SonarQube ; SonarCloud ; GitHub CodeQL ; SpotBugs | Pour aller plus loin (CDC §5.2) |
| C36 | Données personnelles (RGPD) | Décidé le 30/12, voir la STG §6. Données concernées (nom, téléphone, inscriptions, disponibilités) ; durée de conservation ; qui y accède | Partiel (souveraineté, CDC §5.2) |


## A.5 Qualité et documentation

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| C37 | Tests unitaires Java | JUnit 5 + Mockito + AssertJ | Tests unitaires API/backend : oui (CDC §5.1) |
| C38 | Tests du protocole radio | Trames de référence ; trames altérées ; rejeu ; doublons ; pertes simulées | Partiel (CDC §4.2.2) |
| C39 | Seuil de couverture | Aucun ; 60 % ; 80 % | Non |
| C40 | Journaux | Sortie standard + `docker logs` ; Loki ; ELK | Non |
| C41 | Format et emplacement de la documentation | Markdown dans le dépôt ; wiki GitHub ; GitHub Pages (MkDocs) | Docs install, archi, utilisation : oui (CDC §5.1) |
| C42 | Diagrammes d'architecture | Mermaid ; C4 (Structurizr, PlantUML) ; draw.io | Oui (CDC §4.1, §5.1) |
| C43 | Tableau des charges | Postes à chiffrer : serveur, nom de domaine, API externes (tuiles, géocodage, notifications), matériel micro:bit, licences | Oui (CDC §5.1) |


# Partie B — Équipe Web (serveur + web)

Périmètre : backend et API, App QG (web et carte), base de données, service de décision, Keycloak, reverse proxy, déploiement sur le VPS.


## B.1 Stack web

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| W1 | Langage et framework du backend web + API | PHP (Laravel, Symfony) ; Python (Flask, FastAPI, Django) ; Java (Spring Boot) ; Node.js (Express, NestJS) | Conseillé : PHP ou Flask (CDC §4.4), libre |
| W2 | Framework du front App QG | Rendu serveur (Thymeleaf, Jinja) ; SPA (React, Vue, Angular) | Web conseillé (CDC §4.4) |
| W3 | Bibliothèque de carte | Leaflet ; MapLibre GL ; OpenLayers ; Google Maps ; Mapbox | Leaflet conseillé (CDC §4.4) |
| W4 | Fond de carte (tuiles) | Tuiles OSM publiques ; fournisseur (MapTiler, Stadia, Mapbox) ; serveur de tuiles auto-hébergé | Non |
| W5 | Géocodage des adresses (UC01) | Nominatim (OSM) ; API Adresse (BAN, data.gouv.fr) ; Google Geocoding | Non |


## B.2 Base de données

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| W6 | SGBD principal | PostgreSQL ; MySQL / MariaDB ; MongoDB | « Selon besoins » (CDC §4.4) |
| W7 | Qui accède à la base | Chaque service a sa base ; base partagée entre backend et service de décision | Partiel (CDC §3.1, §4.1) |
| W8 | Modèle de données | Entités à modéliser : incident, intervention, affectation, véhicule, pompier, caserne, type d'incident, type de véhicule, matrice de moyens, mission planifiée, inscription, position, télémétrie, alerte, compte rendu, utilisateur | Oui (CDC §4.1 : modes et emplacements de stockage) |
| W9 | Stockage des positions et de la télémétrie | Table classique indexée ; table partitionnée par jour ; TimescaleDB ; base séries temporelles (InfluxDB) | Non |
| W10 | Référentiels paramétrables (RG14) | Tables en base gérées par l'admin ; fichiers de configuration | Oui (CDC §3.2) |
| W11 | Migrations de schéma | Flyway ; Liquibase ; scripts SQL manuels | Non |
| W12 | Accès aux données côté Java | JPA / Hibernate ; Spring Data JDBC ; jOOQ ; JDBC pur | Non |
| W13 | Concurrence (inscriptions simultanées, double validation) | Verrou pessimiste (`SELECT … FOR UPDATE`) ; verrou optimiste (`@Version`) ; contraintes SQL | Non |
| W14 | Historique et archivage (UC14) | Mêmes tables avec statut ; tables d'historique ; journal d'événements | Non |
| W15 | Sauvegardes et restauration | `pg_dump` planifié ; réplication ; sauvegarde du volume Docker | Partiel (CDC §5.2) |


## B.3 Serveur, temps réel et sécurité

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| W16 | Temps réel vers l'App QG (RG13, 2,5 s) | Polling ; SSE ; WebSocket (+ STOMP) | Conseillé (CDC §4.4), délai Équipe (RG13) |
| W17 | Communication backend ↔ service de décision | Base partagée (polling ou `LISTEN/NOTIFY`) ; courtier de messages (RabbitMQ, Kafka, Redis Streams, MQTT) ; HTTP | Oui : pas d'appel HTTP nécessaire (CDC §4.4) |
| W18 | Données externes (bonus) | Météo (Open-Meteo, Météo-France) ; trafic Grand Lyon ; routage (OSRM, GraphHopper) | Non (CDC §2.4 : optionnel) |
| W19 | Délai avant d'afficher une position comme « ancienne » | 30 s ; 60 s ; paramétrable | Non |
| W20 | Lien entre compte Keycloak et pompier en base | Identifiant Keycloak (`sub`) stocké sur le pompier ; synchronisation des utilisateurs | Non |
| W21 | TLS et certificats | Let's Encrypt ; certificat auto-signé ; certificat de l'école | Oui : échanges chiffrés (CDC §5.2) |
| W22 | Reverse proxy | Traefik ; Nginx ; Caddy | Non |
| W23 | Liste de contrôle OWASP Top 10 | Mesure à définir pour chacun des 10 risques OWASP (contrôle d'accès, injections, configuration, dépendances vulnérables, journalisation…) | Oui (CDC §5.2) |
| W24 | Hébergement de Keycloak | Conteneur Keycloak avec sa propre base ; Keycloak sur la même base que l'application ; service Keycloak externe | Keycloak oui (CDC §5.2) |


## B.4 Service de décision (Java)

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| W25 | Framework du service de décision | Java pur ; Spring Boot sans couche web ; Quarkus | Java oui (CDC §4.4) |
| W26 | Algorithme de proposition | Règles successives (filtre puis tri) ; score pondéré ; optimisation (affectation globale) | Oui sur les critères (CDC §2.1.2) |
| W27 | Calcul de la distance | À vol d'oiseau (PostGIS `ST_Distance`) ; temps de trajet routier (OSRM, GraphHopper) ; trafic Grand Lyon | Non |
| W28 | Prise en compte des missions planifiées | Exclusion stricte sur le créneau ; exclusion + marge avant le début | Équipe (RG18) |
| W29 | Choix et ordre des pompiers à alerter | Caserne du véhicule d'abord ; plus proche d'abord ; tous en même temps | Équipe (RG08, RG09) |
| W30 | Usage des jauges et de la télémétrie | Ignorées (RG04 actuelle) ; seuil bloquant (carburant < x %) ; simple avertissement | Partiel (CDC §2.1.2) |


## B.5 Déploiement et exploitation

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| W31 | Conteneurisation | Docker + Docker Compose ; Kubernetes (k3s) ; installation directe | « Préparé pour le cloud » (CDC §4.3) |
| W32 | Hébergement | VPS (OVH, Scaleway, Hetzner) ; machine de l'école ; poste local | Non (CDC §4.3) |
| W33 | Environnements | Local, intégration, démo | Partiel (CDC §4.3) |
| W34 | Versionnement des images | `latest` ; SHA du commit ; version sémantique | Non |
| W35 | Supervision et santé | Spring Actuator ; healthchecks Docker ; Prometheus + Grafana | Partiel (résistance aux pannes, CDC §5.2) |
| W36 | Reprise après panne de chaque composant | Pour chaque composant : ce qui est perdu en cas de panne et comment il redémarre | Oui (CDC §5.2) |


## B.6 Tests côté web

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| W37 | Tests d'intégration | Base H2 en mémoire ; Testcontainers (PostgreSQL, Keycloak) | Oui (CDC §4.3) |
| W38 | Tests du service de décision | Jeux de données fixes ; tests par règle de gestion (RG02 à RG07, RG18) ; tests aléatoires | Non |
| W39 | Tests du front et de bout en bout | Vitest ; Playwright ; Cypress | Non |
| W40 | Tests de charge (bonus) | Gatling ; k6 ; JMeter | Non |
| W41 | Documentation de l'API | Swagger UI ; Redoc ; documentation Markdown ; aucune | Non |


# Partie C — Équipe Mobile (applications, micro:bit, passerelle)

Périmètre : App Pompier (téléphone, 4G, HTTPS), App Terrain (terminal du véhicule, radio), firmware des micro:bit, PC passerelle, simulation.


## C.1 Stack mobile et embarqué

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| M1 | Technologie de l'App Pompier | PWA (web installable) ; application native Android (Kotlin) ; multiplateforme (Flutter, React Native) | Non |
| M2 | Technologie de l'App Terrain (terminal embarqué) | Appli Java desktop (JavaFX) ; page web avec Web Serial (Chrome) ; Python + pyserial ; appli Android USB | Non |
| M3 | Langage de la passerelle PC | Python + pyserial ; Java + jSerialComm | Non |
| M4 | Langage du firmware micro:bit | MicroPython ; MakeCode (blocs / TypeScript) ; C++ (CODAL) | micro:bit oui (CDC §4.2.1), langage non |
| M5 | Lecture du GPS et des capteurs par l'App Terrain | Récepteur GPS USB ou série (trames NMEA) ; module GPS sur GPIO ; GPS simulé | Non |
| M6 | Framework et interface de la simulation | Java pur + CLI ; JavaFX ; Spring Boot + petite page web | Java oui (CDC §4.4) |


## C.2 Radio, liaison série et passerelle

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| M7 | Paramètres radio | Canal (0–83), groupe (0–255), puissance (0–7), débit (1 Mbit/s, 2 Mbit/s) | Non |
| M8 | Encadrement sur la liaison série (App Terrain ↔ micro:bit, micro:bit ↔ passerelle) | Ligne texte (hex ou base64 + `\n`) ; SLIP ; COBS ; octet de longueur | Non |
| M9 | Plusieurs véhicules sur un seul émetteur (démo) | Envoi séquentiel ; file avec priorités | Partiel (CDC §4.2.1) |
| M10 | Fiabilité : délais et renvois | Valeurs proposées dans le SFD (ACK sous 2 s, 3 renvois) à confirmer ou modifier après mesures | Équipe (RG11) |
| M11 | Comportement si la passerelle ou l'API tombe | Perte ; tampon en mémoire ; tampon sur disque (SQLite) | Partiel (reprise sur incident, CDC §5.2) |
| M12 | Source de l'heure pour l'horodatage des trames | Horloge du micro:bit ; horloge du terminal synchronisée (NTP impossible sans réseau) ; heure du GPS | Non |


## C.3 App Pompier

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| M13 | Bibliothèque d'authentification de l'App Pompier | `keycloak-js` ou `oidc-client-ts` (PWA) ; AppAuth (natif) ; `flutter_appauth` | Keycloak oui (CDC §5.2) |
| M14 | Coupures 4G passagères | Échec affiché à l'utilisateur ; file locale des actions renvoyées au retour du réseau | Partiel (RG11) |
| M15 | Bouton « Y aller » (Maps / Waze) | Lien universel Google Maps ; lien Waze ; schéma `geo:` (Android) | Non |
| M16 | Distribution de l'App Pompier | PWA installée depuis le navigateur ; APK Android installé à la main ; stores | Non |


## C.4 Simulation (Java)

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| M17 | Modèle de déplacement des véhicules | Ligne droite interpolée ; itinéraire routier (OSRM, GraphHopper) | Non |
| M18 | Modèle d'évolution des incidents | Règles simples (probabilités par pas de temps) ; scénarios scriptés | Non (CDC §2.3 : à concevoir) |
| M19 | Accélération du temps | Temps réel ; facteur d'accélération | Non |
| M20 | Comment la simulation connaît l'état du système (ordre de mission reçu, ACK) | Lecture des trames descendantes sur le micro:bit ; accès API | Oui (CDC §3.1) |
| M21 | Bascule simulation ↔ réalité | Configuration ; indicateur « simulé » sur les véhicules ; aucun changement côté backend (exigé, CDC §4.1) | Oui (CDC §4.1) |
| M22 | Simulation comme banc de test | Mode sans interface pour la CI ; graine aléatoire fixe ; tests manuels uniquement | Partiel (CDC §2.3) |


## C.5 Tests côté mobile

| # | Point à définir | Options courantes | Imposé ? |
|---|---|---|---|
| M23 | Tests des applications et du matériel | Tests unitaires (JUnit, Vitest, `flutter test`) ; Playwright en mode mobile ; banc d'essai radio manuel | Partiel (CDC §4.3, §4.2.2) |


---

# Points à trancher en premier

**En commun, d'abord (bloque les deux équipes) :**
1. Organisation des dépôts, version de Java et outil de build (C2, C4, C5).
2. Contrat d'API et formats de données (C11, C14), y compris l'interface passerelle ↔ API (C18, C19, C20).
3. Où chiffrer, algorithme et budget d'octets des trames (C23, C24, C25, C26) : peut modifier le format de trame du SFD (télémétrie).
4. Notifications vers l'App Pompier (C17), clients et rôles Keycloak (C32, C33).

**Équipe Web, ensuite :**
1. Framework du backend et du front (W1, W2).
2. SGBD et communication avec le service de décision (W6, W17), algorithme de proposition (W26).
3. Conteneurisation et déploiement (W31, W32).

**Équipe Mobile, ensuite :**
1. Technologie de l'App Pompier (M1) : conditionne les notifications et l'authentification.
2. Technologie de l'App Terrain, de la passerelle et du firmware (M2, M3, M4).
3. Paramètres radio et liaison série (M7, M8), puis mesures de fiabilité (M10).

Les autres points peuvent être fixés au fil de la rédaction de la STG.
