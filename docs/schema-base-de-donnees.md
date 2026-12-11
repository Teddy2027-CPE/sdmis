# Schéma de la base de données

**Projet :** Système de gestion et de suivi des incidents pour le SDMIS de Lyon (4IRC – Projet scientifique)
**Version :** 0.4 – 11/12/2026 (retours du jalon de validation : vocabulaire des données, séparation camion / pompiers, POC sans App Pompier, modèle conceptuel, simulation des camions sur un 3e micro:bit, renvoi radio contre rejeu, explication de `LISTEN/NOTIFY`)
**Versions précédentes :** 0.3 – 11/12/2026 ; 0.2 – 11/12/2026 ; 0.1 – 10/12/2026 (premier jet)
**Sources :** SFD v0.8 (`docs/SFD.md`), choix techniques v1.15 (`docs/choix-techniques.md`), points à définir (`docs/STG-points-a-definir.md`), revue du schéma (document de travail, hors dépôt)
**Diagrammes :** modèle conceptuel `docs/modele-conceptuel-donnees.png` ; modèle physique en Mermaid au §2.2 (affiché par GitHub)

**Base retenue (W6, décidé) :** PostgreSQL + PostGIS, accès par JPA / Hibernate (+ Hibernate Spatial), migrations Flyway, le backend est seul propriétaire du schéma (W11). Le service de décision lit et écrit dans la même base, avec un utilisateur SQL aux droits limités (§8.9), et communique par `LISTEN/NOTIFY` (W17). Keycloak a sa propre base `keycloak` sur le même serveur (W24) : elle n'est pas décrite ici.

> Ce document **propose** un modèle. Les choix qui n'étaient pas tranchés dans `choix-techniques.md` sont signalés par 🟡 : le §9 propose une réponse pour chacun (P1 à P6), appliquée dans les tables. Les points qui demandent l'accord de l'équipe Mobile ou une correction du SFD sont signalés par 🤝 et listés au §11. Rien n'est figé tant que l'équipe ne l'a pas validé.

### Ce qui change par rapport à la v0.3 (retours du jalon du 11/12)

| Sujet | Changement | Retour du jalon |
|---|---|---|
| Vocabulaire | Nouveau §0 : *engager* pour le camion, *mobiliser* pour les pompiers, *affectation* = lien camion ↔ intervention. | Points 1, 2 |
| Statuts | `intervention.statut` `MOBILISATION` → `ENGAGEE` ; `pompier.statut` `ENGAGE` → `MOBILISE` ; `equipier.engage_le` → `mobilise_le`. | Points 1, 4 |
| Équipage | `affectation_vehicule.equipage_constitue_le` : l'état des pompiers est suivi à part du statut du camion. Journal : `EQUIPAGE_CONSTITUE`, `EQUIPAGE_INCOMPLET_AU_DEPART`. | Points 1, 4 |
| Ordre des événements | Proposition P7 : à la validation, ordre de mission et alertes partent en parallèle, sans s'attendre. | Point 1, H24 |
| POC | Proposition P8 : mobilisation des pompiers désactivable par configuration, sans changement de schéma. | Point 3 |
| Modèle conceptuel | Nouveau §2.1 et image `modele-conceptuel-donnees.png`. | « Il manque un modèle de données » |
| Simulation | Les camions simulés passent par un simulateur relié en série à un micro:bit dédié : ils sont vus comme des camions réels ; l'ID radio réservé à la simulation n'est plus utile. | Décision du 11/12 |
| Radio | §8.5 : comment un renvoi légitime se distingue d'un rejeu. | Point 5 |
| Service de décision | §8.9 : fonctionnement de `LISTEN/NOTIFY` (PostgreSQL, pas PostGIS). | Point 8 |
| Alignement sur le dépôt `sdmis` | Canal `incident_cree` renommé `incident_a_traiter` ; rôles SQL `sdmis_app` et `sdmis_decision` ; migrations lues directement dans `java/backend` (monodépôt). §8.5 recalé sur le nonce décidé (C26 : séquence + horodatage). | Vérification du dépôt |

### Ce qui change par rapport à la v0.2

| Sujet | Changement | Revue |
|---|---|---|
| Véhicule | Les colonnes mises à jour par la radio (dernière position, compteur de trames) passent dans `vehicule_etat_radio`, sans verrou optimiste. Nouvelle colonne `en_service` (panne décidée par l'administrateur), séparée du statut opérationnel. `id_radio` limité à 1–65 534. | §1.1, §2.3, §2.4 |
| Transitions automatiques | Verrou du parent (`FOR UPDATE`) avant toute transition qui dépend des lignes sœurs ; transitions venues de la radio par `UPDATE` conditionnel, jamais en arrière. | §1.2, §1.5 |
| Service de décision | Une seule proposition ouverte par incident et par demande de renfort (index uniques) ; `intervention.demande_renfort_id` ; journal écrit par le backend seul ; utilisateur SQL `decision`. | §1.3, §2.1 |
| Intervention | `numero_radio` NULL jusqu'à la validation, tiré d'une séquence qui reboucle ; l'intervention d'une trame se retrouve par le véhicule. `origine` remplacée par `mode` + `motif`. `moyens_manquants`. | §1.4, §2.9, §3.6 |
| Radio | Anti-doublon par empreinte de la trame ; positions et mesures idempotentes par clé naturelle ; numéros de séquence en `bigint`. | §1.5 |
| Keycloak | Rôle `operateur_simule` ; `keycloak_sub` en `varchar` ; comptes techniques reconnus par leur client ; création de compte avec compensation. | §1.6, §2.2 |
| Suivi | `position_vehicule` et `mesure_capteur` partitionnées par semaine, sans `id` ; `vehicule_capteur_courant` ; rétention différenciée. | §1.7 |
| Alertes | `UNIQUE (intervention_id, pompier_id)` ; acceptation conditionnée à `expire_le` ; sélection `SKIP LOCKED`. | §2.5 |
| Historique | Caserne recopiée dans `affectation_vehicule` et `equipier` ; libellés dans `detail` ; nouveau journal `evenement_mission`. | §2.7 |
| Idempotence API | `empreinte_requete` ; clé écrite dans la transaction métier. | §2.8 |
| Divers | Index sur toutes les clés étrangères, contraintes nommées, clés étrangères composées, `jeton_fcm` en `varchar(512)`, FK sur `code_capteur` avec insertion automatique, `lancement_propose_le`, table `notification_push` (H17). | §3 |

---

## Sommaire

0. Vocabulaire des données
1. Conventions
2. Vue d'ensemble : modèle conceptuel et modèle physique
3. Énumérations
4. Tables : référentiels
5. Tables : personnes et comptes
6. Tables : incidents et interventions
7. Tables : missions planifiées
8. Tables : radio, suivi et technique
9. Propositions pour les choix encore ouverts (P1 à P8)
10. Correspondance avec les cas d'usage
11. Hypothèses de modélisation et points à valider
12. Annexe : DDL des contraintes délicates

---

## 0. Vocabulaire des données

Retour du jalon de validation (11/12, points 1, 2 et 4) : bien séparer ce qui concerne **les pompiers** de ce qui concerne **le camion**, et donner à chaque mot un seul sens. Ce glossaire fixe le sens des mots **dans la base et dans le code** ; il est à reporter dans le glossaire du SFD (§2). 🤝 Les renommages qu'il entraîne (`MOBILISATION` → `ENGAGEE` pour l'intervention, `ENGAGE` → `MOBILISE` pour le pompier) demandent de corriger les cycles de vie du SFD (§7.2 et §7.4).

**Règle :** *engager* ne s'emploie que pour le **camion**, *mobiliser* que pour les **pompiers**. *Affectation* désigne uniquement le lien entre un camion et une intervention.

| Terme | Concerne | Définition | Dans la base |
|---|---|---|---|
| **Incident** | — | Événement qui demande des secours : type, lieu, gravité, heure. | `incident` |
| **Intervention** | — | Réponse organisée à un incident : un ensemble de camions et de pompiers. Un incident peut en avoir plusieurs (renforts). | `intervention` |
| **Proposition** (pré-affectation) | Camion | Intervention calculée par le service de décision, pas encore validée. | `intervention.statut = 'PROPOSEE'` + `affectation_vehicule.statut = 'PROPOSE'` |
| **Affectation** | Camion | Lien entre **un camion** et **une intervention**, de la proposition jusqu'au retour en caserne. Jamais employé pour un pompier. | `affectation_vehicule` |
| **Validation** | — | Décision de l'opérateur qui transforme une proposition en intervention réelle (RG06). Elle déclenche, **en parallèle et indépendamment**, l'engagement des camions et la mobilisation des pompiers. | `intervention.valide_le`, `valide_par` |
| **Engagement du camion** | Camion | Le camion est réservé pour l'intervention : il n'est plus proposable ailleurs. Commence à la validation, finit au retour en caserne (ou à l'annulation). | `affectation_vehicule.statut` de `ENGAGE` à `RETOUR` ; `vehicule.statut` recopié |
| **Ordre de mission** | Camion | Message radio (trame `0x10`) envoyé **au terminal du camion engagé** : numéro d'intervention, type, gravité, lieu. Il ne dit rien des pompiers. | `trame_emise` (type `0x10`) ; `affectation_vehicule.ordre_mission_le` à l'acquittement |
| **Départ, arrivée, fin, retour** | Camion | Jalons du camion, signalés par l'App Terrain (trame STATUT, codes 1 à 4). | `affectation_vehicule.depart_le`, `arrivee_le`, `fin_le`, `retour_caserne_le` |
| **Mobilisation des pompiers** | Pompiers | Recherche de l'équipage d'un camion engagé : envoi des alertes, réponses, jusqu'à l'équipage constitué. | `alerte`, `equipier`, `affectation_vehicule.equipage_constitue_le` |
| **Alerte** | Pompiers | Notification envoyée à **un** pompier disponible pour **un** camion engagé ; il accepte, refuse, ou ne répond pas en 2 min (RG08). | `alerte` |
| **Équipier** | Pompiers | Pompier mobilisé : il a accepté une alerte (ou il était inscrit à la mission planifiée lancée). | `equipier` ; `pompier.statut = 'MOBILISE'` |
| **Équipage constitué** | Pompiers | Le nombre d'équipiers d'un camion atteint l'équipage minimum de son type (RG09). | `affectation_vehicule.equipage_constitue_le` |
| **Renfort** | — | Nouvelle intervention sur le même incident, demandée par le terrain ou décidée par l'opérateur (H15). | `demande_renfort` ; `intervention.motif = 'RENFORT'` |
| **Mission planifiée** | — | Mobilisation prévue pour un créneau futur, pourvue par des volontaires. Le jour J, elle devient une intervention. | `mission_planifiee` |
| **Réservation** | Camion | Un camion retenu pour une mission planifiée, sur son créneau. | `reservation_vehicule` |
| **Inscription** | Pompiers | Un pompier volontaire inscrit à une mission planifiée. | `inscription_mission` |
| **Clôture** | — | Fin administrative d'un incident résolu, par l'opérateur. | `incident.statut = 'CLOS'` |

### Deux suivis séparés pour une même affectation

```mermaid
flowchart LR
    V["Validation<br/>(opérateur)"]
    subgraph C["Côté camion : engagement (radio)"]
        direction LR
        C1["ENGAGE"] -->|"ordre de mission<br/>acquitté"| C1b["ordre reçu"]
        C1b -->|"STATUT 1"| C2["EN_ROUTE"]
        C2 -->|"STATUT 2"| C3["SUR_PLACE"]
        C3 -->|"STATUT 3"| C4["RETOUR"]
        C4 -->|"STATUT 4"| C5["TERMINE"]
    end
    subgraph P["Côté pompiers : mobilisation (App Pompier)"]
        direction LR
        P1["alertes envoyées"] -->|"acceptations"| P2["équipiers"]
        P2 -->|"équipage minimum<br/>atteint (RG09)"| P3["équipage constitué"]
    end
    V --> C1
    V --> P1
```

Le statut de l'affectation ne décrit **que le camion**. L'état de l'équipage est porté à part (`equipage_constitue_le`, et le décompte des `equipier`). Voir la proposition P7 (§9) pour l'ordre des événements.

---

## 1. Conventions

| Sujet | Proposition |
|---|---|
| Nommage | Tables et colonnes en `snake_case`, au singulier, en français sans accents (`mission_planifiee`, `date_survenance`). Contraintes **nommées** : `pk_`, `fk_<table>_<colonne>`, `uq_`, `ux_` (index unique), `ck_<table>_<règle>`, `ex_` (exclusion), `ix_` (index). |
| Clés primaires | `id bigint GENERATED ALWAYS AS IDENTITY`, sauf tables de liaison, tables de suivi (clé naturelle, §8) et cas signalés. |
| Clés étrangères | `ON DELETE RESTRICT` partout (UC12 2a : on désactive, on ne supprime pas). **Chaque clé étrangère a un index** (PostgreSQL ne les crée pas) : ils ne sont pas répétés dans les tableaux. Un test de la CI vérifie qu'aucune FK n'en manque (requête sur `pg_constraint` / `pg_index`). |
| Dates | `timestamptz` partout, stockées en UTC (C14). |
| Positions | `geography(Point, 4326)` (WGS84, C15). Distances en mètres avec `ST_Distance`. Conversion trame → point par **une seule fonction** du module partagé (attention : `ST_MakePoint(lon, lat)`, l'inverse de l'ordre de la trame). |
| Énumérations | `varchar(30)` + contrainte `CHECK` nommée, mappé par `@Enumerated(EnumType.STRING)` ; les classes Java des énumérations sont dans le **module partagé** (C3), utilisées par le backend et le service de décision (P1). |
| Verrou optimiste | `version integer NOT NULL DEFAULT 0` (`@Version`) sur les lignes modifiées par des **personnes** : `incident`, `intervention`, `vehicule`, `pompier`, `mission_planifiee` (W13). |
| Transitions automatiques | Les changements d'état venus de la radio, des tâches planifiées ou du service de décision se font par `UPDATE … WHERE statut = <état attendu>` en SQL natif (0 ligne = l'état a changé entre-temps), pas par l'entité versionnée. Une transition qui dépend des lignes « sœurs » (intervention terminée quand tous ses véhicules ont fini, incident résolu quand toutes ses interventions sont terminées) verrouille d'abord le parent (`SELECT … FOR UPDATE`), voir §12.6. |
| Traçabilité | `cree_le timestamptz NOT NULL DEFAULT now()` et `modifie_le timestamptz` sur les tables métier (non répétées). `modifie_le` est tenu par un déclencheur `BEFORE UPDATE` générique, pour couvrir aussi les `UPDATE` natifs et le service de décision. |
| Suppression | Pas de suppression physique des référentiels et des comptes : colonne `actif boolean` (UC12 2a, UC13 4a). |
| Extensions | `postgis`, `btree_gist` (contraintes d'exclusion qui mélangent `=` et `&&`). |

---

## 2. Vue d'ensemble

### 2.1 Modèle conceptuel

Retour du jalon : « il manque un modèle de données ». Ce diagramme est la version **présentable** : les entités métier et leurs cardinalités, sans les tables techniques (trames, idempotence, état radio, partitions, journaux). Image : `docs/modele-conceptuel-donnees.png`. Les relations du camion disent *engage*, celles des pompiers *mobilise* (§0).

```mermaid
erDiagram
    CASERNE ||--o{ VEHICULE : "abrite"
    CASERNE ||--o{ POMPIER : "rattache"
    TYPE_VEHICULE ||--o{ VEHICULE : "type de"
    TYPE_INCIDENT ||--o{ MOYEN_REQUIS : "demande, par gravité"
    TYPE_VEHICULE ||--o{ MOYEN_REQUIS : "est demandé"
    TYPE_INCIDENT ||--o{ INCIDENT : "type de"
    OPERATEUR ||--o{ INCIDENT : "déclare"

    INCIDENT ||--|{ INTERVENTION : "donne lieu à"
    INTERVENTION ||--o{ DEMANDE_RENFORT : "reçoit"
    DEMANDE_RENFORT |o--o| INTERVENTION : "aboutit à"

    INTERVENTION ||--|{ AFFECTATION : "engage (camion)"
    VEHICULE ||--o{ AFFECTATION : "est engagé"
    AFFECTATION ||--o| ORDRE_DE_MISSION : "reçoit par radio"
    VEHICULE ||--o{ POSITION : "émet"
    VEHICULE ||--o{ MESURE_CAPTEUR : "émet"

    AFFECTATION ||--o{ ALERTE : "mobilise (pompiers)"
    POMPIER ||--o{ ALERTE : "reçoit"
    AFFECTATION ||--o{ EQUIPIER : "équipage"
    POMPIER ||--o{ EQUIPIER : "est mobilisé"
    INTERVENTION ||--o{ COMPTE_RENDU : "documentée par"
    POMPIER ||--o{ COMPTE_RENDU : "rédige"

    OPERATEUR ||--o{ MISSION_PLANIFIEE : "crée"
    MISSION_PLANIFIEE ||--o{ RESERVATION : "réserve"
    VEHICULE ||--o{ RESERVATION : "est réservé"
    MISSION_PLANIFIEE ||--o{ INSCRIPTION : "reçoit"
    POMPIER ||--o{ INSCRIPTION : "s'inscrit"
    MISSION_PLANIFIEE |o--o| INCIDENT : "devient le jour J"

    INCIDENT {
        string type
        int gravite "1 à 3"
        point lieu
        string statut
    }
    INTERVENTION {
        string statut
        string motif "initiale, renfort, mission"
        datetime valide_le
    }
    AFFECTATION {
        string statut_camion "engagé, en route, sur place, retour"
        datetime equipage_constitue_le
    }
    ORDRE_DE_MISSION {
        int numero_radio
        datetime acquitte_le
    }
    ALERTE {
        string reponse "acceptée, refusée, expirée"
        datetime expire_le "envoi + 2 min"
    }
    EQUIPIER {
        datetime mobilise_le
    }
    VEHICULE {
        int id_radio
        string statut
        bool simule
    }
    POMPIER {
        string statut "disponible, alerté, mobilisé, réservé"
        bool simule
    }
    MISSION_PLANIFIEE {
        period creneau
        int nb_pompiers_voulus
        string statut
    }
```

Correspondance avec les tables : `OPERATEUR` et `POMPIER` → `utilisateur` (+ `pompier`) ; `AFFECTATION` → `affectation_vehicule` ; `ORDRE_DE_MISSION` → `trame_emise` de type `0x10` et `affectation_vehicule.ordre_mission_le` ; `MOYEN_REQUIS` → `moyen_type_incident` ; `POSITION` → `position_vehicule`. Le détail est au §2.2 et aux §4 à §8.

### 2.2 Modèle physique

Toutes les tables. Les colonnes sont simplifiées ; le détail est aux §4 à §8.

```mermaid
erDiagram
    CASERNE ||--o{ VEHICULE : "rattache"
    CASERNE ||--o{ POMPIER : "rattache"
    TYPE_VEHICULE ||--o{ VEHICULE : "type"
    TYPE_INCIDENT ||--o{ MOYEN_TYPE_INCIDENT : "moyens par gravité"
    TYPE_VEHICULE ||--o{ MOYEN_TYPE_INCIDENT : "type demandé"
    TYPE_INCIDENT ||--o{ INCIDENT : "type"
    VEHICULE ||--|| VEHICULE_ETAT_RADIO : "état radio"
    VEHICULE ||--o{ VEHICULE_CAPTEUR_COURANT : "dernières mesures"

    UTILISATEUR ||--o| POMPIER : "profil pompier"
    UTILISATEUR ||--o{ JETON_FCM : "téléphones"
    UTILISATEUR ||--o{ INCIDENT : "déclare"
    UTILISATEUR ||--o{ CLE_IDEMPOTENCE : "requêtes"
    UTILISATEUR ||--o{ NOTIFICATION_PUSH : "destinataire"

    INCIDENT ||--o{ EVENEMENT_INCIDENT : "chronologie"
    INCIDENT ||--o{ INTERVENTION : "donne lieu à"
    INCIDENT ||--o{ DEMANDE_RENFORT : "renforts"
    DEMANDE_RENFORT ||--o{ DEMANDE_RENFORT_MOYEN : "moyens"
    DEMANDE_RENFORT |o--o{ INTERVENTION : "y répond"
    INTERVENTION ||--o{ AFFECTATION_VEHICULE : "véhicules"
    VEHICULE ||--o{ AFFECTATION_VEHICULE : "affecté"
    CASERNE ||--o{ AFFECTATION_VEHICULE : "caserne à l'engagement"
    AFFECTATION_VEHICULE ||--o{ ALERTE : "pompiers alertés"
    POMPIER ||--o{ ALERTE : "reçoit"
    INTERVENTION ||--o{ EQUIPIER : "personnel"
    POMPIER ||--o{ EQUIPIER : "engagé"
    AFFECTATION_VEHICULE |o--o{ EQUIPIER : "monte dans"
    ALERTE |o--o| EQUIPIER : "acceptée"
    INTERVENTION ||--o{ COMPTE_RENDU : "comptes rendus"
    POMPIER ||--o{ COMPTE_RENDU : "rédige"

    MISSION_PLANIFIEE ||--o{ RESERVATION_VEHICULE : "véhicules réservés"
    VEHICULE ||--o{ RESERVATION_VEHICULE : "réservé"
    MISSION_PLANIFIEE ||--o{ INSCRIPTION_MISSION : "volontaires"
    POMPIER ||--o{ INSCRIPTION_MISSION : "s'inscrit"
    MISSION_PLANIFIEE |o--o| INCIDENT : "lancée en (UC20)"
    MISSION_PLANIFIEE ||--o{ EVENEMENT_MISSION : "chronologie"

    VEHICULE ||--o{ POSITION_VEHICULE : "positions"
    VEHICULE ||--o{ MESURE_CAPTEUR : "télémétrie"
    CODE_CAPTEUR ||--o{ MESURE_CAPTEUR : "capteur"
    CODE_CAPTEUR ||--o{ VEHICULE_CAPTEUR_COURANT : "capteur"
    VEHICULE ||--o{ TRAME_RECUE : "montée radio"
    VEHICULE ||--o{ TRAME_EMISE : "descente radio"
```

---

## 3. Énumérations

Valeurs reprises des cycles de vie du SFD (§7). Les noms en base sont en majuscules sans accents. Les classes Java correspondantes sont dans le module partagé (C3).

| Énumération | Valeurs | Source |
|---|---|---|
| `statut_incident` | `SIGNALE`, `EN_ATTENTE_VALIDATION`, `EN_COURS_TRAITEMENT`, `RESOLU`, `CLOS`, `ANNULE` | SFD §7.1 |
| `statut_intervention` | `PROPOSEE`, `ENGAGEE`, `EN_COURS`, `SUR_PLACE`, `TERMINEE`, `REJETEE`, `ANNULEE` | SFD §7.2, `MOBILISATION` renommé `ENGAGEE` (§0, P7) 🤝 |
| `mode_intervention` | `AUTO` (calculée par le service de décision), `MANUELLE` (UC04, UC05 1a) | Revue §2.9 |
| `motif_intervention` | `INITIALE`, `RENFORT` (UC05), `MISSION_PLANIFIEE` (UC20) | Revue §2.9 |
| `statut_vehicule` | `DISPONIBLE`, `ENGAGE`, `EN_ROUTE`, `SUR_PLACE`, `RETOUR`, `INDISPONIBLE` (code radio 5 seulement), `RESERVE` | SFD §7.3 ; la panne décidée par l'administrateur est `en_service = false` (H13) |
| `statut_affectation_vehicule` | `PROPOSE`, `RETIRE` (retiré avant validation, UC03 2a), `ENGAGE`, `EN_ROUTE`, `SUR_PLACE`, `RETOUR`, `TERMINE`, `ANNULE`. Ordre de progression : `ENGAGE < EN_ROUTE < SUR_PLACE < RETOUR < TERMINE` (une trame ne fait jamais reculer) | Suit le véhicule *sur cette intervention* |
| `statut_pompier` | `INDISPONIBLE`, `DISPONIBLE`, `ALERTE`, `MOBILISE`, `RESERVE` | SFD §7.4, `ENGAGE` renommé `MOBILISE` (§0, P7) 🤝 |
| `statut_alerte` | `ENVOYEE`, `ACCEPTEE`, `REFUSEE`, `EXPIREE` (RG08, 2 min), `ANNULEE` | UC07, RG08 |
| `origine_equipier` | `ALERTE`, `MISSION_PLANIFIEE`, `MANUELLE` | |
| `statut_demande_renfort` | `EN_ATTENTE`, `ACCEPTEE`, `REFUSEE` | UC05 |
| `statut_mission` | `BROUILLON`, `OUVERTE`, `COMPLETE`, `EN_COURS`, `TERMINEE`, `ANNULEE` | SFD §7.5 |
| `statut_inscription` | `INSCRIT`, `VALIDEE` (RG21), `DESINSCRIT`, `ANNULEE` | UC19, RG21 |
| `type_compte` | `HUMAIN`, `OPERATEUR_SIMULE`, `POMPIER_SIMULE`. **Informatif seulement** (affichage, filtres de l'historique) : n'est jamais utilisé pour autoriser une action. Les comptes techniques (passerelle, simulation) n'ont pas de ligne `utilisateur` (P3). | UC13 2a, UC15, UC21 |
| `statut_trame_emise` | `EN_ATTENTE`, `ENVOYEE`, `ACQUITTEE`, `ECHEC` | SFD §10.2 |
| `plateforme_mobile` | `ANDROID`, `IOS` | C17 |
| `type_evenement_incident` | `INCIDENT_DECLARE`, `GRAVITE_MODIFIEE`, `PROPOSITION_CALCULEE`, `PROPOSITION_INCOMPLETE`, `INTERVENTION_VALIDEE`, `INTERVENTION_REJETEE`, `VEHICULE_AJOUTE`, `VEHICULE_RETIRE`, `ORDRE_MISSION_ACQUITTE`, `ORDRE_MISSION_ECHEC`, `ALERTE_ENVOYEE`, `ALERTE_ACCEPTEE`, `ALERTE_REFUSEE`, `ALERTE_EXPIREE`, `PLUS_DE_POMPIER_DISPONIBLE`, `EQUIPAGE_CONSTITUE`, `EQUIPAGE_INCOMPLET_AU_DEPART`, `DEPART`, `ARRIVEE`, `FIN`, `RETOUR_CASERNE`, `TRAME_INCOHERENTE`, `RENFORT_DEMANDE`, `RENFORT_ACCEPTE`, `RENFORT_REFUSE`, `COMPTE_RENDU`, `INTERVENTION_ANNULEE`, `INCIDENT_RESOLU`, `INCIDENT_CLOS`, `INCIDENT_ANNULE` | Journal (P2). **Pas de `CHECK` en base** : un journal en ajout seul ne doit jamais refuser une ligne ; la liste est tenue par l'énumération Java. |
| `type_evenement_mission` | `MISSION_CREEE`, `MISSION_MODIFIEE`, `VEHICULE_RESERVE`, `VEHICULE_LIBERE`, `NOTIFICATION_ENVOYEE`, `INSCRIPTION`, `DESINSCRIPTION`, `MISSION_COMPLETE`, `LANCEMENT_PROPOSE`, `MISSION_LANCEE`, `MISSION_TERMINEE`, `MISSION_ANNULEE` | Journal des missions (revue §2.7), pas de `CHECK` |
| `type_notification` | `ALERTE`, `MISSION_OUVERTE`, `MISSION_CONFIRMEE`, `MISSION_MODIFIEE`, `MISSION_ANNULEE`, `REPONSE_RENFORT` | H17 |

Les **rôles** restent dans Keycloak, seule source des droits : `operateur`, `operateur_simule` (nouveau : déclarer un incident et modifier la gravité des siens, H20), `administrateur`, `pompier` ; comptes techniques `passerelle`, `simulation` (C33, à mettre à jour). Ils ne sont pas copiés en base.

Codes numériques de la radio (SFD §10.2), gardés en `smallint` : type de trame (`0x01` à `0x7F`), code statut véhicule (1 = en route … 5 = indisponible), code capteur (table `code_capteur`), code type d'incident (`type_incident.code_radio`). **ID radio réservés** 🤝 : `0` (serveur) et `65535` (canal de la simulation, revue §2.4).

---

## 4. Tables : référentiels (UC12, RG14)

### `caserne`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `nom` | `varchar(100)` | NOT NULL, UNIQUE | |
| `adresse` | `varchar(255)` | NOT NULL | Géocodée par l'API Adresse (W5) |
| `position` | `geography(Point,4326)` | NOT NULL, index GiST | |
| `actif` | `boolean` | NOT NULL DEFAULT true | |

### `type_vehicule`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `code` | `varchar(10)` | NOT NULL, UNIQUE | FPT, EPA, VSAV… (SFD §9.1) |
| `libelle` | `varchar(100)` | NOT NULL | |
| `equipage_min` | `smallint` | NOT NULL, CHECK `>= 1` | RG09 |
| `actif` | `boolean` | NOT NULL DEFAULT true | |

### `type_incident`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `code` | `varchar(30)` | NOT NULL, UNIQUE | `INCENDIE_HABITATION`… |
| `code_radio` | `smallint` | NOT NULL, UNIQUE, CHECK `0..255` | 1 octet dans ORDRE DE MISSION. **Attribué automatiquement** (plus petit code libre) à la création, non modifiable ensuite |
| `libelle` | `varchar(100)` | NOT NULL | |
| `pictogramme` | `varchar(50)` | NOT NULL | Nom d'icône côté Angular |
| `duree_estimee_min` | `smallint` | NULL, CHECK `> 0` | Durée estimée d'une urgence de ce type (P4). Obligatoire pour tout type non système : `ck_type_incident_duree CHECK (systeme OR duree_estimee_min IS NOT NULL)` |
| `systeme` | `boolean` | NOT NULL DEFAULT false | `true` pour « Événement planifié » (UC20) : non modifiable, non supprimable, non proposé dans UC01 (H8) |
| `actif` | `boolean` | NOT NULL DEFAULT true | |

### `moyen_type_incident` (matrice du SFD §9.2)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `type_incident_id` | `bigint` | PK, FK → `type_incident` | |
| `gravite` | `smallint` | PK, CHECK `1..3` | RG07 |
| `type_vehicule_id` | `bigint` | PK, FK → `type_vehicule` | |
| `quantite` | `smallint` | NOT NULL, CHECK `>= 1` | Ex. « 2 FPT » |

### `vehicule`

Seules les données gérées par des personnes (administrateur, opérateurs) sont ici. L'état mis à jour par la radio est dans `vehicule_etat_radio` (§8.1), pour que les positions reçues toutes les 10 s n'entrent pas en conflit avec le verrou optimiste (revue §1.1).

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `id_radio` | `integer` | NOT NULL, UNIQUE, CHECK `1..65534` | Octets 1–2 de la trame ; UC12 3a. `0` et `65535` réservés 🤝 |
| `immatriculation` | `varchar(20)` | NOT NULL, UNIQUE | |
| `type_vehicule_id` | `bigint` | NOT NULL, FK | |
| `caserne_id` | `bigint` | NOT NULL, FK | |
| `statut` | `varchar(30)` | NOT NULL DEFAULT `'DISPONIBLE'`, CHECK `statut_vehicule` | État opérationnel. **Recopie** de l'affectation active, mise à jour dans la même transaction ; la garantie contre la double affectation est l'index `ux_affectation_vehicule_active` (§12.4) |
| `en_service` | `boolean` | NOT NULL DEFAULT true | Panne / maintenance décidée par l'administrateur (UC12). Une trame radio ne la change jamais (H13) |
| `simule` | `boolean` | NOT NULL DEFAULT false | Affichage QG seulement (UC12, UC16) |
| `actif` | `boolean` | NOT NULL DEFAULT true | Désactivé = retiré du parc |
| `version` | `integer` | NOT NULL DEFAULT 0 | `@Version` |

Un véhicule est **proposable** si `actif AND en_service AND statut = 'DISPONIBLE'` et s'il n'a pas de réservation qui empiète (P4).

### `code_capteur` (P6)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `code` | `smallint` | PK, CHECK `0..255` | Octet « code capteur » de la trame TÉLÉMÉTRIE |
| `libelle` | `varchar(100)` | NOT NULL | « Niveau d'eau »… ; `'Inconnu'` pour un code créé automatiquement |
| `unite` | `varchar(20)` | NOT NULL DEFAULT `''` | `%`, `°C`, `V` |
| `facteur` | `numeric(10,4)` | NOT NULL DEFAULT 1 | Valeur affichée = valeur brute × facteur (batterie : 0,01) |
| `declare` | `boolean` | NOT NULL DEFAULT true | `false` pour un code reçu mais pas encore déclaré par l'administrateur (H12) |

---

## 5. Tables : personnes et comptes (UC08, UC13, C17)

### `utilisateur`

Copie locale des comptes Keycloak **de personnes** (humaines ou simulées), pour les clés étrangères et l'historique. Keycloak est la source de l'identité : `identifiant`, `nom`, `prenom` sont rafraîchis depuis le jeton à chaque connexion (`preferred_username`, `family_name`, `given_name`).

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `keycloak_sub` | `varchar(255)` | NOT NULL, UNIQUE | Claim `sub` du jeton (P3). Pas `uuid` : un realm importé accepte n'importe quelle chaîne |
| `identifiant` | `varchar(100)` | NOT NULL, UNIQUE | |
| `nom` | `varchar(100)` | NOT NULL | |
| `prenom` | `varchar(100)` | NOT NULL | |
| `type_compte` | `varchar(30)` | NOT NULL DEFAULT `'HUMAIN'`, CHECK `type_compte` | Informatif seulement |
| `actif` | `boolean` | NOT NULL DEFAULT true | Vérifié à chaque requête (un jeton reste valable jusqu'à son expiration). Désactivation faite aussi dans Keycloak (`enabled = false`) |

### `pompier`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `utilisateur_id` | `bigint` | PK, FK → `utilisateur` | |
| `caserne_id` | `bigint` | NOT NULL, FK | UC13 étape 2 |
| `statut` | `varchar(30)` | NOT NULL DEFAULT `'INDISPONIBLE'`, CHECK `statut_pompier` | SFD §7.4 |
| `statut_modifie_le` | `timestamptz` | NOT NULL DEFAULT now() | Ordre des alertes (P5) |
| `actif` | `boolean` | NOT NULL DEFAULT true | `false` si le rôle `pompier` est retiré (UC13 étape 4) : plus alertable |
| `version` | `integer` | NOT NULL DEFAULT 0 | |

Index `(caserne_id, statut) WHERE actif` : effectifs par caserne (UC02) et choix des pompiers à alerter (P5).

### `jeton_fcm` (C17)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `utilisateur_id` | `bigint` | NOT NULL, FK | |
| `jeton` | `varchar(512)` | NOT NULL, UNIQUE | Un jeton FCM fait ~160 à 200 caractères ; un téléphone qui change de compte → la ligne est réattribuée |
| `plateforme` | `varchar(10)` | NOT NULL, CHECK `plateforme_mobile` | |
| `maj_le` | `timestamptz` | NOT NULL | |

Un jeton refusé par FCM (`UNREGISTERED`) est supprimé. Les pompiers simulés n'ont pas de jeton (H21) : l'absence de jeton n'est pas une erreur.

---

## 6. Tables : incidents et interventions (UC01 à UC07, UC09 à UC11)

### `incident`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `type_incident_id` | `bigint` | NOT NULL, FK | |
| `gravite` | `smallint` | NOT NULL, CHECK `1..3` | Modifiable (opérateur ; opérateur simulé sur ses incidents, H20) |
| `statut` | `varchar(30)` | NOT NULL DEFAULT `'SIGNALE'`, CHECK `statut_incident` | |
| `position` | `geography(Point,4326)` | NOT NULL, index GiST | |
| `adresse` | `varchar(255)` | NULL | Vide si placé à la main (UC01 2a) |
| `description` | `text` | NULL | |
| `date_survenance` | `timestamptz` | NOT NULL | |
| `declare_par` | `bigint` | NOT NULL, FK → `utilisateur` | |
| `declare_le` | `timestamptz` | NOT NULL DEFAULT now() | |
| `note_cloture` | `text` | NULL | UC06 étape 3 |
| `clos_par` / `clos_le` | `bigint` FK / `timestamptz` | NULL | |
| `motif_annulation` | `text` | NULL | UC06 1a |
| `version` | `integer` | NOT NULL DEFAULT 0 | |

Contraintes :
- `ck_incident_annule CHECK (statut <> 'ANNULE' OR motif_annulation IS NOT NULL)`
- `ck_incident_clos CHECK (statut <> 'CLOS' OR (clos_par IS NOT NULL AND clos_le IS NOT NULL))`

Index : `(statut)` partiel sur les statuts non terminaux (carte, relecture du service de décision) ; `(date_survenance)` et `(type_incident_id, date_survenance)` pour l'historique (UC14).

Le service de décision passe l'incident de `SIGNALE` à `EN_ATTENTE_VALIDATION` par `UPDATE incident SET statut = 'EN_ATTENTE_VALIDATION' WHERE id = :id AND statut = 'SIGNALE'` ; 0 ligne (incident annulé pendant le calcul) → il abandonne sa proposition.

### `evenement_incident` (P2)

Journal des faits marquants d'un incident (UC06, UC14). Une ligne est ajoutée **par le backend seul**, dans la même transaction que le changement qu'elle décrit, par une méthode unique (`JournalIncident.ajouter(...)`). Le service de décision n'y écrit pas : le backend ajoute `PROPOSITION_CALCULEE` quand il reçoit `NOTIFY proposition_prete`.

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `incident_id` | `bigint` | NOT NULL, FK | |
| `intervention_id` | `bigint` | NULL | FK composée `(intervention_id, incident_id)` → `intervention (id, incident_id)` |
| `vehicule_id` | `bigint` | NULL, FK | |
| `pompier_id` | `bigint` | NULL, FK → `pompier` | |
| `type` | `varchar(40)` | NOT NULL | Valeurs : `type_evenement_incident` (§3), sans `CHECK` |
| `auteur_id` | `bigint` | NULL, FK → `utilisateur` | NULL = le système |
| `horodatage` | `timestamptz` | NOT NULL DEFAULT now() | Pour une trame radio : l'horodatage de la trame |
| `detail` | `jsonb` | NOT NULL DEFAULT `'{}'` | Toujours une clé `"v"` (version du format) et les **libellés au moment de l'événement** (type d'incident, immatriculation, nom du pompier, caserne), pour que l'historique ne change pas si un référentiel est renommé. Ex. `{"v":1,"ancienne":1,"nouvelle":3}` |

Index `(incident_id, horodatage)`. Les lignes ne sont jamais modifiées ni supprimées.

### `demande_renfort` (UC05, RG15)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `incident_id` | `bigint` | NOT NULL, FK | |
| `intervention_id` | `bigint` | NOT NULL | Intervention d'où vient la demande ; FK composée `(intervention_id, incident_id)` |
| `demandee_par` | `bigint` | NOT NULL, FK → `utilisateur` | Pompier, ou opérateur (UC05 1a) |
| `message` | `varchar(500)` | NULL | |
| `statut` | `varchar(20)` | NOT NULL DEFAULT `'EN_ATTENTE'`, CHECK | |
| `traitee_par` / `traitee_le` | `bigint` FK / `timestamptz` | NULL | |
| `message_reponse` | `varchar(500)` | NULL | UC05 4a |

L'intervention qui répond à la demande porte `intervention.demande_renfort_id` (dès la proposition).

### `demande_renfort_moyen`

| Colonne | Type | Contraintes |
|---|---|---|
| `demande_renfort_id` | `bigint` | PK, FK |
| `type_vehicule_id` | `bigint` | PK, FK |
| `quantite` | `smallint` | NOT NULL, CHECK `>= 1` |

### `intervention`

La **proposition** du service de décision est une intervention `PROPOSEE` avec ses `affectation_vehicule` `PROPOSE`. Le service l'écrit puis envoie `NOTIFY proposition_prete` (W17).

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | `UNIQUE (id, incident_id)` pour les FK composées |
| `incident_id` | `bigint` | NOT NULL, FK | |
| `demande_renfort_id` | `bigint` | NULL, FK | Renseigné dès la proposition complémentaire (UC05) |
| `numero_radio` | `integer` | NULL, CHECK `1..65535` | « ID intervention » des trames (H10). **NULL tant que `PROPOSEE`**, attribué à la validation par `nextval('seq_numero_radio')` (séquence qui reboucle, §12.7) |
| `statut` | `varchar(30)` | NOT NULL, CHECK `statut_intervention` | |
| `mode` | `varchar(20)` | NOT NULL, CHECK `mode_intervention` | |
| `motif` | `varchar(20)` | NOT NULL, CHECK `motif_intervention` | |
| `nb_pompiers_proposes` | `smallint` | NULL | UC03 étape 1 |
| `moyens_manquants` | `jsonb` | NULL | UC03 3a : moyens de la matrice qui n'ont pas pu être proposés, ex. `{"v":1,"FPT":1}` |
| `valide_par` / `valide_le` | `bigint` FK / `timestamptz` | NULL | RG06 |
| `termine_le` | `timestamptz` | NULL | |
| `annule_le` | `timestamptz` | NULL | |
| `version` | `integer` | NOT NULL DEFAULT 0 | Deux opérateurs sur la même proposition (W13) |

Contraintes :
- `ck_intervention_validee CHECK (statut IN ('PROPOSEE','REJETEE') OR valide_par IS NOT NULL)` (RG06).
- `ck_intervention_numero CHECK (statut IN ('PROPOSEE','REJETEE') OR numero_radio IS NOT NULL)`.
- `ck_intervention_renfort CHECK ((motif = 'RENFORT') = (demande_renfort_id IS NOT NULL))`.
- **Une seule proposition ouverte** par incident et par demande de renfort (idempotence du service de décision, §12.5).
- `numero_radio` unique parmi les interventions actives (`ENGAGEE`, `EN_COURS`, `SUR_PLACE`). Le backend **ne retrouve pas** l'intervention d'une trame par ce numéro : il la retrouve par le véhicule (son affectation active) et compare le numéro de la trame à `affectation_vehicule.numero_radio` ; s'ils diffèrent, la trame est acquittée, ignorée et journalisée (`TRAME_INCOHERENTE`).

### `affectation_vehicule`

Un camion sur une intervention (§0 : *affectation*), avec les horaires de son parcours. `statut` ne décrit **que le camion** ; l'équipage est suivi par `equipage_constitue_le`, `alerte` et `equipier`.

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | `UNIQUE (id, intervention_id)` pour les FK composées |
| `intervention_id` | `bigint` | NOT NULL, FK | |
| `vehicule_id` | `bigint` | NOT NULL, FK | |
| `caserne_id` | `bigint` | NOT NULL, FK | Caserne du véhicule **au moment de l'engagement** (historique, UC14) |
| `statut` | `varchar(30)` | NOT NULL, CHECK `statut_affectation_vehicule` | |
| `numero_radio` | `integer` | NULL | Numéro envoyé dans l'ORDRE DE MISSION ; sert à contrôler les trames du retour, même après `TERMINEE` |
| `distance_m` | `integer` | NULL | |
| `duree_trajet_s` | `integer` | NULL | OSRM (W27) ; NULL si repli à vol d'oiseau |
| `rang_proposition` | `smallint` | NULL | NULL si ajouté par l'opérateur (UC03 2a) |
| `hors_compatibilite` | `boolean` | NOT NULL DEFAULT false | UC04 3a |
| `ordre_mission_le` | `timestamptz` | NULL | **Camion** : ordre de mission (trame 0x10) acquitté |
| `equipage_constitue_le` | `timestamptz` | NULL | **Pompiers** : équipage minimum atteint (RG09). Reste NULL si la mobilisation est désactivée (P8). Indépendant de `statut`, qui ne décrit que le camion (§0, P7) |
| `depart_le` / `arrivee_le` / `fin_le` / `retour_caserne_le` | `timestamptz` | NULL | Horodatages des trames STATUT |
| `derniere_trame_le` | `timestamptz` | NULL | Horodatage de la dernière trame STATUT appliquée : une trame plus ancienne est ignorée |

Contraintes :
- `UNIQUE (intervention_id, vehicule_id)`.
- **Index unique partiel** `ux_affectation_vehicule_active (vehicule_id) WHERE statut IN ('ENGAGE','EN_ROUTE','SUR_PLACE','RETOUR')` : un véhicule n'est engagé qu'une fois (UC04 5a, 409 RFC 9457).

### `alerte` (UC07, RG08, P5)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `intervention_id` | `bigint` | NOT NULL | |
| `affectation_vehicule_id` | `bigint` | NOT NULL | FK composée `(affectation_vehicule_id, intervention_id)` → `affectation_vehicule (id, intervention_id)` |
| `pompier_id` | `bigint` | NOT NULL, FK | |
| `statut` | `varchar(20)` | NOT NULL DEFAULT `'ENVOYEE'`, CHECK `statut_alerte` | |
| `rang` | `smallint` | NOT NULL | Ordre d'appel dans la liste du véhicule (P5) |
| `envoyee_le` | `timestamptz` | NOT NULL DEFAULT now() | |
| `expire_le` | `timestamptz` | NOT NULL | `envoyee_le + 2 min` (RG08) |
| `repondue_le` | `timestamptz` | NULL | |

Contraintes et index :
- `ux_alerte_en_attente (pompier_id) WHERE statut = 'ENVOYEE'` : une alerte en attente par pompier.
- `uq_alerte_intervention_pompier UNIQUE (intervention_id, pompier_id)` : un pompier n'est alerté qu'une fois par intervention (pas de réalerte après un refus).
- `ix_alerte_expiration (expire_le) WHERE statut = 'ENVOYEE'` pour la tâche d'expiration.
- Réponse **conditionnée au délai** : voir §12.8.

### `equipier`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `intervention_id` | `bigint` | NOT NULL, FK | |
| `pompier_id` | `bigint` | NOT NULL, FK | |
| `affectation_vehicule_id` | `bigint` | NULL | FK composée `(affectation_vehicule_id, intervention_id)`. Toujours renseigné si `origine = 'ALERTE'` ; à UC20, les inscrits sont répartis dans les véhicules réservés ; NULL seulement pour une mission sans véhicule (RG16) |
| `caserne_id` | `bigint` | NOT NULL, FK | Caserne du pompier au moment de l'engagement (UC14) |
| `origine` | `varchar(20)` | NOT NULL, CHECK `origine_equipier` | |
| `alerte_id` | `bigint` | NULL, FK, UNIQUE | |
| `mobilise_le` | `timestamptz` | NOT NULL DEFAULT now() | Renommé (§0) |
| `libere_le` | `timestamptz` | NULL | |

Contraintes : `UNIQUE (intervention_id, pompier_id)` ; `ux_equipier_actif (pompier_id) WHERE libere_le IS NULL` ; `ck_equipier_alerte CHECK (origine <> 'ALERTE' OR (alerte_id IS NOT NULL AND affectation_vehicule_id IS NOT NULL))`. RG09 compte les équipiers par `affectation_vehicule_id`.

### `compte_rendu` (UC11)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `intervention_id` | `bigint` | NOT NULL, FK | |
| `auteur_id` | `bigint` | NOT NULL, FK → `pompier` | |
| `texte` | `varchar(2000)` | NOT NULL | H19 |
| `cree_le` | `timestamptz` | NOT NULL DEFAULT now() | |

Le refus après clôture (UC11 1a) est contrôlé dans le service.

---

## 7. Tables : missions planifiées (UC17 à UC20, RG16 à RG22)

### `mission_planifiee`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `titre` | `varchar(150)` | NOT NULL | |
| `description` | `text` | NULL | |
| `debut` | `timestamptz` | NOT NULL | |
| `fin` | `timestamptz` | NOT NULL, `ck_mission_creneau CHECK (fin > debut)` | RG16 |
| `creneau` | `tstzrange` | GENERATED ALWAYS AS `(tstzrange(debut, fin, '[)'))` STORED | |
| `position` | `geography(Point,4326)` | NOT NULL | |
| `adresse` | `varchar(255)` | NULL | |
| `nb_pompiers_voulus` | `smallint` | NOT NULL, CHECK `>= 1` | RG16. Le service refuse avec un message clair de descendre sous `nb_inscrits` |
| `nb_inscrits` | `smallint` | NOT NULL DEFAULT 0, `ck_mission_places CHECK (nb_inscrits <= nb_pompiers_voulus)` | Dernière place (§12.3) |
| `statut` | `varchar(20)` | NOT NULL DEFAULT `'BROUILLON'`, CHECK `statut_mission` | |
| `cree_par` | `bigint` | NOT NULL, FK → `utilisateur` | |
| `derniere_notification_le` | `timestamptz` | NULL | UC18 |
| `lancement_propose_le` | `timestamptz` | NULL | UC20 étape 1 : le planificateur ne repropose pas le lancement |
| `incident_id` | `bigint` | NULL, FK, UNIQUE | Renseigné au lancement (UC20) |
| `version` | `integer` | NOT NULL DEFAULT 0 | |

« Début dans le futur » (RG16) : contrôle côté service. L'annulation (`ANNULEE`) passe dans la même transaction les réservations à `active = false` et les inscriptions à `ANNULEE`.

### `reservation_vehicule` (RG18, RG19)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `mission_id` | `bigint` | NOT NULL, FK | |
| `vehicule_id` | `bigint` | NOT NULL, FK | |
| `creneau` | `tstzrange` | NOT NULL | Copie du créneau (§12.2) |
| `active` | `boolean` | NOT NULL DEFAULT true | |

`UNIQUE (mission_id, vehicule_id)` et contrainte d'exclusion RG19 (§12.1).

### `inscription_mission` (UC19, RG20, RG21)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `mission_id` | `bigint` | NOT NULL, FK | |
| `pompier_id` | `bigint` | NOT NULL, FK | |
| `creneau` | `tstzrange` | NOT NULL | Copie du créneau (§12.2) |
| `statut` | `varchar(20)` | NOT NULL DEFAULT `'INSCRIT'`, CHECK `statut_inscription` | |
| `inscrit_le` | `timestamptz` | NOT NULL DEFAULT now() | |
| `desinscrit_le` | `timestamptz` | NULL | |

`ux_inscription_active (mission_id, pompier_id) WHERE statut IN ('INSCRIT','VALIDEE')` et contrainte d'exclusion RG20 (§12.2).

### `evenement_mission` (revue §2.7)

Même principe que `evenement_incident`, écrit par le backend seul.

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `mission_id` | `bigint` | NOT NULL, FK | |
| `type` | `varchar(40)` | NOT NULL | `type_evenement_mission` (§3), sans `CHECK` |
| `auteur_id` | `bigint` | NULL, FK → `utilisateur` | NULL = le système |
| `pompier_id` | `bigint` | NULL, FK | Inscription, désinscription |
| `vehicule_id` | `bigint` | NULL, FK | Réservation |
| `horodatage` | `timestamptz` | NOT NULL DEFAULT now() | |
| `detail` | `jsonb` | NOT NULL DEFAULT `'{}'` | Avec `"v"` et les libellés |

Index `(mission_id, horodatage)`.

---

## 8. Tables : radio, suivi et technique

### 8.1 `vehicule_etat_radio` (revue §1.1)

Une ligne par véhicule, créée avec lui. Mise à jour en SQL natif, **sans** `@Version`. Sert aussi de verrou pour traiter **en série** les trames d'un même véhicule (`SELECT … FOR UPDATE` au début du traitement d'une trame).

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `vehicule_id` | `bigint` | PK, FK → `vehicule` | |
| `derniere_position` | `geography(Point,4326)` | NULL, index GiST | Carte (W9) |
| `derniere_position_le` | `timestamptz` | NULL | « Position ancienne » (UC02 3a) |
| `derniere_vitesse_kmh` | `smallint` | NULL | |
| `dernier_cap_deg` | `smallint` | NULL, CHECK `0..359` | |
| `prochain_seq_descente` | `bigint` | NOT NULL DEFAULT 0 | Compteur des trames émises vers ce véhicule (H11) |

La dernière position n'est remplacée que par une position **plus récente** (`WHERE derniere_position_le IS NULL OR derniere_position_le < :horodatage`) : les trames rejouées par le tampon de la passerelle ne la font pas reculer.

### 8.2 `position_vehicule` (W9 : table classique, partitionnée)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `vehicule_id` | `bigint` | PK, FK | |
| `horodatage` | `timestamptz` | PK | Horodatage de la trame POSITION ; clé de partition |
| `recu_le` | `timestamptz` | NOT NULL DEFAULT now() | RG13 |
| `position` | `geography(Point,4326)` | NOT NULL | |
| `vitesse_kmh` | `smallint` | NULL, CHECK `0..255` | |
| `cap_deg` | `smallint` | NULL, CHECK `0..359` | |
| `en_intervention` | `boolean` | NOT NULL | Le véhicule avait une affectation active à la réception : décide de la rétention |

Clé primaire `(vehicule_id, horodatage)` : insertion par `INSERT … ON CONFLICT DO NOTHING`, donc une trame renvoyée par la passerelle n'est pas dupliquée. **Partitionnement déclaratif par semaine** sur `horodatage` (§12.9). Rétention : positions `en_intervention` gardées (trajet d'UC14) ; les autres supprimées au bout de 7 jours. Le trajet d'une affectation se lit entre `depart_le` et `retour_caserne_le`.

### 8.3 `mesure_capteur` (télémétrie, partitionnée)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `vehicule_id` | `bigint` | PK, FK | |
| `code_capteur` | `smallint` | PK, FK → `code_capteur` | Un code inconnu est d'abord créé dans `code_capteur` (`declare = false`, `ON CONFLICT DO NOTHING`), H12 |
| `horodatage` | `timestamptz` | PK | Clé de partition |
| `valeur_brute` | `smallint` | NOT NULL | Entier signé 2 octets (P6) |

On n'enregistre une mesure que si la valeur **a changé** depuis `vehicule_capteur_courant`, ou au plus **une par minute** et par capteur. Partitionnée par semaine, rétention 7 jours. Ordre de grandeur sans ce filtre : 2,6 millions de lignes par jour pour 50 véhicules (revue §1.7).

### 8.4 `vehicule_capteur_courant`

Dernière valeur de chaque capteur, pour UC02 et le WebSocket. Mise à jour par `UPSERT` à chaque trame TÉLÉMÉTRIE.

| Colonne | Type | Contraintes |
|---|---|---|
| `vehicule_id` | `bigint` | PK, FK |
| `code_capteur` | `smallint` | PK, FK |
| `valeur_brute` | `smallint` | NOT NULL |
| `horodatage` | `timestamptz` | NOT NULL |

### 8.5 `trame_recue` (anti-doublon RG11)

Seules les trames acquittées (STATUT) y passent.

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `vehicule_id` | `bigint` | NOT NULL, FK | |
| `numero_sequence` | `bigint` | NOT NULL | `bigint` sans borne tant que C26 n'est pas tranché |
| `empreinte` | `bytea` | NOT NULL | SHA-256 de la trame en clair |
| `type_trame` | `smallint` | NOT NULL | |
| `recue_le` | `timestamptz` | NOT NULL DEFAULT now() | |
| `trame` | `bytea` | NULL | Trame brute, pour le débogage |

`ux_trame_recue (vehicule_id, numero_sequence, empreinte)` : un renvoi (mêmes octets) est reconnu ; une **nouvelle** trame qui reprend un numéro après redémarrage du terminal a un autre horodatage, donc une autre empreinte, et est appliquée. Purge des lignes de plus de 24 h.

**Renvoi légitime ou rejeu malveillant (retour du jalon, point 5).** La distinction se fait à deux niveaux :

Le choix C26 (décidé le 11/12) met dans le nonce l'ID véhicule, le sens, le **n° de séquence** et un **horodatage**. Tout se joue sur cet horodatage : si c'est l'heure de l'événement (la même à chaque renvoi), un renvoi est octet pour octet identique à un rejeu, et le micro:bit serveur ne peut pas les distinguer. C'est exactement la remarque du jury. Proposition : l'horodatage du nonce est l'**heure d'émission**, reprise à chaque essai.

| | Renvoi légitime (pas d'ACK au bout de 2 s) | Rejeu malveillant (trame captée puis réémise) |
|---|---|---|
| N° de séquence (dans le nonce et dans la trame en clair) | **Le même** qu'au premier envoi | Le même que la trame captée |
| Horodatage d'émission (dans le nonce) | **Nouveau** : la trame est rechiffrée, donc chiffré et étiquette changent | **Ancien** : l'attaquant ne peut pas le changer sans casser l'étiquette d'authentification |
| Micro:bit serveur (anti-rejeu) | Accepte : couple (séquence, horodatage) jamais vu, horodatage récent | **Rejette** : couple déjà vu, ou horodatage hors de la fenêtre (ex. plus de 30 s). La trame n'atteint jamais la passerelle |
| Backend (`trame_recue`, anti-doublon) | Reconnaît le doublon (même séquence, même trame en clair) : réacquitte sans réappliquer | — |

Autrement dit, l'**anti-rejeu** est fait par les micro:bit avec l'horodatage d'émission, et l'**anti-doublon** par le backend avec le n° de séquence. Le backend ne voit ni clés ni nonces (C23) : la trame en clair qu'il reçoit ne contient pas l'horodatage d'émission, donc un renvoi lui arrive identique au premier envoi. 🤝 Points pour Théo (C26), hors de cette base : le micro:bit n'a pas d'horloge, l'heure doit venir de l'App Terrain (GPS) à la montée et de la passerelle à la descente ; et la liste des couples déjà vus doit tenir dans la mémoire du micro:bit serveur (fenêtre courte par camion).

### 8.6 `trame_emise` (descente : ORDRE DE MISSION, ANNULATION)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `vehicule_id` | `bigint` | NOT NULL, FK | |
| `type_trame` | `smallint` | NOT NULL | `0x10`, `0x11` (les ACK sortants ne sont pas conservés) |
| `numero_sequence` | `bigint` | NOT NULL | Tiré de `vehicule_etat_radio.prochain_seq_descente` |
| `intervention_id` | `bigint` | NULL, FK | |
| `trame` | `bytea` | NOT NULL | Trame en clair envoyée à la passerelle (C19) |
| `statut` | `varchar(20)` | NOT NULL, CHECK `statut_trame_emise` | |
| `nb_essais` | `smallint` | NOT NULL DEFAULT 0 | Renseigné par le compte rendu de la passerelle |
| `envoyee_le` | `timestamptz` | NULL | |
| `echeance_le` | `timestamptz` | NULL | Au-delà, sans ACK → `ECHEC` (alerte QG) |
| `acquittee_le` | `timestamptz` | NULL | |

`ux_trame_emise_attente (vehicule_id, numero_sequence) WHERE statut IN ('EN_ATTENTE','ENVOYEE')` : retrouver l'envoi à partir d'un ACK montant. 🤝 Proposition (H11) : les renvois au bout de 2 s sont faits par la passerelle, au plus près de la radio ; le backend suit le résultat final avec une échéance d'environ 15 s.

Depuis la décision du 11/12, les camions simulés sont joués par le **simulateur de camions** : un programme sur PC relié en série à un micro:bit dédié, qui émet par radio vers le micro:bit serveur (équipe IoT). Chaque camion simulé a son propre `id_radio` et sa propre clé, et ses trames passent par la même chaîne que celles d'un vrai camion : elles sont enregistrées ici comme les autres.

### 8.7 `cle_idempotence` (C16 : 24 h)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `utilisateur_id` | `bigint` | PK, FK | |
| `cle` | `uuid` | PK | En-tête `Idempotency-Key` |
| `empreinte_requete` | `bytea` | NOT NULL | SHA-256 de méthode + route + corps. Même clé, autre empreinte → 422 |
| `methode_route` | `varchar(200)` | NOT NULL | |
| `code_http` | `smallint` | NULL | NULL = requête en cours |
| `corps_reponse` | `jsonb` | NULL | |
| `cree_le` | `timestamptz` | NOT NULL DEFAULT now(), index | Purge horaire au-delà de 24 h |

La clé est écrite **dans la transaction métier** (§12.10).

### 8.8 `notification_push` (H17)

Trace des envois FCM, pour comprendre après coup pourquoi un pompier n'a rien reçu.

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `utilisateur_id` | `bigint` | NOT NULL, FK | |
| `type` | `varchar(30)` | NOT NULL, CHECK `type_notification` | |
| `objet_id` | `bigint` | NOT NULL | Id de l'alerte, de la mission ou de la demande de renfort |
| `envoyee_le` | `timestamptz` | NOT NULL DEFAULT now() | |
| `nb_jetons` | `smallint` | NOT NULL | 0 = pompier sans téléphone (pompier simulé, H21) |
| `resultat` | `varchar(100)` | NULL | Code d'erreur FCM éventuel |

Purge au-delà de 30 jours.

### 8.9 Contrat avec le service de décision (W11, W17)

**Migrations.** Les scripts Flyway sont dans `java/backend/src/main/resources/db/migration` (dépôt unique `sdmis`, projet Maven parent : voir `java/README.md`). Le module `decision` les lit directement depuis ce dossier pour ses tests, sans publication. Les tests Testcontainers du service de décision appliquent ces scripts. Le service tourne avec `spring.flyway.enabled=false` ; `ddl-auto=validate` en CI seulement. Règle de déploiement en deux temps : on **ajoute** (colonne, valeur d'énumération), on déploie les deux services, puis on s'en sert ; on ne retire qu'après le déploiement des deux.

**Rôle SQL `sdmis_decision`** (nom repris de `infra/AGENTS.md` et `docs/installation.md` du dépôt ; créé et doté de ses droits par une migration) :

| Droit | Tables |
|---|---|
| `SELECT` | référentiels, `vehicule`, `vehicule_etat_radio`, `pompier`, `incident`, `intervention`, `affectation_vehicule`, `demande_renfort`, `demande_renfort_moyen`, `reservation_vehicule`, `inscription_mission` |
| `INSERT`, `UPDATE` | `intervention`, `affectation_vehicule` |
| `UPDATE (statut, modifie_le)` | `incident` |

Le backend a son propre rôle, `sdmis_app`, propriétaire du schéma. Keycloak a sa base et son utilisateur (W24).

**Comment fonctionne la « sonnerie » de la base (retour du jalon, point 8).** `LISTEN` / `NOTIFY` est une fonction **de PostgreSQL lui-même** (présente depuis la version 9.0), **pas de PostGIS**, qui n'ajoute que les types et fonctions géographiques. Le fonctionnement :
1. Le service de décision ouvre une connexion et exécute `LISTEN incident_a_traiter` : il s'abonne au canal.
2. Le backend, dans la transaction qui insère l'incident, exécute `SELECT pg_notify('incident_a_traiter', '{"v":1,"incidentId":123}')`.
3. Au **commit** de cette transaction (jamais avant, et jamais si elle est annulée), PostgreSQL remet le message à toutes les connexions abonnées. Le message ne contient qu'un identifiant : le service relit ensuite l'incident en base.
4. Rien n'est stocké : un abonné déconnecté au moment du commit perd le message. D'où la **relecture toutes les 30 s** décrite plus bas, qui rattrape les oublis.

Pas de file de messages à héberger, et pas d'appel HTTP entre services (CDC §4.4). Charge utile limitée à 8 000 octets, largement suffisant pour un identifiant.

**Canaux `LISTEN/NOTIFY`.** Envoyés par `SELECT pg_notify(…)` dans la transaction qui écrit (livrés au commit). `LISTEN` utilise une connexion dédiée, hors du pool HikariCP. Charges utiles décrites dans le module partagé, avec une version :

| Canal | Émis par | Charge utile |
|---|---|---|
| `incident_a_traiter` | Backend : incident déclaré (UC01), demande de renfort (UC05), aggravation d'un incident engagé (UC15, H20) | `{"v":1,"incidentId":123,"demandeRenfortId":null}` |
| `proposition_prete` | Service de décision, après écriture de l'intervention `PROPOSEE` | `{"v":1,"interventionId":456}` |

**Relecture toutes les 30 s** : incidents `SIGNALE` sans intervention `PROPOSEE`, et demandes de renfort `EN_ATTENTE` sans intervention `PROPOSEE`. Un calcul en double est sans effet grâce aux index de §12.5 (`ON CONFLICT DO NOTHING`).

### 8.10 Données simulées et environnements (revue §2.6)

La simulation ne tourne que sur une base de **démonstration** (profil Spring `demo`), jamais sur une base qui contient des données réelles. Les données de démonstration (comptes simulés, véhicules simulés) sont dans un dossier de migrations à part (`db/demo`), ajouté à `spring.flyway.locations` par le profil `demo`, avec des `INSERT … ON CONFLICT DO NOTHING`. Le script de remise à zéro refuse de s'exécuter hors de ce profil.

### 8.11 Sauvegardes (W15)

`pg_dump` quotidien des bases applicative **et** `keycloak` au même moment (sinon les `sub` peuvent se désaligner à la restauration). Les partitions de `position_vehicule` et `mesure_capteur` sont exclues du dump quotidien (`--exclude-table-data`) et sauvegardées à part, une fois par semaine.

---

## 9. Propositions pour les choix encore ouverts

**Statut : proposé le 11/12, ajusté après la revue du même jour, à valider par l'équipe Web.** Une fois validées, les décisions sont à reporter dans `choix-techniques.md` ; le schéma les applique déjà.

### P1. Stockage des énumérations

| | |
|---|---|
| **Proposition** | `varchar(30)` + contrainte `CHECK` **nommée**, mappé par `@Enumerated(EnumType.STRING)`. Classes Java dans le module partagé (C3). Pas de `CHECK` sur les types d'événements des journaux. |
| **Pourquoi** | Hibernate le gère sans configuration ; ajouter ou retirer une valeur = `DROP CONSTRAINT ck_…` puis `ADD CONSTRAINT`. Le module partagé garantit que le backend et le service de décision connaissent les mêmes valeurs. |
| **Écarté** | Type `ENUM` PostgreSQL (on ne peut pas retirer une valeur) ; une table par énumération. |

### P2. Historique et chronologie (W14)

| | |
|---|---|
| **Proposition** | Mêmes tables avec statut + journaux `evenement_incident` et `evenement_mission`, écrits **par le backend seul** dans la transaction du changement. Libellés recopiés dans `detail`, caserne recopiée dans `affectation_vehicule` et `equipier`. |
| **Pourquoi** | UC14 demande une chronologie complète (qui a fait quoi, opérateur humain ou simulé) qui ne change pas si un référentiel est renommé. |
| **Écarté** | Tables d'historique (copie de chaque ligne) ; *event sourcing* ; horodatages seuls. |

### P3. Lien entre compte Keycloak et utilisateur (W20)

| | |
|---|---|
| **Proposition** | `utilisateur.keycloak_sub varchar(255)` UNIQUE. **Comptes humains** : créés par UC13 (§12.11, avec compensation). **Comptes simulés** : déclarés dans l'export du realm avec un identifiant fixe, recopiés par les migrations `db/demo`. **Comptes techniques** (passerelle, simulation) : pas de ligne `utilisateur`, reconnus par leur `azp` et leur rôle. Une requête d'un jeton à rôle `operateur`, `operateur_simule`, `administrateur` ou `pompier` dont le `sub` est inconnu → `403` (« compte non provisionné »). Identité rafraîchie depuis le jeton à chaque connexion ; `actif` vérifié à chaque requête. |
| **Écarté** | Création à la première connexion (pas de caserne connue) ; synchronisation périodique. |

### P4. Marge avant le créneau d'une mission (W28)

| | |
|---|---|
| **Proposition** | Créneau stocké `[debut, fin)` sans marge. À la proposition, une ressource réservée n'est pas proposée si `now() + durée estimée de l'urgence + trajet retour > debut` de sa réservation. Durée estimée : `type_incident.duree_estimee_min` ; trajet retour : la durée OSRM déjà calculée pour l'aller (`affectation_vehicule.duree_trajet_s`), comptée une seconde fois. |
| **Pourquoi** | Note du SFD §7.3 ; contraintes d'exclusion RG19 et RG20 simples ; missions consécutives possibles. |
| **Requête** | `NOT EXISTS (SELECT 1 FROM reservation_vehicule r WHERE r.vehicule_id = v.id AND r.active AND r.creneau && tstzrange(now(), now() + :duree))`, et la même chose avec `inscription_mission` pour les pompiers. Le `&&` exclut aussi les ressources **pendant** le créneau (RG18). |

### P5. Ordre des pompiers alertés (W29)

| | |
|---|---|
| **Proposition** | Alertes **par véhicule**, **par vagues** : on alerte en même temps autant de pompiers qu'il manque pour l'équipage minimum (RG09), puis le suivant à chaque refus ou expiration. Ordre : 1) disponibles de la caserne du véhicule, du plus anciennement disponible au plus récent (`statut_modifie_le` ; un refus remet le compteur à zéro, celui qui refuse repasse donc en fin de file) ; 2) autres casernes, de la plus proche à la plus lointaine ; 3) liste épuisée → l'opérateur est prévenu (UC07 2c, `PLUS_DE_POMPIER_DISPONIBLE`). Un pompier n'est alerté qu'une fois par intervention. Sélection en `FOR UPDATE SKIP LOCKED` (§12.8). |
| **Écarté** | Le plus proche d'abord (position inconnue) ; tous en même temps ; un par un. |

### P6. Codes capteurs (C29)

| | |
|---|---|
| **Proposition** | Table `code_capteur` paramétrable, chargée avec les 4 codes du SFD. Valeur brute en entier signé sur 2 octets (`smallint`). FK gardée : un code inconnu est créé automatiquement avec `declare = false`, que l'administrateur complète ensuite. |
| **À confirmer** 🤝 | Signe de la valeur dans la trame ; nombre de mesures par trame après l'ajout de l'étiquette d'authentification (C25), sans effet sur le schéma. |

### P7. Ordre des événements entre camion et pompiers (retour du jalon, points 1 et 4 ; H24)

| | |
|---|---|
| **Proposition** | À la validation, **deux suivis indépendants** démarrent en même temps : 1) **engagement du camion** : l'affectation passe `ENGAGE` et l'ordre de mission part aussitôt par radio ; 2) **mobilisation des pompiers** : les alertes partent (P5). Aucun des deux n'attend l'autre. Le départ (STATUT 1) vient du camion : le backend l'enregistre toujours (la radio dit ce qui se passe dans la réalité). S'il arrive alors que l'équipage n'est pas constitué, le backend écrit `EQUIPAGE_INCOMPLET_AU_DEPART` dans le journal et le QG l'affiche en avertissement. |
| **Pourquoi** | C'est ce que demande le retour : ne pas mélanger les deux. Le terminal du camion reçoit son ordre au plus tôt, comme dans une caserne où l'ordre de départ et le bip partent ensemble. Les pompiers rejoignent le camion, et RG09 reste visible sans bloquer un message radio qui décrit un fait accompli. Cela tranche aussi l'incohérence H24 du SFD (UC04 étape 5 contre §12.1). |
| **Écarté** | Envoyer l'ordre de mission seulement une fois l'équipage constitué (SFD §12.1) : le camion dépend de l'App Pompier, ce qui contredit aussi la priorité POC (P8), et l'ordre peut attendre plusieurs minutes de refus. |
| **Effet sur le schéma** | `affectation_vehicule.equipage_constitue_le` (nouveau) ; `intervention.statut` `MOBILISATION` renommé `ENGAGEE` ; `pompier.statut` `ENGAGE` renommé `MOBILISE` ; `equipier.engage_le` renommé `mobilise_le` ; nouveaux types de journal `EQUIPAGE_CONSTITUE` et `EQUIPAGE_INCOMPLET_AU_DEPART`. 🤝 À reporter dans le SFD §7.2, §7.4 et §12.1. |

### P8. POC sans App Pompier (retour du jalon, point 3)

| | |
|---|---|
| **Proposition** | La mobilisation des pompiers est **désactivable par configuration** (`sdmis.mobilisation-pompiers.active=false` dans `application.yml`, pas en base). Désactivée : aucune alerte n'est envoyée, aucun `equipier` n'est créé, RG09 n'est pas contrôlé, `equipage_constitue_le` reste NULL et le QG affiche « équipage non suivi ». Le parcours d'un incident devient : déclaration → proposition → validation → **ordre de mission** → départ, arrivée, fin par radio → clôture. |
| **Pourquoi** | Grâce à P7, le suivi du camion ne dépend pas des pompiers : il suffit de ne pas lancer le second suivi. Aucune table n'est à changer, `alerte` et `equipier` sont déjà facultatives. On active la mobilisation quand l'App Pompier et Firebase sont prêts, sans migration. |
| **Effet sur le schéma** | Aucun. Ordre de développement conseillé des tables : référentiels, `incident`, `intervention`, `affectation_vehicule`, radio et suivi (§8) d'abord ; `pompier`, `alerte`, `equipier`, `jeton_fcm`, `notification_push`, puis les missions planifiées, ensuite. |

---

## 10. Correspondance avec les cas d'usage

### 10.1 Cas d'usage → tables

**É** = écrite, **L** = lue. `evenement_incident`, `evenement_mission` et `cle_idempotence` sont écrites par presque tous les cas d'usage métier ; elles sont indiquées quand elles jouent un rôle particulier.

| UC | Acteur (réel ou simulé) | Tables écrites (É) | Tables lues (L) |
|---|---|---|---|
| UC01 Déclarer un incident | Opérateur QG, **opérateur simulé** (rôle `operateur_simule`) | `incident`, `evenement_incident` ; `NOTIFY incident_a_traiter` | `type_incident`, `utilisateur`, `incident` (doublon proche, 2b) |
| UC02 Superviser | Opérateur QG | — | `incident`, `intervention`, `affectation_vehicule`, `vehicule`, `vehicule_etat_radio`, `vehicule_capteur_courant`, `caserne`, `pompier`, `mission_planifiee`, `demande_renfort` |
| UC03 Valider la pré-affectation | Opérateur QG ; service de décision | `intervention` (`PROPOSEE` → `ENGAGEE`, `numero_radio`), `affectation_vehicule`, `vehicule.statut`, `incident.statut`, `alerte`, `trame_emise`, `notification_push` | `moyen_type_incident`, `type_vehicule`, `reservation_vehicule`, `inscription_mission`, `vehicule_etat_radio` |
| UC04 Intervention manuelle | Opérateur QG | comme UC03, `mode = 'MANUELLE'` | `vehicule`, `reservation_vehicule` (3b) |
| UC05 Renfort | Pompier, **pompier simulé** ; Opérateur QG | `demande_renfort`, `demande_renfort_moyen` ; `NOTIFY incident_a_traiter` ; `intervention` (`motif = 'RENFORT'`, `demande_renfort_id`) ; `notification_push` (réponse) | `intervention`, `equipier` |
| UC06 Clôturer | Opérateur QG | `incident` (`CLOS` / `ANNULE`) | `intervention`, `affectation_vehicule`, `compte_rendu`, `evenement_incident` |
| UC07 Accepter une alerte | Pompier, **pompier simulé** | `alerte`, `equipier`, `pompier.statut` | `jeton_fcm`, `intervention`, `incident`, `vehicule`, `caserne` |
| UC08 Disponibilité | Pompier, **pompier simulé** | `pompier.statut` | `inscription_mission`, `alerte`, `equipier` |
| UC09 Départ / arrivée | Équipe véhicule, **véhicule simulé** | `trame_recue`, `affectation_vehicule`, `vehicule.statut`, `intervention.statut`, `vehicule_etat_radio`, `position_vehicule`, `mesure_capteur`, `vehicule_capteur_courant` | `vehicule` (par `id_radio`), affectation active du véhicule |
| UC10 Fin d'intervention | Équipe véhicule, **véhicule simulé** | `trame_recue`, `affectation_vehicule`, `vehicule.statut`, `intervention.statut` (verrou du parent), `incident.statut` (`RESOLU`), `equipier.libere_le`, `pompier.statut` | `affectation_vehicule` |
| UC11 Compte rendu | Pompier, **pompier simulé** | `compte_rendu` | `equipier`, `incident.statut` |
| UC12 Référentiels | Administrateur | `caserne`, `type_vehicule`, `type_incident`, `moyen_type_incident`, `vehicule` (+ `vehicule_etat_radio`), `code_capteur` | — |
| UC13 Comptes | Administrateur | `utilisateur`, `pompier` (+ Keycloak, avec compensation) | `caserne` |
| UC14 Historique | Opérateur, Administrateur | — | `incident`, `evenement_incident`, `intervention`, `affectation_vehicule` (caserne recopiée), `equipier`, `compte_rendu`, `position_vehicule` |
| UC15 Générer des incidents | Simulation | via UC01 ; évolution : `incident.gravite` + `evenement_incident` (`GRAVITE_MODIFIEE`) par l'opérateur simulé sur ses incidents (H20) | — |
| UC16 Simuler les véhicules | **Simulateur de camions** : programme sur PC relié en série à un micro:bit dédié (équipe IoT, décision du 11/12) ; ne fait plus partie du module de simulation | via la radio, comme un vrai camion (UC09, UC10) | `vehicule.simule` (affichage) |
| UC17 Créer une mission | Opérateur QG | `mission_planifiee`, `reservation_vehicule`, `evenement_mission` | `vehicule`, `reservation_vehicule` |
| UC18 Notifier les volontaires | Opérateur QG | `mission_planifiee`, `notification_push`, `evenement_mission` | `jeton_fcm` |
| UC19 S'inscrire | Pompier, **pompier simulé** | `inscription_mission`, `mission_planifiee`, `evenement_mission` | `mission_planifiee` |
| UC20 Lancer la mission | Opérateur QG (proposé par le système) | `mission_planifiee` (`lancement_propose_le`, `EN_COURS`, `incident_id`), `incident`, `intervention` (`motif = 'MISSION_PLANIFIEE'`), `affectation_vehicule`, `equipier`, `trame_emise` | `reservation_vehicule`, `inscription_mission` |
| UC21 Simuler les pompiers | Simulation | via l'API de l'App Pompier (UC05, UC07, UC08, UC11, UC19) | mêmes lectures qu'un vrai pompier (H21) |

### 10.2 Tables → cas d'usage

| Table | Domaine | Créée / modifiée par | Lue par |
|---|---|---|---|
| `caserne`, `type_vehicule`, `type_incident`, `moyen_type_incident`, `code_capteur` | Référentiels | UC12 (`code_capteur` aussi par la télémétrie) | UC01 à UC04, UC07, UC09, UC17, service de décision |
| `vehicule` | Référentiels + état | UC12 ; statut : UC03, UC04, UC09, UC10, UC20 | UC02, UC03, UC04, UC17 |
| `vehicule_etat_radio`, `vehicule_capteur_courant` | Suivi radio | trames POSITION et TÉLÉMÉTRIE | UC02, service de décision |
| `utilisateur`, `pompier` | Comptes | UC13, connexion ; `pompier.statut` : UC07, UC08, UC10, UC20 | partout |
| `jeton_fcm`, `notification_push` | Comptes, notifications | App Pompier (C17) ; envois FCM | UC05, UC07, UC18, UC19 |
| `incident` | Incidents | UC01, UC06, UC15, UC20, service de décision (statut) | UC02, UC14 |
| `evenement_incident`, `evenement_mission` | Historique | backend seul | UC06, UC14 |
| `intervention`, `affectation_vehicule` | Interventions | UC03, UC04, UC05, UC09, UC10, UC20, service de décision | UC02, UC06, UC14 |
| `alerte`, `equipier` | Personnel engagé | UC03, UC04, UC07, UC10, UC20 | UC02, UC05, UC08, UC11 |
| `demande_renfort`, `demande_renfort_moyen` | Renforts | UC05 | UC02, service de décision |
| `compte_rendu` | Terrain | UC11 | UC06, UC14 |
| `mission_planifiee`, `reservation_vehicule`, `inscription_mission` | Missions | UC17 à UC20 | UC02, UC04, UC08, service de décision |
| `position_vehicule`, `mesure_capteur` | Suivi radio | UC09, UC10, UC16 | UC14 |
| `trame_recue`, `trame_emise` | Technique radio | réception et émission des trames | — |
| `cle_idempotence` | Technique API | requêtes de l'App Pompier | — |

### 10.3 Ce que la simulation laisse en base

La simulation n'écrit jamais directement en base (CDC §3.1) et ne tourne que sur une base de démonstration (§8.10). Depuis le 11/12, le **module de simulation** (Java) joue les incidents, les opérateurs simulés et les pompiers simulés, tous par l'API ; les **camions simulés** sont sur un 3e micro:bit, côté radio. Ni l'un ni l'autre ne fait plus que les systèmes réels : ils les imitent, avec les mêmes droits et les mêmes canaux.

| Simulation | Trace en base | Comment la reconnaître |
|---|---|---|
| Opérateurs simulés (UC15 → UC01) | `incident`, `evenement_incident` | `declare_par` / `auteur_id` → `utilisateur.type_compte = 'OPERATEUR_SIMULE'` |
| Incidents transmis à l'opérateur humain (UC15, 2e mode) | `incident` saisi par un compte `HUMAIN` | **Indiscernable** d'un vrai appel : c'est pourquoi la simulation ne tourne que sur une base de démonstration |
| Camions simulés (UC16, 3e micro:bit) | `position_vehicule`, `mesure_capteur`, `trame_recue`, `affectation_vehicule`… | `vehicule.simule = true` ; leurs trames sont identiques à celles d'un vrai camion |
| Pompiers simulés (UC21) | `alerte`, `equipier`, `inscription_mission`, `compte_rendu`, `demande_renfort` | `utilisateur.type_compte = 'POMPIER_SIMULE'` |

---

## 11. Hypothèses de modélisation et points à valider

| # | Hypothèse | Statut |
|---|---|---|
| H8 | « Événement planifié » est un `type_incident` avec `systeme = true`, créé par migration, non modifiable (code radio compris). | À valider |
| H9 | Le statut **Réservé** est stocké et posé par une tâche planifiée au début du créneau. Le service de décision ne s'y fie **jamais** : il applique la requête de P4. | À valider |
| H10 | `numero_radio` distinct de `id`, attribué à la validation par une séquence qui reboucle ; l'intervention d'une trame est retrouvée par le véhicule. | Corrigé (v0.3) |
| H11 | 🤝 Les renvois au bout de 2 s sont faits par la passerelle ; le backend suit le résultat final (`echeance_le` ≈ 15 s). Numéros de séquence en `bigint` en attendant C26. | À valider avec l'équipe Mobile |
| H12 | Un code capteur inconnu est créé automatiquement (`declare = false`) ; la FK est gardée. | Corrigé (v0.3) |
| H13 | `en_service` (administrateur) séparé du statut opérationnel ; `INDISPONIBLE` = code radio 5 seulement. | Corrigé (v0.3) |
| H15 | Un renfort accepté est une **nouvelle intervention** (`motif = 'RENFORT'`) sur le même incident. | À valider |
| H16 | Comptes simulés dans `utilisateur` (`type_compte`), véhicules simulés `simule = true`, simulation sur base de démonstration seulement. | À valider |
| H17 | Table `notification_push` ajoutée. | Ajouté (v0.3), facultatif |
| H18 | `position_vehicule` et `mesure_capteur` partitionnées par semaine ; positions en intervention gardées, le reste purgé à 7 jours. | Corrigé (v0.3) |
| H19 | Longueurs de texte arbitraires (2 000, 500). | À valider |
| H20 | Un **opérateur simulé** (rôle Keycloak `operateur_simule`) peut déclarer un incident et modifier la gravité des incidents qu'il a déclarés, sauf s'ils sont clos ou annulés. Une aggravation d'un incident déjà engagé envoie `NOTIFY incident_a_traiter` (proposition complémentaire). | ⚠️ **À corriger dans le SFD** : UC13 2a dit « ne peut que déclarer des incidents » |
| H21 | Les **pompiers simulés n'ont pas de jeton FCM**. La simulation interroge l'API de l'App Pompier (`GET /api/v1/moi/alertes?statut=ENVOYEE`, `GET /api/v1/missions?statut=OUVERTE`) toutes les 5 s environ. Le client « mot de passe direct » de la simulation est désactivé dans le realm de production. | À valider |
| H22 | La durée estimée dépend du type seulement, pas de la gravité. | À valider, peut attendre |
| H23 | 🤝 ID radio réservés : `0` (serveur). La réservation de `65535` pour la simulation **n'est plus utile** depuis que les camions simulés sont sur un 3e micro:bit avec leurs propres ID ; `id_radio` peut revenir à `1..65535`. | Revu (v0.4), à valider avec l'équipe Radio |
| H24 | Incohérence du SFD sur le moment de l'ORDRE DE MISSION (UC04 étape 5 contre RG09 et §12.1). | Réponse proposée par P7 (v0.4) : à la validation, en parallèle des alertes. 🤝 SFD à corriger |
| H25 | Les camions simulés du 3e micro:bit sont déclarés dans `vehicule` comme des camions réels (`simule = true` pour l'affichage seulement) ; leurs clés sont dérivées de la clé principale comme celles des vrais camions, sur les micro:bit. | Nouveau (v0.4), à valider avec l'équipe Radio |
| H26 | Les renommages de P7 (`ENGAGEE`, `MOBILISE`) sont repris dans le SFD, le code partagé (énumérations) et l'App QG. | Nouveau (v0.4), à valider par l'équipe |

---

## 12. Annexe : DDL des contraintes délicates

À reprendre dans `V1__schema_initial.sql`.

### 12.1 RG19 : un véhicule, pas deux missions qui se chevauchent

```sql
CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE reservation_vehicule
  ADD CONSTRAINT ex_reservation_vehicule_chevauchement
  EXCLUDE USING gist (vehicule_id WITH =, creneau WITH &&)
  WHERE (active);
```

### 12.2 RG20 : un pompier, pas deux missions qui se chevauchent

```sql
ALTER TABLE inscription_mission
  ADD CONSTRAINT ex_inscription_chevauchement
  EXCLUDE USING gist (pompier_id WITH =, creneau WITH &&)
  WHERE (statut IN ('INSCRIT', 'VALIDEE'));

CREATE FUNCTION propager_creneau_mission() RETURNS trigger AS $$
BEGIN
  UPDATE reservation_vehicule SET creneau = NEW.creneau WHERE mission_id = NEW.id;
  UPDATE inscription_mission  SET creneau = NEW.creneau WHERE mission_id = NEW.id;
  RETURN NEW;
END $$ LANGUAGE plpgsql;

CREATE TRIGGER trg_mission_creneau
  AFTER UPDATE OF debut, fin ON mission_planifiee
  FOR EACH ROW EXECUTE FUNCTION propager_creneau_mission();
```

Un nouveau créneau qui crée un chevauchement fait échouer toute la mise à jour : comportement voulu.

### 12.3 UC19 2b : la dernière place

```sql
UPDATE mission_planifiee
   SET nb_inscrits = nb_inscrits + 1, version = version + 1
 WHERE id = :missionId AND statut = 'OUVERTE'
RETURNING nb_inscrits, nb_pompiers_voulus;
-- 0 ligne : mission plus ouverte → refus. Violation de ck_mission_places → refus (2b).
-- nb_inscrits = nb_pompiers_voulus : COMPLETE + inscriptions VALIDEE (RG21), même transaction.

INSERT INTO inscription_mission (mission_id, pompier_id, creneau)
SELECT id, :pompierId, creneau FROM mission_planifiee WHERE id = :missionId;
-- Violation de ex_inscription_chevauchement : RG20.
```

### 12.4 UC04 5a : un véhicule engagé une seule fois

```sql
CREATE UNIQUE INDEX ux_affectation_vehicule_active
  ON affectation_vehicule (vehicule_id)
  WHERE statut IN ('ENGAGE', 'EN_ROUTE', 'SUR_PLACE', 'RETOUR');
```

### 12.5 Idempotence du service de décision

```sql
CREATE UNIQUE INDEX ux_intervention_proposee_incident
  ON intervention (incident_id)
  WHERE statut = 'PROPOSEE' AND demande_renfort_id IS NULL;

CREATE UNIQUE INDEX ux_intervention_proposee_renfort
  ON intervention (demande_renfort_id)
  WHERE statut = 'PROPOSEE';

CREATE UNIQUE INDEX ux_intervention_numero_radio_actif
  ON intervention (numero_radio)
  WHERE statut IN ('ENGAGEE', 'EN_COURS', 'SUR_PLACE');
```

Le service insère sa proposition avec `ON CONFLICT DO NOTHING` ; aucune ligne insérée → un autre calcul l'a déjà fait, il s'arrête.

### 12.6 Transitions qui dépendent des lignes sœurs (UC10)

```sql
-- Dans la transaction de traitement d'une trame STATUT « fin » :
SELECT 1 FROM vehicule_etat_radio WHERE vehicule_id = :vehiculeId FOR UPDATE;  -- trames du véhicule en série
SELECT 1 FROM intervention WHERE id = :interventionId FOR UPDATE;              -- véhicules de l'intervention en série

UPDATE affectation_vehicule
   SET statut = 'RETOUR', fin_le = :t, derniere_trame_le = :t
 WHERE id = :affectationId
   AND statut IN ('ENGAGE', 'EN_ROUTE', 'SUR_PLACE')          -- jamais en arrière
   AND (derniere_trame_le IS NULL OR derniere_trame_le < :t);  -- trame plus ancienne ignorée

UPDATE intervention SET statut = 'TERMINEE', termine_le = :t
 WHERE id = :interventionId
   AND statut IN ('ENGAGEE', 'EN_COURS', 'SUR_PLACE')
   AND NOT EXISTS (SELECT 1 FROM affectation_vehicule
                    WHERE intervention_id = :interventionId
                      AND statut IN ('ENGAGE', 'EN_ROUTE', 'SUR_PLACE'));

-- Si l'intervention vient de passer TERMINEE : même schéma au niveau de l'incident
SELECT 1 FROM incident WHERE id = :incidentId FOR UPDATE;
UPDATE incident SET statut = 'RESOLU'
 WHERE id = :incidentId AND statut = 'EN_COURS_TRAITEMENT'
   AND NOT EXISTS (SELECT 1 FROM intervention
                    WHERE incident_id = :incidentId
                      AND statut IN ('PROPOSEE', 'ENGAGEE', 'EN_COURS', 'SUR_PLACE'));
```

Les verrous sont toujours pris dans le même ordre (véhicule, intervention, incident) pour éviter les interblocages.

### 12.7 Numéro radio d'intervention

```sql
CREATE SEQUENCE seq_numero_radio MINVALUE 1 MAXVALUE 65535 CYCLE;

-- À la validation (UC03, UC04, UC20) :
UPDATE intervention
   SET statut = 'ENGAGEE', numero_radio = nextval('seq_numero_radio'),
       valide_par = :operateur, valide_le = now(), version = version + 1
 WHERE id = :id AND version = :version AND statut = 'PROPOSEE';
-- Violation de ux_intervention_numero_radio_actif (après 65 535 validations,
-- si une intervention très ancienne est encore active) : réessayer avec la valeur suivante.
```

### 12.8 Alertes : sélection et réponse

```sql
-- Choix des candidats pour un véhicule (P5) :
SELECT p.utilisateur_id FROM pompier p
 WHERE p.actif AND p.statut = 'DISPONIBLE'
   AND NOT EXISTS (SELECT 1 FROM alerte a
                    WHERE a.intervention_id = :interventionId AND a.pompier_id = p.utilisateur_id)
   AND NOT EXISTS (SELECT 1 FROM inscription_mission i
                    WHERE i.pompier_id = p.utilisateur_id AND i.statut IN ('INSCRIT','VALIDEE')
                      AND i.creneau && tstzrange(now(), now() + :duree))
 ORDER BY (p.caserne_id = :caserneVehicule) DESC, :distanceCaserne, p.statut_modifie_le
 LIMIT :nbManquants
 FOR UPDATE OF p SKIP LOCKED;
-- puis, même transaction : pompier.statut = 'ALERTE' et INSERT INTO alerte.

-- Réponse du pompier :
UPDATE alerte SET statut = 'ACCEPTEE', repondue_le = now()
 WHERE id = :alerteId AND pompier_id = :moi
   AND statut = 'ENVOYEE' AND expire_le > now();
-- 0 ligne → 409 « alerte expirée ou déjà traitée ».
```

### 12.9 Partitionnement du suivi

```sql
CREATE TABLE position_vehicule (
  vehicule_id     bigint      NOT NULL REFERENCES vehicule(id),
  horodatage      timestamptz NOT NULL,
  recu_le         timestamptz NOT NULL DEFAULT now(),
  position        geography(Point,4326) NOT NULL,
  vitesse_kmh     smallint CHECK (vitesse_kmh BETWEEN 0 AND 255),
  cap_deg         smallint CHECK (cap_deg BETWEEN 0 AND 359),
  en_intervention boolean     NOT NULL,
  CONSTRAINT pk_position_vehicule PRIMARY KEY (vehicule_id, horodatage)
) PARTITION BY RANGE (horodatage);

CREATE TABLE mesure_capteur (
  vehicule_id  bigint      NOT NULL REFERENCES vehicule(id),
  code_capteur smallint    NOT NULL REFERENCES code_capteur(code),
  horodatage   timestamptz NOT NULL,
  valeur_brute smallint    NOT NULL,
  CONSTRAINT pk_mesure_capteur PRIMARY KEY (vehicule_id, code_capteur, horodatage)
) PARTITION BY RANGE (horodatage);

-- Une tâche planifiée du backend crée les partitions des deux semaines à venir
-- (et une partition DEFAULT de secours) :
CREATE TABLE position_vehicule_2026s51 PARTITION OF position_vehicule
  FOR VALUES FROM ('2026-12-14') TO ('2026-12-21');

-- Purge : mesures → DROP de la partition de plus de 7 jours ;
-- positions → DELETE ... WHERE NOT en_intervention sur la partition échue, puis VACUUM.
```

### 12.10 Clé d'idempotence dans la transaction métier

```sql
BEGIN;
INSERT INTO cle_idempotence (utilisateur_id, cle, empreinte_requete, methode_route)
VALUES (:u, :cle, :empreinte, :route)
ON CONFLICT DO NOTHING;
-- 0 ligne insérée : relire la ligne (une requête concurrente attend ici le commit de la première).
--   empreinte différente → 422 ; code_http renseigné → rejouer la réponse.
-- 1 ligne insérée : traitement métier, puis
UPDATE cle_idempotence SET code_http = :code, corps_reponse = :corps
 WHERE utilisateur_id = :u AND cle = :cle;
COMMIT;
```

### 12.11 Création d'un compte (UC13)

1. Chercher le compte Keycloak par `username` : s'il existe déjà (renvoi après une expiration), reprendre son `sub`.
2. Ouvrir la transaction, insérer `utilisateur` (et `pompier`).
3. Créer le compte dans Keycloak (API d'administration), récupérer le `sub`, le mettre à jour en base.
4. Commit. En cas d'échec du commit : supprimer le compte Keycloak créé à l'étape 3 (compensation) et renvoyer l'erreur.

### 12.12 Index spatiaux et index utiles

```sql
CREATE INDEX ix_incident_position       ON incident            USING gist (position);
CREATE INDEX ix_vehicule_etat_position  ON vehicule_etat_radio USING gist (derniere_position);
CREATE INDEX ix_caserne_position        ON caserne             USING gist (position);
CREATE INDEX ix_mission_position        ON mission_planifiee   USING gist (position);
CREATE INDEX ix_incident_date           ON incident (date_survenance);
CREATE INDEX ix_pompier_caserne_statut  ON pompier (caserne_id, statut) WHERE actif;
CREATE UNIQUE INDEX ux_trame_recue      ON trame_recue (vehicule_id, numero_sequence, empreinte);
CREATE UNIQUE INDEX ux_trame_emise_attente ON trame_emise (vehicule_id, numero_sequence)
  WHERE statut IN ('EN_ATTENTE', 'ENVOYEE');
-- + un index par clé étrangère (§1), vérifié en CI.
```
