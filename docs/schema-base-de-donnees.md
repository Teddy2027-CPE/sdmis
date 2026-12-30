# Schéma de la base de données

**Projet :** Système de gestion et de suivi des incidents pour le SDMIS de Lyon (4IRC – Projet scientifique)
**Version :** 0.6, 28/12/2026 (noms en anglais)
**Version 0.5 :** 22/12/2026 (revue du modèle, parcours rejoués sur PostgreSQL 17 + PostGIS : accès concurrents, droits du service de décision, cycles de vie sans impasse, état « Réservé » déduit et non stocké, tables de suivi non partitionnées)
**Versions précédentes :** 0.4 du 11/12/2026 (retours du jalon de validation) ; 0.3 et 0.2 du 11/12/2026 ; 0.1 du 10/12/2026 (premier jet)
**Sources :** SFD v0.9 (`docs/SFD.md`), choix techniques v1.16 (`docs/choix-techniques.md`), points à définir (`docs/STG-points-a-definir.md`), revue du schéma (document de travail, hors dépôt)
**Diagrammes :** modèle conceptuel `docs/modele-conceptuel-donnees.png` ; modèle physique en Mermaid au §2.2 (affiché par GitHub)

**Base retenue (W6, décidé) :** PostgreSQL + PostGIS, accès par JPA / Hibernate (+ Hibernate Spatial), migrations Flyway, le backend est seul propriétaire du schéma (W11). Le service de décision lit et écrit dans la même base, avec un utilisateur SQL aux droits limités (§8.9), et communique par `LISTEN/NOTIFY` (W17). Keycloak a sa propre base `keycloak` sur le même serveur (W24) : elle n'est pas décrite ici.

> Ce document **propose** un modèle. Les choix qui n'étaient pas tranchés dans `choix-techniques.md` sont signalés par 🟡 : le §9 propose une réponse pour chacun (P1 à P6), appliquée dans les tables. Les points qui demandent l'accord de l'équipe Mobile ou une correction du SFD sont signalés par 🤝 et listés au §11. Rien n'est figé tant que l'équipe ne l'a pas validé.

### Ce qui change dans la v0.6 (28/12)

Tous les noms de tables, de colonnes, de contraintes et de valeurs passent **en anglais**, comme le reste du code ([`architecture.md`](architecture.md)). Seul autre changement : les libellés des types et des capteurs sont en français et en anglais (§1). Les tableaux de changements ci-dessous gardent les noms de l'époque.

### Ce qui change par rapport à la v0.4 (revue du 22/12)

Le schéma a été transcrit en SQL et les parcours rejoués dans une base jetable. « Testé » : le problème a été reproduit, et la correction vérifiée.

| Problème | Correction | Où |
|---|---|---|
| **Mise à jour perdue** : un `UPDATE` natif (radio, décision) ne changeait pas `version` ; l'enregistrement suivant d'un opérateur écrasait le statut sans `409`. | `version = version + 1` dans tout `UPDATE` natif d'une table versionnée. Testé. | §1, §12.6 |
| **Interblocage** entre une trame STATUT et une annulation par l'opérateur. | Un seul ordre de verrouillage pour tous : véhicule, intervention, incident, pompier. Testé. | §1, §12.6 |
| **Service de décision** capable de valider lui-même une intervention (RG06). | Droits par colonne, sans `UPDATE` sur `intervention` ni `affectation_vehicule`. Testé. | §8.9 |
| **Heure fausse du terminal** : une trame datée du futur bloquait tous les statuts suivants. | Heure comparée à celle de la passerelle (`recueLe`), corrigée au-delà d'une minute d'écart. | §8.5 |
| **Annulation d'un incident** refusée quand une proposition était ouverte. | `ANNULEE` admise sans validation ni numéro radio. Testé. | `intervention` |
| **Création de compte** impossible : `keycloak_sub` obligatoire mais connu trop tard. | Compte Keycloak créé avant l'insertion en base. | §12.11 |
| **Tri des pompiers** sans effet : la distance était un paramètre constant. | Distance calculée entre casernes dans la requête. Testé. | §12.8 |
| **Pompier impossible à rappeler** pour un véhicule de remplacement. | Alertes uniques par affectation et par relance, équipiers uniques par affectation. Testé. | `alerte`, `equipier` |
| **Véhicule annulé en route** bloqué `EN_ROUTE`. | Il passe en `RETOUR` jusqu'à la caserne. | §12.6 |
| **Incident jamais résolu**, ou résolu avec un renfort en attente. | Réévaluation unique après chaque fin, annulation, rejet ou refus. Testé. | §12.6 |
| **Renfort rejeté** recalculé toutes les 30 s. | La relecture ignore les demandes qui ont déjà eu une proposition. Testé. | §8.9 |
| **Aggravation** sans motif prévu, et perdue avec la notification. | Motif `AGGRAVATION`, colonne `incident.gravite_traitee`. Testé. | `incident`, §8.9 |
| **État « Réservé »** sans sortie si la mission est annulée ou jamais lancée. | État déduit du créneau, plus stocké (H9). Mission non lancée annulée à la fin de son créneau. | §7, §12.13 |
| **Panne en intervention** (code 5) non prévue. | Statut d'affectation `INTERROMPU`, alerte du QG. | §12.6 |
| **Partitions de suivi** : la partition de secours bloquait la création des suivantes, et W9 a retenu une table classique. | Tables classiques, purge quotidienne. | §8.2, §8.3, §12.9 |
| **Noms différents** pour un même élément selon les documents. | Glossaire unique dans le SFD (§2) ; « véhicule » partout ; `moyen_type_incident` renommé `moyen_requis`, `compte_rendu.auteur_id` renommé `pompier_id`, `jeton_fcm.maj_le` renommé `modifie_le`, `position_vehicule.recu_le` renommé `recue_le` ; `frame` et `receivedAt` deviennent `trame` et `recueLe`. | §0, tables |
| **Modèle conceptuel** : cardinalités plus strictes que la réalité. | Un incident peut n'avoir aucune intervention, une intervention aucun véhicule (RG16). | §2.1 |

### Ce qui change par rapport à la v0.3 (retours du jalon du 11/12)

| Sujet | Changement | Retour du jalon |
|---|---|---|
| Vocabulaire | Nouveau §0 : *engager* pour le véhicule, *mobiliser* pour les pompiers, *affectation* = lien véhicule ↔ intervention. | Points 1, 2 |
| Statuts | `intervention.statut` `MOBILISATION` → `ENGAGEE` ; `pompier.statut` `ENGAGE` → `MOBILISE` ; `equipier.engage_le` → `mobilise_le`. | Points 1, 4 |
| Équipage | `affectation_vehicule.equipage_constitue_le` : l'état des pompiers est suivi à part du statut du véhicule. Journal : `EQUIPAGE_CONSTITUE`, `EQUIPAGE_INCOMPLET_AU_DEPART`. | Points 1, 4 |
| Ordre des événements | Proposition P7 : à la validation, ordre de mission et alertes partent en parallèle, sans s'attendre. | Point 1, H24 |
| POC | Proposition P8 : mobilisation des pompiers désactivable par configuration, sans changement de schéma. | Point 3 |
| Modèle conceptuel | Nouveau §2.1 et image `modele-conceptuel-donnees.png`. | « Il manque un modèle de données » |
| Simulation | Les véhicules simulés passent par un simulateur relié en série à un micro:bit dédié : ils sont vus comme des véhicules réels ; l'ID radio mis de côté pour la simulation n'est plus utile. | Décision du 11/12 |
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

0. Vocabulaire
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

## 0. Vocabulaire

**Le vocabulaire est défini à un seul endroit : le glossaire du SFD (§2)**, qui donne aussi le nom de chaque élément dans la base et dans le code. Il répond aux retours du jalon (11/12, points 1, 2 et 4).

**Règle :** *engager* ne s'emploie que pour un **véhicule** (et, par extension, pour son intervention), *mobiliser* que pour un **pompier**, *réserver* que pour une **mission planifiée**. *Affectation* désigne uniquement le lien entre un véhicule et une intervention.

### Deux suivis séparés pour une même affectation

```mermaid
flowchart LR
    V["Validation<br/>(opérateur)"]
    subgraph C["Côté véhicule : engagement (radio)"]
        direction LR
        C1["DISPATCHED"] -->|"ordre de mission<br/>acquitté"| C1b["ordre reçu"]
        C1b -->|"STATUT 1"| C2["EN_ROUTE"]
        C2 -->|"STATUT 2"| C3["ON_SITE"]
        C3 -->|"STATUT 3"| C4["RETURNING"]
        C4 -->|"STATUT 4"| C5["COMPLETED"]
    end
    subgraph P["Côté pompiers : mobilisation (App Pompier)"]
        direction LR
        P1["alertes envoyées"] -->|"acceptations"| P2["équipiers"]
        P2 -->|"équipage minimum<br/>atteint (RG09)"| P3["équipage constitué"]
    end
    V --> C1
    V --> P1
```

Le statut de l'affectation ne décrit **que le véhicule**. L'état de l'équipage est porté à part (`crew_complete_at`, et le décompte des `crew_member`). Voir la proposition P7 (§9) pour l'ordre des événements.

---

## 1. Conventions

| Sujet | Proposition |
|---|---|
| Nommage | Tables et colonnes en `snake_case`, au singulier, **en anglais** (`planned_mission`, `occurred_at`) ; la correspondance avec les termes français est dans le glossaire du SFD (§2). Contraintes **nommées** : `pk_`, `fk_<table>_<colonne>`, `uq_`, `ux_` (index unique), `ck_<table>_<règle>`, `ex_` (exclusion), `ix_` (index). |
| Clés primaires | `id bigint GENERATED ALWAYS AS IDENTITY`, sauf tables de liaison, tables de suivi (clé naturelle, §8) et cas signalés. |
| Clés étrangères | `ON DELETE RESTRICT` partout (UC12 2a : on désactive, on ne supprime pas). **Chaque clé étrangère a un index** (PostgreSQL ne les crée pas) : ils ne sont pas répétés dans les tableaux. Un test de la CI vérifie qu'aucune FK n'en manque (requête sur `pg_constraint` / `pg_index`). |
| Dates | `timestamptz` partout, stockées en UTC (C14). |
| Positions | `geography(Point, 4326)` (WGS84, C15). Distances en mètres avec `ST_Distance`. Conversion trame → point par **une seule fonction** du module partagé (attention : `ST_MakePoint(lon, lat)`, l'inverse de l'ordre de la trame). |
| Énumérations | `varchar(30)` + contrainte `CHECK` nommée, mappé par `@Enumerated(EnumType.STRING)` ; les classes Java des énumérations sont dans le **module partagé** (C3), utilisées par le backend et le service de décision (P1). |
| Libellés traduits | `jsonb` : `{"fr": "Fourgon pompe-tonne", "en": "Fire engine"}`. La fonction `is_translated_label` exige les deux langues, 100 caractères au plus chacune. Un journal ou une notification garde un code, jamais un texte. |
| Verrou optimiste | `version integer NOT NULL DEFAULT 0` (`@Version`) sur les lignes modifiées par des **personnes** : `incident`, `intervention`, `vehicle`, `firefighter`, `planned_mission` (W13). |
| Transitions automatiques | Les changements d'état venus de la radio, des tâches planifiées ou du service de décision se font par `UPDATE … WHERE status = <état expected>` en SQL natif (0 ligne = l'état a changé entre-temps), pas par l'entité versionnée. **Tout `UPDATE` natif d'une table qui a une colonne `version` fait aussi `version = version + 1`** : sans cela, l'opérateur qui enregistre ensuite réécrit l'ancien statut sans recevoir de `409` (Hibernate écrit toutes les colonnes par défaut). Une transition qui dépend des lignes « sœurs » (intervention terminée quand tous ses véhicules ont fini, incident résolu quand toutes ses interventions sont terminées) verrouille d'abord le parent (`SELECT … FOR UPDATE`), voir §12.6. |
| Ordre des verrous | Toute transaction, y compris celles de l'opérateur, prend ses verrous dans le même ordre : `vehicle_radio_state` (par `vehicle_id` croissant), `intervention`, `incident`, puis `firefighter`. Une transaction qui émet une trame (validation, annulation) verrouille donc `vehicle_radio_state` **en premier**, car elle y prend son numéro de séquence. |
| Traçabilité | `created_at timestamptz NOT NULL DEFAULT now()` et `updated_at timestamptz` sur les tables métier (non répétées). `updated_at` est tenu par un déclencheur `BEFORE UPDATE` générique, pour couvrir aussi les `UPDATE` natifs et le service de décision. |
| Suppression | Pas de suppression physique des référentiels et des comptes : colonne `active boolean` (UC12 2a, UC13 4a). |
| Extensions | `postgis`, `btree_gist` (contraintes d'exclusion qui mélangent `=` et `&&`). |

---

## 2. Vue d'ensemble

### 2.1 Modèle conceptuel

Retour du jalon : « il manque un modèle de données ». Ce diagramme est la version **présentable** : les entités métier et leurs cardinalités, sans les tables techniques (trames, idempotence, état radio, journaux). Image : `docs/modele-conceptuel-donnees.png`. Les relations du véhicule disent *engage*, celles des pompiers *mobilise* (§0).

```mermaid
erDiagram
    CASERNE ||--o{ VEHICULE : "abrite"
    CASERNE ||--o{ POMPIER : "rattache"
    TYPE_VEHICULE ||--o{ VEHICULE : "type de"
    TYPE_INCIDENT ||--o{ MOYEN_REQUIS : "demande, par gravité"
    TYPE_VEHICULE ||--o{ MOYEN_REQUIS : "est demandé"
    TYPE_INCIDENT ||--o{ INCIDENT : "type de"
    OPERATEUR ||--o{ INCIDENT : "déclare"

    INCIDENT ||--o{ INTERVENTION : "donne lieu à"
    INTERVENTION ||--o{ DEMANDE_RENFORT : "reçoit"
    DEMANDE_RENFORT |o--o{ INTERVENTION : "aboutit à"

    INTERVENTION ||--o{ AFFECTATION : "engage (véhicule)"
    VEHICULE ||--o{ AFFECTATION : "est engagé"
    AFFECTATION ||--o| ORDRE_DE_MISSION : "reçoit par radio"
    VEHICULE ||--o{ POSITION : "émet"
    VEHICULE ||--o{ MESURE_CAPTEUR : "émet"

    AFFECTATION ||--o{ ALERTE : "alerte (pompiers)"
    POMPIER ||--o{ ALERTE : "reçoit"
    INTERVENTION ||--o{ EQUIPIER : "mobilise (pompiers)"
    AFFECTATION |o--o{ EQUIPIER : "équipage"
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
        point position
        string statut
    }
    INTERVENTION {
        string statut
        string motif "initiale, renfort, aggravation, mission"
        datetime valide_le
    }
    AFFECTATION {
        string statut "celui du véhicule : engagé, en route, sur place, retour"
        datetime equipage_constitue_le
    }
    ORDRE_DE_MISSION {
        int numero_radio
        datetime acquitte_le
    }
    ALERTE {
        string statut "envoyée, acceptée, refusée, expirée, annulée"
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
        string statut "indisponible, disponible, alerté, mobilisé"
        bool simule
    }
    MISSION_PLANIFIEE {
        period creneau
        int nb_pompiers_voulus
        string statut
    }
```

Cardinalités à lire avec les cycles de vie : un incident `REPORTED` n'a pas encore d'intervention, et une mission planifiée sans véhicule (RG16) donne une intervention sans affectation, dont les équipiers ne sont rattachés à aucun véhicule.

Correspondance avec les tables : `OPERATEUR` et `POMPIER` → `user_account` (+ `firefighter`) ; `AFFECTATION` → `vehicle_assignment` ; `ORDRE_DE_MISSION` → `sent_frame` de type `0x10` et `vehicle_assignment.mission_order_acknowledged_at` ; `POSITION` → `vehicle_position` ; `RESERVATION` → `vehicle_reservation` ; `REGISTRATION_ADDED` → `mission_registration` ; `POMPIER.simulated` se déduit de `user_account.account_type`. Les autres entités portent le nom de leur table. Le détail est au §2.2 et aux §4 à §8.

### 2.2 Modèle physique

Toutes les tables. Les colonnes sont simplifiées ; le détail est aux §4 à §8.

```mermaid
erDiagram
    STATION ||--o{ VEHICLE : "rattache"
    STATION ||--o{ FIREFIGHTER : "rattache"
    VEHICLE_TYPE ||--o{ VEHICLE : "type"
    INCIDENT_TYPE ||--o{ REQUIRED_RESOURCE : "moyens par gravité"
    VEHICLE_TYPE ||--o{ REQUIRED_RESOURCE : "type demandé"
    INCIDENT_TYPE ||--o{ INCIDENT : "type"
    VEHICLE ||--|| VEHICLE_RADIO_STATE : "état radio"
    VEHICLE ||--o{ CURRENT_SENSOR_VALUE : "dernières mesures"

    USER_ACCOUNT ||--o| FIREFIGHTER : "profil pompier"
    USER_ACCOUNT ||--o{ FCM_TOKEN : "téléphones"
    USER_ACCOUNT ||--o{ INCIDENT : "déclare"
    USER_ACCOUNT ||--o{ IDEMPOTENCY_KEY : "requêtes"
    USER_ACCOUNT ||--o{ PUSH_NOTIFICATION : "destinataire"

    INCIDENT ||--o{ INCIDENT_EVENT : "chronologie"
    INCIDENT ||--o{ INTERVENTION : "donne lieu à"
    INCIDENT ||--o{ REINFORCEMENT_REQUEST : "renforts"
    REINFORCEMENT_REQUEST ||--o{ REINFORCEMENT_REQUEST_ITEM : "moyens"
    REINFORCEMENT_REQUEST |o--o{ INTERVENTION : "y répond"
    INTERVENTION ||--o{ VEHICLE_ASSIGNMENT : "véhicules"
    VEHICLE ||--o{ VEHICLE_ASSIGNMENT : "affecté"
    STATION ||--o{ VEHICLE_ASSIGNMENT : "caserne à l'engagement"
    VEHICLE_ASSIGNMENT ||--o{ ALERT : "pompiers alertés"
    FIREFIGHTER ||--o{ ALERT : "reçoit"
    INTERVENTION ||--o{ CREW_MEMBER : "personnel"
    FIREFIGHTER ||--o{ CREW_MEMBER : "engagé"
    VEHICLE_ASSIGNMENT |o--o{ CREW_MEMBER : "monte dans"
    ALERT |o--o| CREW_MEMBER : "acceptée"
    INTERVENTION ||--o{ FIELD_REPORT : "comptes rendus"
    FIREFIGHTER ||--o{ FIELD_REPORT : "rédige"

    PLANNED_MISSION ||--o{ VEHICLE_RESERVATION : "véhicules réservés"
    VEHICLE ||--o{ VEHICLE_RESERVATION : "réservé"
    PLANNED_MISSION ||--o{ MISSION_REGISTRATION : "volontaires"
    FIREFIGHTER ||--o{ MISSION_REGISTRATION : "s'inscrit"
    PLANNED_MISSION |o--o| INCIDENT : "lancée en (UC20)"
    PLANNED_MISSION ||--o{ MISSION_EVENT : "chronologie"

    VEHICLE ||--o{ VEHICLE_POSITION : "positions"
    VEHICLE ||--o{ SENSOR_MEASUREMENT : "télémétrie"
    SENSOR_CODE ||--o{ SENSOR_MEASUREMENT : "capteur"
    SENSOR_CODE ||--o{ CURRENT_SENSOR_VALUE : "capteur"
    VEHICLE ||--o{ RECEIVED_FRAME : "montée radio"
    VEHICLE ||--o{ SENT_FRAME : "descente radio"
```

---

## 3. Énumérations

Valeurs reprises des cycles de vie du SFD (§7). Les noms en base sont en anglais, en majuscules ; l'App QG affiche le libellé français. Les classes Java correspondantes sont dans le module partagé (C3).

| Énumération | Valeurs | Source |
|---|---|---|
| `incident_status` | `REPORTED`, `AWAITING_VALIDATION`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`, `CANCELLED` | SFD §7.1 |
| `intervention_status` | `PROPOSED`, `DISPATCHED`, `IN_PROGRESS`, `ON_SITE`, `COMPLETED`, `REJECTED`, `CANCELLED` | SFD §7.2 |
| `intervention_mode` | `AUTO` (calculée par le service de décision), `MANUAL` (UC04, UC05 1a) | Revue §2.9 |
| `intervention_reason` | `INITIAL`, `REINFORCEMENT` (UC05, avec une demande), `ESCALATION` (gravité relevée sur un incident en cours de traitement), `PLANNED_MISSION` (UC20) | Revue §2.9, v0.5 |
| `vehicle_status` | `AVAILABLE`, `DISPATCHED`, `EN_ROUTE`, `ON_SITE`, `RETURNING`, `UNAVAILABLE` (code radio 5 seulement) | SFD §7.3 ; la panne décidée par l'administrateur est `in_service = false` (H13). « Réservé » est déduit (§12.13) |
| `vehicle_assignment_status` | `PROPOSED`, `REMOVED` (retiré avant validation, UC03 2a), `DISPATCHED`, `EN_ROUTE`, `ON_SITE`, `RETURNING`, `COMPLETED`, `CANCELLED` (annulé avant le départ), `INTERRUPTED` (panne en intervention, code radio 5). Ordre de progression : `DISPATCHED < EN_ROUTE < ON_SITE < RETURNING < COMPLETED` (une trame ne fait jamais reculer) | Suit le véhicule *sur cette intervention* |
| `firefighter_status` | `UNAVAILABLE`, `AVAILABLE`, `ALERTED`, `MOBILIZED` | SFD §7.4. « Réservé » est déduit (§12.13) |
| `alert_status` | `SENT`, `ACCEPTED`, `DECLINED`, `EXPIRED` (RG08, 2 min), `CANCELLED` | UC07, RG08 |
| `crew_member_origin` | `ALERT`, `PLANNED_MISSION`, `MANUAL` | |
| `reinforcement_request_status` | `PENDING`, `ACCEPTED`, `DECLINED` | UC05 |
| `planned_mission_status` | `DRAFT`, `OPEN`, `FULL`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED` | SFD §7.5 |
| `mission_registration_status` | `REGISTERED`, `CONFIRMED` (RG21, ou lancement en sous-effectif), `WITHDRAWN`, `CANCELLED`, `FULFILLED` (mission terminée : le pompier n'est plus retenu, même avant la fin du créneau) | UC19, RG21, UC20 |
| `account_type` | `HUMAN`, `SIMULATED_OPERATOR`, `SIMULATED_FIREFIGHTER`. **Informatif seulement** (affichage, filtres de l'historique) : n'est jamais utilisé pour autoriser une action. Les comptes techniques (passerelle, simulation) n'ont pas de ligne `user_account` (P3). | UC13 2a, UC15, UC21 |
| `sent_frame_status` | `PENDING`, `SENT`, `ACKNOWLEDGED`, `FAILED` | SFD §10.2 |
| `mobile_platform` | `ANDROID`, `IOS` | C17 |
| `incident_event_type` | `INCIDENT_REPORTED`, `SEVERITY_CHANGED`, `TIMESTAMP_CORRECTED`, `PROPOSAL_COMPUTED`, `PROPOSAL_INCOMPLETE`, `PROPOSAL_CANCELLED`, `INTERVENTION_VALIDATED`, `INTERVENTION_REJECTED`, `VEHICLE_ADDED`, `VEHICLE_REMOVED`, `MISSION_ORDER_ACKNOWLEDGED`, `MISSION_ORDER_FAILED`, `CANCELLATION_ACKNOWLEDGED`, `CANCELLATION_FAILED`, `ALERT_SENT`, `ALERT_ACCEPTED`, `ALERT_DECLINED`, `ALERT_EXPIRED`, `NO_FIREFIGHTER_AVAILABLE`, `ALERTS_RESENT`, `REDUCED_CREW_ACCEPTED`, `CREW_COMPLETE`, `CREW_INCOMPLETE_AT_DEPARTURE`, `DEPARTED`, `ARRIVED`, `WORK_COMPLETED`, `RETURNED_TO_STATION`, `VEHICLE_BROKEN_DOWN`, `INCONSISTENT_FRAME`, `REINFORCEMENT_REQUESTED`, `REINFORCEMENT_ACCEPTED`, `REINFORCEMENT_DECLINED`, `FIELD_REPORT_ADDED`, `INTERVENTION_CANCELLED`, `INCIDENT_RESOLVED`, `INCIDENT_CLOSED`, `INCIDENT_CANCELLED` | Journal (P2). **Pas de `CHECK` en base** : un journal en ajout seul ne doit jamais refuser une ligne ; la liste est tenue par l'énumération Java. |
| `mission_event_type` | `MISSION_CREATED`, `MISSION_UPDATED`, `VEHICLE_RESERVED`, `VEHICLE_RELEASED`, `NOTIFICATION_SENT`, `REGISTRATION_ADDED`, `REGISTRATION_WITHDRAWN`, `MISSION_FULL`, `LAUNCH_PROPOSED`, `MISSION_LAUNCHED`, `MISSION_COMPLETED`, `MISSION_CANCELLED`, `MISSION_NOT_LAUNCHED` | Journal des missions (revue §2.7), pas de `CHECK` |
| `notification_type` | `ALERT`, `MISSION_OPENED`, `MISSION_CONFIRMED`, `MISSION_UPDATED`, `MISSION_CANCELLED`, `REINFORCEMENT_RESPONSE` | H17 |

Les **rôles** restent dans Keycloak, seule source des droits : `operator`, `simulated_operator` (nouveau : déclarer un incident et modifier la gravité des siens, H20), `administrator`, `firefighter` ; comptes techniques `gateway`, `simulation` (C33, à mettre à jour). Ils ne sont pas copiés en base.

Codes numériques de la radio (SFD §10.2), gardés en `smallint` : type de trame (`0x01` à `0x7F`), code statut véhicule (1 = en route … 5 = indisponible), code capteur (table `sensor_code`), code type d'incident (`incident_type.radio_code`). **Valeurs d'ID radio non attribuables** 🤝 : `0` (serveur) et `65535` (canal de la simulation, revue §2.4).

---

## 4. Tables : référentiels (UC12, RG14)

### `station`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `name` | `varchar(100)` | NOT NULL, UNIQUE | |
| `address` | `varchar(255)` | NOT NULL | Géocodée par l'API Adresse (W5) |
| `position` | `geography(Point,4326)` | NOT NULL, index GiST | |
| `active` | `boolean` | NOT NULL DEFAULT true | |

### `vehicle_type`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `code` | `varchar(10)` | NOT NULL, UNIQUE | FPT, EPA, VSAV… (SFD §9.1) |
| `label` | `jsonb` | NOT NULL, CHECK `is_translated_label` | Français et anglais (§1) |
| `min_crew` | `smallint` | NOT NULL, CHECK `>= 1` | RG09 |
| `active` | `boolean` | NOT NULL DEFAULT true | |

### `incident_type`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `code` | `varchar(30)` | NOT NULL, UNIQUE | `HOUSE_FIRE`… |
| `radio_code` | `smallint` | NOT NULL, UNIQUE, CHECK `0..255` | 1 octet dans ORDRE DE MISSION. **Attribué automatiquement** (plus petit code libre) à la création, non modifiable ensuite |
| `label` | `jsonb` | NOT NULL, CHECK `is_translated_label` | Français et anglais (§1) |
| `icon` | `varchar(50)` | NOT NULL | Nom d'icône côté Angular |
| `estimated_duration_min` | `smallint` | NULL, CHECK `> 0` | Durée estimée d'une urgence de ce type (P4). Obligatoire pour tout type non système : `ck_incident_type_duration CHECK (system_managed OR estimated_duration_min IS NOT NULL)` |
| `system_managed` | `boolean` | NOT NULL DEFAULT false | `true` pour « Événement planifié » (UC20) : non modifiable, non supprimable, non proposé dans UC01 (H8) |
| `active` | `boolean` | NOT NULL DEFAULT true | |

### `required_resource` (matrice du SFD §9.2)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `incident_type_id` | `bigint` | PK, FK → `incident_type` | |
| `severity` | `smallint` | PK, CHECK `1..3` | RG07 |
| `vehicle_type_id` | `bigint` | PK, FK → `vehicle_type` | |
| `quantity` | `smallint` | NOT NULL, CHECK `>= 1` | Ex. « 2 FPT » |

### `vehicle`

Seules les données gérées par des personnes (administrateur, opérateurs) sont ici. L'état mis à jour par la radio est dans `vehicle_radio_state` (§8.1), pour que les positions reçues toutes les 10 s n'entrent pas en conflit avec le verrou optimiste (revue §1.1).

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `radio_id` | `integer` | NOT NULL, UNIQUE, CHECK `1..65534` | Octets 1–2 de la trame ; UC12 3a. `0` et `65535` non attribuables 🤝 |
| `license_plate` | `varchar(20)` | NOT NULL, UNIQUE | |
| `vehicle_type_id` | `bigint` | NOT NULL, FK | |
| `station_id` | `bigint` | NOT NULL, FK | |
| `status` | `varchar(30)` | NOT NULL DEFAULT `'AVAILABLE'`, CHECK `vehicle_status` | État opérationnel. **Recopie** de l'affectation active, mise à jour dans la même transaction ; la garantie contre la double affectation est l'index `ux_vehicle_assignment_active` (§12.4) |
| `in_service` | `boolean` | NOT NULL DEFAULT true | Panne / maintenance décidée par l'administrateur (UC12). Une trame radio ne la change jamais (H13) |
| `simulated` | `boolean` | NOT NULL DEFAULT false | Affichage QG seulement (UC12, UC16) |
| `active` | `boolean` | NOT NULL DEFAULT true | Désactivé = retiré du parc |
| `version` | `integer` | NOT NULL DEFAULT 0 | `@Version` |

Un véhicule est **proposable** si `active AND in_service AND status = 'AVAILABLE'` et s'il n'a pas de réservation qui empiète (P4). C'est cette requête, et non un statut, qui retire un véhicule réservé du pool d'urgence (RG18).

### `sensor_code` (P6)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `code` | `smallint` | PK, CHECK `0..255` | Octet « code capteur » de la trame TÉLÉMÉTRIE |
| `label` | `jsonb` | NOT NULL, CHECK `is_translated_label` | « Niveau d'eau »… ; « Inconnu » / « Unknown » pour un code créé automatiquement |
| `unit` | `varchar(20)` | NOT NULL DEFAULT `''` | `%`, `°C`, `V` |
| `factor` | `numeric(10,4)` | NOT NULL DEFAULT 1 | Valeur affichée = valeur brute × facteur (batterie : 0,01) |
| `declared` | `boolean` | NOT NULL DEFAULT true | `false` pour un code reçu mais pas encore déclaré par l'administrateur (H12) |

---

## 5. Tables : personnes et comptes (UC08, UC13, C17)

### `user_account`

Copie locale des comptes Keycloak **de personnes** (humaines ou simulées), pour les clés étrangères et l'historique. Keycloak est la source de l'identité : `username`, `last_name`, `first_name` sont rafraîchis depuis le jeton à chaque connexion (`preferred_username`, `family_name`, `given_name`).

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `keycloak_sub` | `varchar(255)` | NOT NULL, UNIQUE | Claim `sub` du jeton (P3). Pas `uuid` : un realm importé accepte n'importe quelle chaîne |
| `username` | `varchar(100)` | NOT NULL, UNIQUE | |
| `last_name` | `varchar(100)` | NOT NULL | |
| `first_name` | `varchar(100)` | NOT NULL | |
| `account_type` | `varchar(30)` | NOT NULL DEFAULT `'HUMAN'`, CHECK `account_type` | Informatif seulement |
| `active` | `boolean` | NOT NULL DEFAULT true | Vérifié à chaque requête (un jeton reste valable jusqu'à son expiration). Désactivation faite aussi dans Keycloak (`enabled = false`) |

### `firefighter`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `user_account_id` | `bigint` | PK, FK → `user_account` | |
| `station_id` | `bigint` | NOT NULL, FK | UC13 étape 2 |
| `status` | `varchar(30)` | NOT NULL DEFAULT `'UNAVAILABLE'`, CHECK `firefighter_status` | SFD §7.4 |
| `status_changed_at` | `timestamptz` | NOT NULL DEFAULT now() | Ordre des alertes (P5) |
| `active` | `boolean` | NOT NULL DEFAULT true | `false` si le rôle `firefighter` est retiré (UC13 étape 4) : plus alertable |
| `version` | `integer` | NOT NULL DEFAULT 0 | |

Index `(station_id, status) WHERE active` : effectifs par caserne (UC02) et choix des pompiers à alerter (P5).

### `fcm_token` (C17)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `user_account_id` | `bigint` | NOT NULL, FK | |
| `token` | `varchar(512)` | NOT NULL, UNIQUE | Un jeton FCM fait ~160 à 200 caractères ; un téléphone qui change de compte → la ligne est réattribuée |
| `platform` | `varchar(10)` | NOT NULL, CHECK `mobile_platform` | |
| `updated_at` | `timestamptz` | NOT NULL | |

Un jeton refusé par FCM (`UNREGISTERED`) est supprimé. Les pompiers simulés n'ont pas de jeton (H21) : l'absence de jeton n'est pas une erreur.

---

## 6. Tables : incidents et interventions (UC01 à UC07, UC09 à UC11)

### `incident`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `incident_type_id` | `bigint` | NOT NULL, FK | |
| `severity` | `smallint` | NOT NULL, CHECK `1..3` | Modifiable (opérateur ; opérateur simulé sur ses incidents, H20) |
| `processed_severity` | `smallint` | NOT NULL, CHECK `1..3` | Gravité prise en compte par le dernier calcul de moyens. Égale à `severity` tant que l'incident n'est pas en cours de traitement ; ensuite, `severity > processed_severity` signale une aggravation à traiter (§8.9) |
| `status` | `varchar(30)` | NOT NULL DEFAULT `'REPORTED'`, CHECK `incident_status` | |
| `position` | `geography(Point,4326)` | NOT NULL, index GiST | |
| `address` | `varchar(255)` | NULL | Vide si placé à la main (UC01 2a) |
| `description` | `text` | NULL | |
| `occurred_at` | `timestamptz` | NOT NULL | |
| `reported_by` | `bigint` | NOT NULL, FK → `user_account` | |
| `reported_at` | `timestamptz` | NOT NULL DEFAULT now() | |
| `closing_note` | `text` | NULL | UC06 étape 3 |
| `closed_by` / `closed_at` | `bigint` FK / `timestamptz` | NULL | |
| `cancellation_reason` | `text` | NULL | UC06 1a |
| `version` | `integer` | NOT NULL DEFAULT 0 | |

Contraintes :
- `ck_incident_cancelled CHECK (status <> 'CANCELLED' OR cancellation_reason IS NOT NULL)`
- `ck_incident_closed CHECK (status <> 'CLOSED' OR (closed_by IS NOT NULL AND closed_at IS NOT NULL))`

Index : `(status)` partiel sur les statuts non terminaux (carte, relecture du service de décision) ; `(occurred_at)` et `(incident_type_id, occurred_at)` pour l'historique (UC14).

Le service de décision réserve l'incident **avant** d'écrire sa proposition, dans la même transaction : `UPDATE incident SET status = 'AWAITING_VALIDATION', version = version + 1 WHERE id = :id AND status = 'REPORTED' AND severity = :readSeverity` ; 0 ligne (incident annulé ou gravité modifiée pendant le calcul) → il abandonne.

**Changement de gravité (H27) :**
- **avant l'engagement** (`REPORTED`, `AWAITING_VALIDATION`) : le backend recopie `severity` dans `processed_severity`, passe la proposition ouverte à `CANCELLED` (`PROPOSAL_CANCELLED`), remet l'incident à `REPORTED` et notifie `incident_to_process` ;
- **après l'engagement** (`IN_PROGRESS`) : une hausse laisse `processed_severity` inchangée, annule une éventuelle proposition `ESCALATION` ouverte et notifie `incident_to_process`. Le service propose les moyens de la matrice qui ne sont pas déjà engagés (`reason = 'ESCALATION'`), ou rien s'ils suffisent, et met `processed_severity` à jour dans tous les cas. Une baisse ne déclenche rien.

**Annulation (UC06 1a) :** dans la même transaction, la proposition ouverte passe à `CANCELLED` et ses affectations à `REMOVED`.

### `incident_event` (P2)

Journal des faits marquants d'un incident (UC06, UC14). Une ligne est ajoutée **par le backend seul**, dans la même transaction que le changement qu'elle décrit, par une méthode unique (`IncidentJournal.record(...)`). Le service de décision n'y écrit pas : le backend ajoute `PROPOSAL_COMPUTED` quand il reçoit `NOTIFY proposal_ready`.

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `incident_id` | `bigint` | NOT NULL, FK | |
| `intervention_id` | `bigint` | NULL | FK composée `(intervention_id, incident_id)` → `intervention (id, incident_id)` |
| `vehicle_id` | `bigint` | NULL, FK | |
| `firefighter_id` | `bigint` | NULL, FK → `firefighter` | |
| `type` | `varchar(40)` | NOT NULL | Valeurs : `incident_event_type` (§3), sans `CHECK` |
| `author_id` | `bigint` | NULL, FK → `user_account` | NULL = le système |
| `recorded_at` | `timestamptz` | NOT NULL DEFAULT now() | Pour une trame radio : l'horodatage de la trame |
| `details` | `jsonb` | NOT NULL DEFAULT `'{}'` | Toujours une clé `"v"` (version du format) et les **libellés au moment de l'événement** (type d'incident, immatriculation, nom du pompier, caserne), pour que l'historique ne change pas si un référentiel est renommé. Ex. `{"v":1,"previous":1,"next":3}` |

Index `(incident_id, recorded_at)`. Les lignes ne sont jamais modifiées ni supprimées.

### `reinforcement_request` (UC05, RG15)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `incident_id` | `bigint` | NOT NULL, FK | |
| `intervention_id` | `bigint` | NOT NULL | Intervention d'où vient la demande ; FK composée `(intervention_id, incident_id)` |
| `requested_by` | `bigint` | NOT NULL, FK → `user_account` | Pompier, ou opérateur (UC05 1a) |
| `message` | `varchar(500)` | NULL | |
| `status` | `varchar(20)` | NOT NULL DEFAULT `'PENDING'`, CHECK | |
| `handled_by` / `handled_at` | `bigint` FK / `timestamptz` | NULL | |
| `response_message` | `varchar(500)` | NULL | UC05 4a |

*Pas encore en base : cette table, la suivante et `intervention.reinforcement_request_id` arrivent avec les renforts (UC05).*

L'intervention qui répond à la demande porte `intervention.reinforcement_request_id` (dès la proposition).

Rejeter la **proposition** ne refuse pas la **demande** : elle reste `PENDING`, sans nouveau calcul automatique, jusqu'à ce que l'opérateur choisisse lui-même les moyens (intervention `MANUAL` avec `reinforcement_request_id`, la demande passe `ACCEPTED`) ou refuse la demande (`DECLINED`). Tant qu'elle attend, l'incident ne peut pas passer `RESOLVED` (§12.6).

### `reinforcement_request_item`

| Colonne | Type | Contraintes |
|---|---|---|
| `reinforcement_request_id` | `bigint` | PK, FK |
| `vehicle_type_id` | `bigint` | PK, FK |
| `quantity` | `smallint` | NOT NULL, CHECK `>= 1` |

### `intervention`

La **proposition** du service de décision est une intervention `PROPOSED` avec ses `vehicle_assignment` `PROPOSED`. Le service l'écrit puis envoie `NOTIFY proposal_ready` (W17).

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | `UNIQUE (id, incident_id)` pour les FK composées |
| `incident_id` | `bigint` | NOT NULL, FK | |
| `reinforcement_request_id` | `bigint` | NULL, FK | Renseigné dès la proposition complémentaire (UC05) |
| `radio_number` | `integer` | NULL, CHECK `1..65535` | Numéro radio d'intervention dans les trames (H10). **NULL tant que `PROPOSED`**, attribué à la validation par `nextval('intervention_radio_number_seq')` (séquence qui reboucle, §12.7) |
| `status` | `varchar(30)` | NOT NULL, CHECK `intervention_status` | |
| `mode` | `varchar(20)` | NOT NULL, CHECK `intervention_mode` | |
| `reason` | `varchar(20)` | NOT NULL, CHECK `intervention_reason` | |
| `proposed_firefighter_count` | `smallint` | NULL | UC03 étape 1 |
| `missing_resources` | `jsonb` | NULL | UC03 3a : moyens de la matrice qui n'ont pas pu être proposés, ex. `{"v":1,"FPT":1}` |
| `validated_by` / `validated_at` | `bigint` FK / `timestamptz` | NULL | RG06 |
| `completed_at` | `timestamptz` | NULL | |
| `cancelled_at` | `timestamptz` | NULL | |
| `version` | `integer` | NOT NULL DEFAULT 0 | Deux opérateurs sur la même proposition (W13) |

Contraintes :
- `ck_intervention_validated CHECK (status IN ('PROPOSED','REJECTED','CANCELLED') OR (validated_by IS NOT NULL AND validated_at IS NOT NULL))` (RG06). `CANCELLED` est admise sans validation : une proposition ouverte est annulée avec son incident.
- `ck_intervention_radio_number CHECK (status IN ('PROPOSED','REJECTED','CANCELLED') OR radio_number IS NOT NULL)`.
- `ck_intervention_reinforcement CHECK ((reason = 'REINFORCEMENT') = (reinforcement_request_id IS NOT NULL))`.
- **Une seule proposition ouverte** par incident et par demande de renfort (idempotence du service de décision, §12.5).
- `radio_number` unique parmi les interventions actives (`DISPATCHED`, `IN_PROGRESS`, `ON_SITE`). Le backend **ne retrouve pas** l'intervention d'une trame par ce numéro : il la retrouve par le véhicule (son affectation active) et compare le numéro de la trame à `vehicle_assignment.radio_number` ; s'ils diffèrent, la trame est acquittée, ignorée et journalisée (`INCONSISTENT_FRAME`). Un véhicule **sans affectation active** reste piloté par sa radio : code 4 → `AVAILABLE`, code 5 → `UNAVAILABLE` ; les autres codes sont acquittés et journalisés.

### `vehicle_assignment`

Un véhicule sur une intervention (§0 : *affectation*), avec les horaires de son parcours. `status` ne décrit **que le véhicule** ; l'équipage est suivi par `crew_complete_at`, `alert` et `crew_member`.

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | `UNIQUE (id, intervention_id)` pour les FK composées |
| `intervention_id` | `bigint` | NOT NULL, FK | |
| `vehicle_id` | `bigint` | NOT NULL, FK | |
| `station_id` | `bigint` | NOT NULL, FK | Caserne du véhicule **au moment de l'engagement** (historique, UC14) |
| `status` | `varchar(30)` | NOT NULL, CHECK `vehicle_assignment_status` | |
| `radio_number` | `integer` | NULL | Numéro envoyé dans l'ORDRE DE MISSION ; sert à contrôler les trames du retour, même après `COMPLETED` |
| `distance_m` | `integer` | NULL | |
| `travel_time_s` | `integer` | NULL | OSRM (W27) ; NULL si repli à vol d'oiseau |
| `proposal_rank` | `smallint` | NULL | NULL si ajouté par l'opérateur (UC03 2a) |
| `compatibility_override` | `boolean` | NOT NULL DEFAULT false | UC04 3a |
| `mission_order_acknowledged_at` | `timestamptz` | NULL | **Véhicule** : ordre de mission (trame 0x10) acquitté |
| `alert_round` | `smallint` | NOT NULL DEFAULT 0 | **Pompiers** : nombre de fois où l'opérateur a relancé les alertes de ce véhicule (UC07 2c) |
| `crew_complete_at` | `timestamptz` | NULL | **Pompiers** : équipage minimum atteint (RG09). Reste NULL si la mobilisation est désactivée (P8). Indépendant de `status`, qui ne décrit que le véhicule (§0, P7) |
| `departed_at` / `arrived_at` / `work_completed_at` / `returned_at` | `timestamptz` | NULL | Horodatages des trames STATUT |
| `last_status_frame_at` | `timestamptz` | NULL | Heure retenue (§8.5) de la dernière trame STATUT appliquée : une trame plus ancienne est ignorée |

Contraintes :
- `UNIQUE (intervention_id, vehicle_id)`.
- `ck_vehicle_assignment_radio_number CHECK (status IN ('PROPOSED','REMOVED') OR radio_number IS NOT NULL)` : seule la validation par le backend engage un véhicule. Le service de décision n'a pas le droit d'écrire `radio_number` (§8.9).
- **Index unique partiel** `ux_vehicle_assignment_active (vehicle_id) WHERE status IN ('DISPATCHED','EN_ROUTE','ON_SITE','RETURNING')` : un véhicule n'est engagé qu'une fois (UC04 5a, 409 RFC 9457).

### `alert` (UC07, RG08, P5)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `intervention_id` | `bigint` | NOT NULL | |
| `vehicle_assignment_id` | `bigint` | NOT NULL | FK composée `(vehicle_assignment_id, intervention_id)` → `vehicle_assignment (id, intervention_id)` |
| `firefighter_id` | `bigint` | NOT NULL, FK | |
| `status` | `varchar(20)` | NOT NULL DEFAULT `'SENT'`, CHECK `alert_status` | |
| `rank` | `smallint` | NOT NULL | Ordre d'appel dans la liste du véhicule (P5) |
| `alert_round` | `smallint` | NOT NULL DEFAULT 0 | Copie de `vehicle_assignment.alert_round` à l'envoi |
| `sent_at` | `timestamptz` | NOT NULL DEFAULT now() | |
| `expires_at` | `timestamptz` | NOT NULL | `sent_at + 2 min` (RG08) |
| `responded_at` | `timestamptz` | NULL | |

Contraintes et index :
- `ux_alert_pending (firefighter_id) WHERE status = 'SENT'` : une alerte en attente par pompier.
- `uq_alert_assignment_firefighter UNIQUE (vehicle_assignment_id, firefighter_id, alert_round)` : un pompier n'est alerté qu'une fois par véhicule et par relance. Il peut l'être de nouveau pour un véhicule de remplacement, ou si l'opérateur relance. Sans relance, un refus vaut pour toute l'intervention : c'est la requête de §12.8 qui l'applique.
- `ix_alert_expiration (expires_at) WHERE status = 'SENT'` pour la tâche d'expiration.
- Réponse **conditionnée au délai** : voir §12.8.

### `crew_member`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `intervention_id` | `bigint` | NOT NULL, FK | |
| `firefighter_id` | `bigint` | NOT NULL, FK | |
| `vehicle_assignment_id` | `bigint` | NULL | FK composée `(vehicle_assignment_id, intervention_id)`. Toujours renseigné si `origin = 'ALERT'` ; à UC20, les inscrits sont répartis dans les véhicules réservés ; NULL seulement pour une mission sans véhicule (RG16) |
| `station_id` | `bigint` | NOT NULL, FK | Caserne du pompier au moment de sa mobilisation (UC14) |
| `origin` | `varchar(20)` | NOT NULL, CHECK `crew_member_origin` | |
| `alert_id` | `bigint` | NULL, FK, UNIQUE | |
| `was_available` | `boolean` | NOT NULL | Le pompier était `AVAILABLE` ou `ALERTED` avant sa mobilisation. `false` pour un volontaire hors astreinte (RG17) : il redevient `UNAVAILABLE` à sa libération, pas `AVAILABLE` |
| `mobilized_at` | `timestamptz` | NOT NULL DEFAULT now() | |
| `released_at` | `timestamptz` | NULL | Fin de l'affectation de son véhicule (`COMPLETED`, `CANCELLED`, `INTERRUPTED`), ou de l'intervention s'il n'a pas de véhicule |

Contraintes : `uq_crew_member_assignment_firefighter UNIQUE (vehicle_assignment_id, firefighter_id)` (un pompier peut changer de véhicule sur la même intervention) ; `ux_crew_member_active (firefighter_id) WHERE released_at IS NULL` ; `ck_crew_member_alert CHECK (origin <> 'ALERT' OR (alert_id IS NOT NULL AND vehicle_assignment_id IS NOT NULL))`. RG09 compte les équipiers par `vehicle_assignment_id`.

### `field_report` (UC11)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `intervention_id` | `bigint` | NOT NULL, FK | |
| `firefighter_id` | `bigint` | NOT NULL, FK → `firefighter` | |
| `content` | `varchar(2000)` | NOT NULL | H19 |
| `created_at` | `timestamptz` | NOT NULL DEFAULT now() | |

Le refus après clôture (UC11 1a) est contrôlé dans le service.

---

## 7. Tables : missions planifiées (UC17 à UC20, RG16 à RG22)

### `planned_mission`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `title` | `varchar(150)` | NOT NULL | |
| `description` | `text` | NULL | |
| `starts_at` | `timestamptz` | NOT NULL | |
| `ends_at` | `timestamptz` | NOT NULL, `ck_planned_mission_time_slot CHECK (ends_at > starts_at)` | RG16 |
| `time_slot` | `tstzrange` | GENERATED ALWAYS AS `(tstzrange(starts_at, ends_at, '[)'))` STORED | |
| `position` | `geography(Point,4326)` | NOT NULL | |
| `address` | `varchar(255)` | NULL | |
| `required_firefighter_count` | `smallint` | NOT NULL, CHECK `>= 1` | RG16. Le service refuse avec un message clair de descendre sous `registered_count` |
| `registered_count` | `smallint` | NOT NULL DEFAULT 0, `ck_planned_mission_capacity CHECK (registered_count <= required_firefighter_count)` | Dernière place (§12.3) |
| `status` | `varchar(20)` | NOT NULL DEFAULT `'DRAFT'`, CHECK `planned_mission_status` | |
| `created_by` | `bigint` | NOT NULL, FK → `user_account` | |
| `last_notified_at` | `timestamptz` | NULL | UC18 |
| `launch_proposed_at` | `timestamptz` | NULL | UC20 étape 1 : le planificateur ne repropose pas le lancement |
| `incident_id` | `bigint` | NULL, FK, UNIQUE | Renseigné au lancement (UC20) |
| `version` | `integer` | NOT NULL DEFAULT 0 | |

« Début dans le futur » (RG16) : contrôle côté service. L'annulation (`CANCELLED`) passe dans la même transaction les réservations à `active = false` et les inscriptions à `CANCELLED`.

**Aucune mission ne reste ouverte après son créneau.** Une tâche planifiée passe à `CANCELLED` (`MISSION_NOT_LAUNCHED`) toute mission `DRAFT`, `OPEN` ou `FULL` dont la `ends_at` est passée. Quand l'intervention d'une mission `IN_PROGRESS` se termine ou est annulée, la mission passe `COMPLETED`, ses réservations à `active = false` et ses inscriptions à `FULFILLED` : les ressources réintègrent le pool d'urgence même avant la fin du créneau (UC20).

Au lancement en sous-effectif (`OPEN` → `IN_PROGRESS`), les inscriptions `REGISTERED` passent `CONFIRMED`.

### `vehicle_reservation` (RG18, RG19)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `mission_id` | `bigint` | NOT NULL, FK | |
| `vehicle_id` | `bigint` | NOT NULL, FK | |
| `time_slot` | `tstzrange` | NOT NULL | Copie du créneau (§12.2) |
| `active` | `boolean` | NOT NULL DEFAULT true | |

`UNIQUE (mission_id, vehicle_id)` et contrainte d'exclusion RG19 (§12.1).

### `mission_registration` (UC19, RG20, RG21)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `mission_id` | `bigint` | NOT NULL, FK | |
| `firefighter_id` | `bigint` | NOT NULL, FK | |
| `time_slot` | `tstzrange` | NOT NULL | Copie du créneau (§12.2) |
| `status` | `varchar(20)` | NOT NULL DEFAULT `'REGISTERED'`, CHECK `mission_registration_status` | |
| `registered_at` | `timestamptz` | NOT NULL DEFAULT now() | |
| `withdrawn_at` | `timestamptz` | NULL | |

`ux_mission_registration_active (mission_id, firefighter_id) WHERE status IN ('REGISTERED','CONFIRMED')` et contrainte d'exclusion RG20 (§12.2).

### `mission_event` (revue §2.7)

Même principe que `incident_event`, écrit par le backend seul.

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `mission_id` | `bigint` | NOT NULL, FK | |
| `type` | `varchar(40)` | NOT NULL | `mission_event_type` (§3), sans `CHECK` |
| `author_id` | `bigint` | NULL, FK → `user_account` | NULL = le système |
| `firefighter_id` | `bigint` | NULL, FK | Inscription, désinscription |
| `vehicle_id` | `bigint` | NULL, FK | Réservation |
| `recorded_at` | `timestamptz` | NOT NULL DEFAULT now() | |
| `details` | `jsonb` | NOT NULL DEFAULT `'{}'` | Avec `"v"` et les libellés |

Index `(mission_id, recorded_at)`.

---

## 8. Tables : radio, suivi et technique

### 8.1 `vehicle_radio_state` (revue §1.1)

Une ligne par véhicule, créée avec lui. Mise à jour en SQL natif, **sans** `@Version`. Sert aussi de verrou pour traiter **en série** les trames d'un même véhicule (`SELECT … FOR UPDATE` au début du traitement d'une trame).

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `vehicle_id` | `bigint` | PK, FK → `vehicle` | |
| `last_position` | `geography(Point,4326)` | NULL, index GiST | Carte (W9) |
| `last_position_at` | `timestamptz` | NULL | « Position ancienne » (UC02 3a) |
| `last_speed_kmh` | `smallint` | NULL | |
| `last_heading_deg` | `smallint` | NULL, CHECK `0..359` | |
| `last_status_at` | `timestamptz` | NULL | Heure retenue (§8.5) du dernier STATUT appliqué |
| `next_downlink_sequence` | `bigint` | NOT NULL DEFAULT 0 | Compteur des trames émises vers ce véhicule (H11) |

La dernière position n'est remplacée que par une position **plus récente** (`WHERE last_position_at IS NULL OR last_position_at < :recorded_at`) : les trames rejouées par le tampon de la passerelle ne la font pas reculer.

De même, un STATUT **plus ancien** que `last_status_at` est enregistré dans `received_frame` mais n'est pas appliqué : le renvoi tardif d'une trame perdue n'écrase pas un statut plus récent. À la même seconde, le dernier reçu est appliqué.

### 8.2 `vehicle_position` (W9 : table classique)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `vehicle_id` | `bigint` | PK, FK | |
| `recorded_at` | `timestamptz` | PK | Heure retenue de la trame POSITION (§8.5) |
| `received_at` | `timestamptz` | NOT NULL DEFAULT now() | RG13 |
| `position` | `geography(Point,4326)` | NOT NULL | |
| `speed_kmh` | `smallint` | NULL, CHECK `0..255` | |
| `heading_deg` | `smallint` | NULL, CHECK `0..359` | |
| `during_intervention` | `boolean` | NOT NULL | Le véhicule avait une affectation active à la réception : décide de la rétention |

Clé primaire `(vehicle_id, recorded_at)` : insertion par `INSERT … ON CONFLICT DO NOTHING`, donc une trame renvoyée par la passerelle n'est pas dupliquée. Rétention : positions `during_intervention` gardées (trajet d'UC14) ; les autres supprimées au bout de 7 jours par une purge quotidienne (§12.9). Le trajet d'une affectation se lit entre `departed_at` et `returned_at`.

**Pas de partitionnement** (H18) : environ 430 000 lignes par jour pour 50 véhicules, dont la plupart purgées à 7 jours, ne le justifient pas. Il ajouterait une tâche de création de partitions dont l'oubli bloque les insertions, ou, avec une partition de secours, la création des suivantes. À reconsidérer au-delà de quelques dizaines de millions de lignes.

### 8.3 `sensor_measurement` (télémétrie)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `vehicle_id` | `bigint` | PK, FK | |
| `sensor_code` | `smallint` | PK, FK → `sensor_code` | Un code inconnu est d'abord créé dans `sensor_code` (`declared = false`, `ON CONFLICT DO NOTHING`), H12 |
| `recorded_at` | `timestamptz` | PK | Heure retenue de la trame (§8.5) |
| `raw_value` | `smallint` | NOT NULL | Entier signé 2 octets (P6) |

On n'enregistre une mesure que si la valeur **a changé** depuis `current_sensor_value`, ou au plus **une par minute** et par capteur. Rétention 7 jours (§12.9). Ordre de grandeur sans ce filtre : 2,6 millions de lignes par jour pour 50 véhicules (revue §1.7).

### 8.4 `current_sensor_value`

Dernière valeur de chaque capteur, pour UC02 et le WebSocket. Mise à jour par `UPSERT` à chaque trame TÉLÉMÉTRIE.

| Colonne | Type | Contraintes |
|---|---|---|
| `vehicle_id` | `bigint` | PK, FK |
| `sensor_code` | `smallint` | PK, FK |
| `raw_value` | `smallint` | NOT NULL |
| `recorded_at` | `timestamptz` | NOT NULL |

### 8.5 `received_frame` (anti-doublon RG11)

Seules les trames acquittées (STATUT) y passent.

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `vehicle_id` | `bigint` | NOT NULL, FK | |
| `sequence_number` | `bigint` | NOT NULL | `bigint` sans borne tant que C26 n'est pas tranché |
| `fingerprint` | `bytea` | NOT NULL | SHA-256 de la trame en clair |
| `frame_type` | `smallint` | NOT NULL | |
| `gateway_received_at` | `timestamptz` | NOT NULL | `receivedAt` : heure de réception radio, donnée par la passerelle (C18) |
| `received_at` | `timestamptz` | NOT NULL DEFAULT now() | Heure d'arrivée au backend |
| `frame` | `bytea` | NULL | Trame brute, pour le débogage |

`ux_received_frame (vehicle_id, sequence_number, fingerprint)` : un renvoi (mêmes octets) est reconnu ; une **nouvelle** trame qui reprend un numéro après redémarrage du terminal a un autre horodatage, donc une autre empreinte, et est appliquée. Purge des lignes de plus de 24 h.

**Heure retenue d'une trame (H29).** L'heure de la trame vient du terminal, qui peut être déréglé. Une seule trame STATUT datée du futur ferait paraître toutes les suivantes plus anciennes, donc ignorées. Pour les trames POSITION, TÉLÉMÉTRIE et STATUT, le backend compare donc l'horodatage à `receivedAt` :

- écart d'une minute au plus : l'horodatage de la trame est retenu ;
- au-delà, dans un sens ou dans l'autre : `receivedAt` est retenu, et l'écart est noté au journal pour un STATUT (`TIMESTAMP_CORRECTED`). L'information n'est pas perdue et la trame est acquittée normalement.

`receivedAt` est l'heure de réception **radio**, pas celle de l'envoi au backend : une trame gardée dans le tampon de la passerelle conserve ainsi la bonne heure. L'horloge du PC passerelle doit être synchronisée (NTP).

**Renvoi légitime ou rejeu malveillant (retour du jalon, point 5).** La distinction se fait à deux niveaux :

Le choix C26 (décidé le 11/12) met dans le nonce l'ID radio, le sens, le **n° de séquence** et un **horodatage**. Tout se joue sur cet horodatage : si c'est l'heure de l'événement (la même à chaque renvoi), un renvoi est octet pour octet identique à un rejeu, et le micro:bit serveur ne peut pas les distinguer. C'est exactement la remarque du jury. Proposition : l'horodatage du nonce est l'**heure d'émission**, reprise à chaque essai.

| | Renvoi légitime (pas d'ACK au bout de 2 s) | Rejeu malveillant (trame captée puis réémise) |
|---|---|---|
| N° de séquence (dans le nonce et dans la trame en clair) | **Le même** qu'au premier envoi | Le même que la trame captée |
| Horodatage d'émission (dans le nonce) | **Nouveau** : la trame est rechiffrée, donc chiffré et étiquette changent | **Ancien** : l'attaquant ne peut pas le changer sans casser l'étiquette d'authentification |
| Micro:bit serveur (anti-rejeu) | Accepte : couple (séquence, horodatage) jamais vu, horodatage récent | **Rejette** : couple déjà vu, ou horodatage hors de la fenêtre (ex. plus de 30 s). La trame n'atteint jamais la passerelle |
| Backend (`received_frame`, anti-doublon) | Reconnaît le doublon (même séquence, même trame en clair) : réacquitte sans réappliquer | — |

Autrement dit, l'**anti-rejeu** est fait par les micro:bit avec l'horodatage d'émission, et l'**anti-doublon** par le backend avec le n° de séquence. Le backend ne voit ni clés ni nonces (C23) : la trame en clair qu'il reçoit ne contient pas l'horodatage d'émission, donc un renvoi lui arrive identique au premier envoi. 🤝 Points pour Théo (C26), hors de cette base : le micro:bit n'a pas d'horloge, l'heure doit venir de l'App Terrain (GPS) à la montée et de la passerelle à la descente ; et la liste des couples déjà vus doit tenir dans la mémoire du micro:bit serveur (fenêtre courte par véhicule).

### 8.6 `sent_frame` (descente : ORDRE DE MISSION, ANNULATION)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `vehicle_id` | `bigint` | NOT NULL, FK | |
| `frame_type` | `smallint` | NOT NULL | `0x10`, `0x11` (les ACK sortants ne sont pas conservés) |
| `sequence_number` | `bigint` | NOT NULL | Tiré de `vehicle_radio_state.next_downlink_sequence` |
| `intervention_id` | `bigint` | NULL, FK | |
| `frame` | `bytea` | NOT NULL | Trame en clair envoyée à la passerelle (C19) |
| `status` | `varchar(20)` | NOT NULL, CHECK `sent_frame_status` | |
| `emission_count` | `smallint` | NOT NULL DEFAULT 0 | Renseigné par le compte rendu de la passerelle |
| `sent_at` | `timestamptz` | NULL | |
| `deadline_at` | `timestamptz` | NULL | Au-delà, sans ACK → `FAILED` (alerte QG) |
| `acknowledged_at` | `timestamptz` | NULL | |

`ux_sent_frame_pending (vehicle_id, sequence_number) WHERE status IN ('PENDING','SENT')` : retrouver l'envoi à partir d'un ACK montant. 🤝 Proposition (H11) : les renvois au bout de 2 s sont faits par la passerelle, au plus près de la radio ; le backend suit le résultat final avec une échéance d'environ 15 s.

Depuis la décision du 11/12, les véhicules simulés sont joués par le **simulateur de camions** : un programme sur PC relié en série à un micro:bit dédié, qui émet par radio vers le micro:bit serveur (équipe IoT). Chaque véhicule simulé a son propre `radio_id` et sa propre clé, et ses trames passent par la même chaîne que celles d'un vrai véhicule : elles sont enregistrées ici comme les autres.

### 8.7 `idempotency_key` (C16 : 24 h)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `user_account_id` | `bigint` | PK, FK | |
| `key` | `uuid` | PK | En-tête `Idempotency-Key` |
| `request_fingerprint` | `bytea` | NOT NULL | SHA-256 de méthode + route + corps. Même clé, autre empreinte → 422 |
| `method_route` | `varchar(200)` | NOT NULL | |
| `http_status` | `smallint` | NULL | NULL = requête en cours |
| `response_body` | `jsonb` | NULL | |
| `created_at` | `timestamptz` | NOT NULL DEFAULT now(), index | Purge horaire au-delà de 24 h |

La clé est écrite **dans la transaction métier** (§12.10).

### 8.8 `push_notification` (H17)

Trace des envois FCM, pour comprendre après coup pourquoi un pompier n'a rien reçu.

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `user_account_id` | `bigint` | NOT NULL, FK | |
| `type` | `varchar(30)` | NOT NULL, CHECK `notification_type` | |
| `subject_id` | `bigint` | NOT NULL | Id de l'alerte, de la mission ou de la demande de renfort |
| `sent_at` | `timestamptz` | NOT NULL DEFAULT now() | |
| `token_count` | `smallint` | NOT NULL | 0 = pompier sans téléphone (pompier simulé, H21) |
| `result` | `varchar(100)` | NULL | Code d'erreur FCM éventuel |

Purge au-delà de 30 jours.

### 8.9 Contrat avec le service de décision (W11, W17)

**Migrations.** Les scripts Flyway sont dans `java/backend/src/main/resources/db/migration` (dépôt unique `sdmis`, projet Maven parent : voir `java/README.md`). Le module `decision` les lit directement depuis ce dossier pour ses tests, sans publication. Les tests Testcontainers du service de décision appliquent ces scripts. Le service tourne avec `spring.flyway.enabled=false` ; `ddl-auto=validate` en CI seulement. Règle de déploiement en deux temps : on **ajoute** (colonne, valeur d'énumération), on déploie les deux services, puis on s'en sert ; on ne retire qu'après le déploiement des deux.

**Rôle SQL `sdmis_decision`** (nom repris de `infra/AGENTS.md` et `docs/installation.md` du dépôt ; créé par `infra/postgres/init-roles.sh`, doté de ses droits par une migration) :

| Droit | Tables et colonnes |
|---|---|
| `SELECT` | référentiels, `vehicle`, `vehicle_radio_state`, `firefighter`, `incident`, `intervention`, `vehicle_assignment`, `reinforcement_request`, `reinforcement_request_item`, `vehicle_reservation`, `mission_registration` |
| `INSERT` (colonnes) | `intervention (incident_id, reinforcement_request_id, status, mode, reason, proposed_firefighter_count, missing_resources)` ; `vehicle_assignment (intervention_id, vehicle_id, station_id, status, distance_m, travel_time_s, proposal_rank)` |
| `UPDATE` (colonnes) | `incident (status, processed_severity, version)` |

Il n'a **aucun `UPDATE`** sur `intervention` ni sur `vehicle_assignment`, et ne peut écrire ni `validated_by` ni `radio_number` : les contraintes `ck_intervention_validated` et `ck_vehicle_assignment_radio_number` refusent alors toute intervention ou tout véhicule engagé venant de lui. RG06 est donc garantie par la base, pas seulement par le code. Reste une limite : un droit par colonne ne limite pas la **valeur** de `incident.status` ; un test vérifie que le service n'écrit que `AWAITING_VALIDATION`.

Le backend a son propre rôle, `sdmis_app`, propriétaire du schéma. Keycloak a sa base et son utilisateur (W24).

**Comment fonctionne la « sonnerie » de la base (retour du jalon, point 8).** `LISTEN` / `NOTIFY` est une fonction **de PostgreSQL lui-même** (présente depuis la version 9.0), **pas de PostGIS**, qui n'ajoute que les types et fonctions géographiques. Le fonctionnement :
1. Le service de décision ouvre une connexion et exécute `LISTEN incident_to_process` : il s'abonne au canal.
2. Le backend, dans la transaction qui insère l'incident, exécute `SELECT pg_notify('incident_to_process', '{"v":1,"incidentId":123}')`.
3. Au **commit** de cette transaction (jamais avant, et jamais si elle est annulée), PostgreSQL remet le message à toutes les connexions abonnées. Le message ne contient qu'un identifiant : le service relit ensuite l'incident en base.
4. Rien n'est stocké : un abonné déconnecté au moment du commit perd le message. D'où la **relecture toutes les 30 s** décrite plus bas, qui rattrape les oublis.

Pas de file de messages à héberger, et pas d'appel HTTP entre services (CDC §4.4). Charge utile limitée à 8 000 octets, largement suffisant pour un identifiant.

**Canaux `LISTEN/NOTIFY`.** Envoyés par `SELECT pg_notify(…)` dans la transaction qui écrit (livrés au commit). `LISTEN` utilise une connexion dédiée, hors du pool HikariCP. Charges utiles décrites dans le module partagé, avec une version :

| Canal | Émis par | Charge utile |
|---|---|---|
| `incident_to_process` | Backend : incident déclaré (UC01), demande de renfort (UC05), gravité modifiée (UC15, H27) | `{"v":1,"incidentId":123,"reinforcementRequestId":null}` |
| `proposal_ready` | Service de décision, après écriture de l'intervention `PROPOSED` | `{"v":1,"interventionId":456}` |

**Relecture toutes les 30 s**, des deux côtés, car une notification émise pendant une coupure est perdue :

- **service de décision** : ce qui reste à calculer (requête ci-dessous) ;
- **backend** : les interventions `PROPOSED` qui n'ont pas encore d'événement `PROPOSAL_COMPUTED`, pour les journaliser et les pousser au QG.

```sql
-- Incidents sans proposition, et incidents aggravés après leur engagement
SELECT i.id AS incident_id, NULL::bigint AS reinforcement_request_id FROM incident i
 WHERE (i.status = 'REPORTED'
        OR (i.status = 'IN_PROGRESS' AND i.severity > i.processed_severity))
   AND NOT EXISTS (SELECT 1 FROM intervention x
                    WHERE x.incident_id = i.id AND x.reinforcement_request_id IS NULL AND x.status = 'PROPOSED')
UNION ALL
-- Demandes de renfort qui n'ont JAMAIS eu de proposition : une proposition rejetée n'est pas recalculée
SELECT d.incident_id, d.id FROM reinforcement_request d
 WHERE d.status = 'PENDING'
   AND NOT EXISTS (SELECT 1 FROM intervention x WHERE x.reinforcement_request_id = d.id);
```

Un calcul en double est sans effet grâce aux index de §12.5 (`ON CONFLICT DO NOTHING`).

### 8.10 Données simulées et environnements (revue §2.6)

La simulation ne tourne que sur une base de **démonstration** (profil Spring `demo`), jamais sur une base qui contient des données réelles. Les données de démonstration (comptes simulés, véhicules simulés) sont dans un dossier de migrations à part (`db/demo`), ajouté à `spring.flyway.locations` par le profil `demo`, avec des `INSERT … ON CONFLICT DO NOTHING`. Le script de remise à zéro refuse de s'exécuter hors de ce profil.

### 8.11 Sauvegardes (W15)

`pg_dump` quotidien des bases applicative **et** `keycloak` au même moment (sinon les `sub` peuvent se désaligner à la restauration). Les données de `vehicle_position` et `sensor_measurement` sont exclues du dump quotidien (`--exclude-table-data`) et sauvegardées à part, une fois par semaine.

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
| **Proposition** | Mêmes tables avec statut + journaux `incident_event` et `mission_event`, écrits **par le backend seul** dans la transaction du changement. Libellés recopiés dans `details`, caserne recopiée dans `vehicle_assignment` et `crew_member`. |
| **Pourquoi** | UC14 demande une chronologie complète (qui a fait quoi, opérateur humain ou simulé) qui ne change pas si un référentiel est renommé. |
| **Écarté** | Tables d'historique (copie de chaque ligne) ; *event sourcing* ; horodatages seuls. |

### P3. Lien entre compte Keycloak et utilisateur (W20)

| | |
|---|---|
| **Proposition** | `user_account.keycloak_sub varchar(255)` UNIQUE. **Comptes humains** : créés par UC13 (§12.11, avec compensation). **Comptes simulés** : déclarés dans l'export du realm avec un identifiant fixe, recopiés par les migrations `db/demo`. **Comptes techniques** (passerelle, simulation) : pas de ligne `user_account`, reconnus par leur `azp` et leur rôle. Une requête d'un jeton à rôle `operator`, `simulated_operator`, `administrator` ou `firefighter` dont le `sub` est inconnu → `403` (« compte non provisionné »). Identité rafraîchie depuis le jeton à chaque connexion ; `active` vérifié à chaque requête. |
| **Écarté** | Création à la première connexion (pas de caserne connue) ; synchronisation périodique. |

### P4. Marge avant le créneau d'une mission (W28)

| | |
|---|---|
| **Proposition** | Créneau stocké `[starts_at, ends_at)` sans marge. À la proposition, une ressource réservée n'est pas proposée si `now() + durée estimée de l'urgence + trajet retour > starts_at` de sa réservation. Durée estimée : `incident_type.estimated_duration_min` ; trajet retour : la durée OSRM déjà calculée pour l'aller (`vehicle_assignment.travel_time_s`), comptée une seconde fois. |
| **Pourquoi** | Note du SFD §7.3 ; contraintes d'exclusion RG19 et RG20 simples ; missions consécutives possibles. |
| **Requête** | `NOT EXISTS (SELECT 1 FROM vehicle_reservation r WHERE r.vehicle_id = v.id AND r.active AND r.time_slot && tstzrange(now(), now() + :duration))`, et la même chose avec `mission_registration` pour les pompiers. Le `&&` exclut aussi les ressources **pendant** le créneau (RG18). |

### P5. Ordre des pompiers alertés (W29)

| | |
|---|---|
| **Proposition** | Alertes **par véhicule**, **par vagues** : on alerte en même temps autant de pompiers qu'il manque pour l'équipage minimum (RG09), puis le suivant à chaque refus ou expiration. Ordre : 1) disponibles de la caserne du véhicule, du plus anciennement disponible au plus récent (`status_changed_at` ; un refus remet le compteur à zéro, celui qui refuse repasse donc en fin de file) ; 2) autres casernes, de la plus proche à la plus lointaine ; 3) liste épuisée → l'opérateur est prévenu (UC07 2c, `NO_FIREFIGHTER_AVAILABLE`) et choisit : **relancer** (`alert_round + 1`, `ALERTS_RESENT` : ceux qui avaient refusé ou pas répondu peuvent l'être de nouveau), **changer de véhicule** (l'affectation passe `CANCELLED`, ses alertes en attente aussi, ses équipiers sont libérés), ou **accepter un équipage réduit** (`REDUCED_CREW_ACCEPTED`). Sans relance, un refus vaut pour toute l'intervention. Sélection en `FOR UPDATE SKIP LOCKED` (§12.8). |
| **Écarté** | Le plus proche d'abord (position inconnue) ; tous en même temps ; un par un. |

### P6. Codes capteurs (C29)

| | |
|---|---|
| **Proposition** | Table `sensor_code` paramétrable, chargée avec les 4 codes du SFD. Valeur brute en entier signé sur 2 octets (`smallint`). FK gardée : un code inconnu est créé automatiquement avec `declared = false`, que l'administrateur complète ensuite. |
| **À confirmer** 🤝 | Signe de la valeur dans la trame ; nombre de mesures par trame après l'ajout de l'étiquette d'authentification (C25), sans effet sur le schéma. |

### P7. Ordre des événements entre véhicule et pompiers (retour du jalon, points 1 et 4 ; H24)

| | |
|---|---|
| **Proposition** | À la validation, **deux suivis indépendants** démarrent en même temps : 1) **engagement du véhicule** : l'affectation passe `DISPATCHED` et l'ordre de mission part aussitôt par radio ; 2) **mobilisation des pompiers** : les alertes partent (P5). Aucun des deux n'attend l'autre. Le départ (STATUT 1) vient du véhicule : le backend l'enregistre toujours (la radio dit ce qui se passe dans la réalité). S'il arrive alors que l'équipage n'est pas constitué, le backend écrit `CREW_INCOMPLETE_AT_DEPARTURE` dans le journal et le QG l'affiche en avertissement, sans demander de confirmation : quand la trame arrive, le véhicule est déjà parti. |
| **Pourquoi** | C'est ce que demande le retour : ne pas mélanger les deux. Le terminal du véhicule reçoit son ordre au plus tôt, comme dans une caserne où l'ordre de départ et le bip partent ensemble. Les pompiers rejoignent le véhicule, et RG09 reste visible sans bloquer un message radio qui décrit un fait accompli. Cela tranche aussi l'incohérence H24 du SFD (UC04 étape 5 contre §12.1). |
| **Écarté** | Envoyer l'ordre de mission seulement une fois l'équipage constitué (SFD §12.1) : le véhicule dépend de l'App Pompier, ce qui contredit aussi la priorité POC (P8), et l'ordre peut attendre plusieurs minutes de refus. |
| **Effet sur le schéma** | `vehicle_assignment.crew_complete_at` (nouveau) ; `intervention.status` `MOBILISATION` renommé `DISPATCHED` ; `firefighter.status` `DISPATCHED` renommé `MOBILIZED` ; `crew_member.engage_le` renommé `mobilized_at` ; nouveaux types de journal `CREW_COMPLETE` et `CREW_INCOMPLETE_AT_DEPARTURE`. Repris dans le SFD v0.9 (§2, §7.2, §7.4 et §12.1). |

### P8. POC sans App Pompier (retour du jalon, point 3)

| | |
|---|---|
| **Proposition** | La mobilisation des pompiers est **désactivable par configuration** (`sdmis.firefighter-mobilization.enabled=false` dans `application.yml`, pas en base). Désactivée : aucune alerte n'est envoyée, aucun `crew_member` n'est créé, RG09 n'est pas contrôlé, `crew_complete_at` reste NULL et le QG affiche « équipage non suivi ». Le parcours d'un incident devient : déclaration → proposition → validation → **ordre de mission** → départ, arrivée, fin par radio → clôture. |
| **Pourquoi** | Grâce à P7, le suivi du véhicule ne dépend pas des pompiers : il suffit de ne pas lancer le second suivi. Aucune table n'est à changer, `alert` et `crew_member` sont déjà facultatives. On active la mobilisation quand l'App Pompier et Firebase sont prêts, sans migration. |
| **Effet sur le schéma** | Aucun. Ordre de développement conseillé des tables : référentiels, `incident`, `intervention`, `vehicle_assignment`, radio et suivi (§8) d'abord ; `firefighter`, `alert`, `crew_member`, `fcm_token`, `push_notification`, puis les missions planifiées, ensuite. |

---

## 10. Correspondance avec les cas d'usage

### 10.1 Cas d'usage → tables

**É** = écrite, **L** = lue. `incident_event`, `mission_event` et `idempotency_key` sont écrites par presque tous les cas d'usage métier ; elles sont indiquées quand elles jouent un rôle particulier.

| UC | Acteur (réel ou simulé) | Tables écrites (É) | Tables lues (L) |
|---|---|---|---|
| UC01 Déclarer un incident | Opérateur QG, **opérateur simulé** (rôle `simulated_operator`) | `incident`, `incident_event` ; `NOTIFY incident_to_process` | `incident_type`, `user_account`, `incident` (doublon proche, 2b) |
| UC02 Superviser | Opérateur QG | — | `incident`, `intervention`, `vehicle_assignment`, `vehicle`, `vehicle_radio_state`, `current_sensor_value`, `station`, `firefighter`, `planned_mission`, `reinforcement_request` |
| UC03 Valider la proposition | Opérateur QG ; service de décision | `intervention` (`PROPOSED` → `DISPATCHED`, `radio_number`), `vehicle_assignment`, `vehicle.status`, `incident.status`, `alert`, `sent_frame`, `push_notification` | `required_resource`, `vehicle_type`, `vehicle_reservation`, `mission_registration`, `vehicle_radio_state` |
| UC04 Intervention manuelle | Opérateur QG | comme UC03, `mode = 'MANUAL'` | `vehicle`, `vehicle_reservation` (3b) |
| UC05 Renfort | Pompier, **pompier simulé** ; Opérateur QG | `reinforcement_request`, `reinforcement_request_item` ; `NOTIFY incident_to_process` ; `intervention` (`reason = 'REINFORCEMENT'`, `reinforcement_request_id`) ; `push_notification` (réponse) | `intervention`, `crew_member` |
| UC06 Clôturer | Opérateur QG | `incident` (`CLOSED` / `CANCELLED`) ; à l'annulation, `intervention` et `vehicle_assignment` de la proposition ouverte | `intervention`, `vehicle_assignment`, `field_report`, `incident_event` |
| UC07 Accepter une alerte | Pompier, **pompier simulé** | `alert`, `crew_member`, `firefighter.status` | `fcm_token`, `intervention`, `incident`, `vehicle`, `station` |
| UC08 Disponibilité | Pompier, **pompier simulé** | `firefighter.status` | `mission_registration`, `alert`, `crew_member` |
| UC09 Départ / arrivée | Équipe véhicule, **véhicule simulé** | `received_frame`, `vehicle_assignment`, `vehicle.status`, `intervention.status`, `vehicle_radio_state`, `vehicle_position`, `sensor_measurement`, `current_sensor_value` | `vehicle` (par `radio_id`), affectation active du véhicule |
| UC10 Fin d'intervention | Équipe véhicule, **véhicule simulé** | `received_frame`, `vehicle_assignment`, `vehicle.status`, `intervention.status` (verrou du parent), `incident.status` (`RESOLVED`), `crew_member.released_at`, `firefighter.status` | `vehicle_assignment` |
| UC11 Compte rendu | Pompier, **pompier simulé** | `field_report` | `crew_member`, `incident.status` |
| UC12 Référentiels | Administrateur | `station`, `vehicle_type`, `incident_type`, `required_resource`, `vehicle` (+ `vehicle_radio_state`), `sensor_code` | — |
| UC13 Comptes | Administrateur | `user_account`, `firefighter` (+ Keycloak, avec compensation) | `station` |
| UC14 Historique | Opérateur, Administrateur | — | `incident`, `incident_event`, `intervention`, `vehicle_assignment` (caserne recopiée), `crew_member`, `field_report`, `vehicle_position` |
| UC15 Générer des incidents | Simulation | via UC01 ; évolution : `incident.severity`, `processed_severity` + `incident_event` (`SEVERITY_CHANGED`) par l'opérateur simulé sur ses incidents (H20) | — |
| UC16 Simuler les véhicules | **Simulateur de camions** : programme sur PC relié en série à un micro:bit dédié (équipe IoT, décision du 11/12) ; ne fait plus partie du module de simulation | via la radio, comme un vrai véhicule (UC09, UC10) | `vehicle.simulated` (affichage) |
| UC17 Créer une mission | Opérateur QG | `planned_mission`, `vehicle_reservation`, `mission_event` | `vehicle`, `vehicle_reservation` |
| UC18 Notifier les volontaires | Opérateur QG | `planned_mission`, `push_notification`, `mission_event` | `fcm_token` |
| UC19 S'inscrire | Pompier, **pompier simulé** | `mission_registration`, `planned_mission`, `mission_event` | `planned_mission` |
| UC20 Lancer la mission | Opérateur QG (proposé par le système) | `planned_mission` (`launch_proposed_at`, `IN_PROGRESS`, `incident_id`), `incident`, `intervention` (`reason = 'PLANNED_MISSION'`), `vehicle_assignment`, `crew_member`, `sent_frame` | `vehicle_reservation`, `mission_registration` |
| UC21 Simuler les pompiers | Simulation | via l'API de l'App Pompier (UC05, UC07, UC08, UC11, UC19) | mêmes lectures qu'un vrai pompier (H21) |

### 10.2 Tables → cas d'usage

| Table | Domaine | Créée / modifiée par | Lue par |
|---|---|---|---|
| `station`, `vehicle_type`, `incident_type`, `required_resource`, `sensor_code` | Référentiels | UC12 (`sensor_code` aussi par la télémétrie) | UC01 à UC04, UC07, UC09, UC17, service de décision |
| `vehicle` | Référentiels + état | UC12 ; statut : UC03, UC04, UC09, UC10, UC20 | UC02, UC03, UC04, UC17 |
| `vehicle_radio_state`, `current_sensor_value` | Suivi radio | trames POSITION, TÉLÉMÉTRIE et STATUT | UC02, service de décision |
| `user_account`, `firefighter` | Comptes | UC13, connexion ; `firefighter.status` : UC07, UC08, UC10, UC20 | partout |
| `fcm_token`, `push_notification` | Comptes, notifications | App Pompier (C17) ; envois FCM | UC05, UC07, UC18, UC19 |
| `incident` | Incidents | UC01, UC06, UC15, UC20, service de décision (statut) | UC02, UC14 |
| `incident_event`, `mission_event` | Historique | backend seul | UC06, UC14 |
| `intervention`, `vehicle_assignment` | Interventions | UC03, UC04, UC05, UC09, UC10, UC20, service de décision | UC02, UC06, UC14 |
| `alert`, `crew_member` | Personnel engagé | UC03, UC04, UC07, UC10, UC20 | UC02, UC05, UC08, UC11 |
| `reinforcement_request`, `reinforcement_request_item` | Renforts | UC05 | UC02, service de décision |
| `field_report` | Terrain | UC11 | UC06, UC14 |
| `planned_mission`, `vehicle_reservation`, `mission_registration` | Missions | UC17 à UC20 | UC02, UC04, UC08, service de décision |
| `vehicle_position`, `sensor_measurement` | Suivi radio | UC09, UC10, UC16 | UC14 |
| `received_frame`, `sent_frame` | Technique radio | réception et émission des trames | — |
| `idempotency_key` | Technique API | requêtes de l'App Pompier | — |

### 10.3 Ce que la simulation laisse en base

La simulation n'écrit jamais directement en base (CDC §3.1) et ne tourne que sur une base de démonstration (§8.10). Depuis le 11/12, le **module de simulation** (Java) joue les incidents, les opérateurs simulés et les pompiers simulés, tous par l'API ; les **véhicules simulés** sont sur un micro:bit dédié, côté radio. Ni l'un ni l'autre ne fait plus que les systèmes réels : ils les imitent, avec les mêmes droits et les mêmes canaux.

| Simulation | Trace en base | Comment la reconnaître |
|---|---|---|
| Opérateurs simulés (UC15 → UC01) | `incident`, `incident_event` | `reported_by` / `author_id` → `user_account.account_type = 'SIMULATED_OPERATOR'` |
| Incidents transmis à l'opérateur humain (UC15, 2e mode) | `incident` saisi par un compte `HUMAN` | **Indiscernable** d'un vrai appel : c'est pourquoi la simulation ne tourne que sur une base de démonstration |
| Véhicules simulés (UC16, simulateur de camions) | `vehicle_position`, `sensor_measurement`, `received_frame`, `vehicle_assignment`… | `vehicle.simulated = true` ; leurs trames sont identiques à celles d'un vrai véhicule |
| Pompiers simulés (UC21) | `alert`, `crew_member`, `mission_registration`, `field_report`, `reinforcement_request` | `user_account.account_type = 'SIMULATED_FIREFIGHTER'` |

---

## 11. Hypothèses de modélisation et points à valider

| # | Hypothèse | Statut |
|---|---|---|
| H8 | « Événement planifié » est un `incident_type` avec `system_managed = true`, créé par migration, non modifiable (code radio compris). | À valider |
| H9 | « Réservé » **n'est pas stocké** : il se déduit du créneau de la mission (§12.13). La version 0.4 le stockait pour l'affichage et le blocage d'UC08, avec une tâche planifiée ; le service de décision ne s'y fiait déjà pas. | Revu (v0.5) |
| H10 | `radio_number` distinct de `id`, attribué à la validation par une séquence qui reboucle ; l'intervention d'une trame est retrouvée par le véhicule. | Corrigé (v0.3) |
| H11 | 🤝 Les renvois au bout de 2 s sont faits par la passerelle ; le backend suit le résultat final (`deadline_at` ≈ 15 s). Numéros de séquence en `bigint` en attendant C26. | À valider avec l'équipe Mobile |
| H12 | Un code capteur inconnu est créé automatiquement (`declared = false`) ; la FK est gardée. | Corrigé (v0.3) |
| H13 | `in_service` (administrateur) séparé du statut opérationnel ; `UNAVAILABLE` = code radio 5 seulement. | Corrigé (v0.3) |
| H15 | Un renfort accepté est une **nouvelle intervention** (`reason = 'REINFORCEMENT'`) sur le même incident. | À valider |
| H16 | Comptes simulés dans `user_account` (`account_type`), véhicules simulés `simulated = true`, simulation sur base de démonstration seulement. | À valider |
| H17 | Table `push_notification` ajoutée. | Ajouté (v0.3), facultatif |
| H18 | `vehicle_position` et `sensor_measurement` sont des tables classiques, comme décidé en W9 ; positions en intervention gardées, le reste purgé chaque jour au-delà de 7 jours. | Revu (v0.5) |
| H19 | Longueurs de texte arbitraires (2 000, 500). | À valider |
| H20 | Un **opérateur simulé** (rôle Keycloak `simulated_operator`) peut déclarer un incident et modifier la gravité des incidents qu'il a déclarés, sauf s'ils sont clos ou annulés. Effet d'un changement de gravité : H27. | SFD corrigé (v0.9, UC13 2a) |
| H21 | Les **pompiers simulés n'ont pas de jeton FCM**. La simulation interroge l'API de l'App Pompier (`GET /api/v1/me/alerts?status=SENT`, `GET /api/v1/missions?status=OPEN`) toutes les 5 s environ. Le client « mot de passe direct » de la simulation est désactivé dans le realm de production. | À valider |
| H22 | La durée estimée dépend du type seulement, pas de la gravité. | À valider, peut attendre |
| H23 | 🤝 ID radio non attribuable : `0` (serveur). L'exclusion de `65535` pour la simulation **n'est plus utile** depuis que les véhicules simulés sont sur un micro:bit dédié avec leurs propres ID ; `radio_id` peut revenir à `1..65535`. | Revu (v0.4), à valider avec l'équipe Radio |
| H24 | Incohérence du SFD sur le moment de l'ORDRE DE MISSION (UC04 étape 5 contre RG09 et §12.1). | Réponse proposée par P7 (v0.4) : à la validation, en parallèle des alertes. SFD corrigé (v0.9, §12.1 et RG09) |
| H25 | Les véhicules simulés du micro:bit dédié sont déclarés dans `vehicle` comme des véhicules réels (`simulated = true` pour l'affichage seulement) ; leurs clés sont dérivées de la clé principale comme celles des vrais véhicules, sur les micro:bit. | Nouveau (v0.4), à valider avec l'équipe Radio |
| H26 | Les noms de P7 (`DISPATCHED`, `MOBILIZED`) sont repris dans le SFD v0.9 ; ils le seront dans le code partagé (énumérations) et l'App QG. | SFD aligné (v0.5) |
| H27 | Un changement de gravité avant l'engagement annule la proposition ouverte et la recalcule ; une hausse après l'engagement donne une proposition complémentaire (`reason = 'ESCALATION'`). | Nouveau (v0.5), à valider |
| H28 | Un incident dont **toutes** les interventions ont été annulées ou interrompues, sans qu'aucune n'ait abouti, revient `AWAITING_VALIDATION` : l'opérateur engage d'autres moyens ou annule l'incident. | Nouveau (v0.5), à valider |
| H29 | 🤝 L'heure d'une trame est corrigée par `receivedAt` au-delà d'une minute d'écart ; l'horloge du PC passerelle est synchronisée. | Nouveau (v0.5), à valider avec l'équipe Mobile |
| H30 | Après la panne d'un véhicule, le remplaçant est choisi par l'opérateur (UC04) parmi les véhicules disponibles du même type, du plus proche au plus loin ; pas de calcul automatique. | Nouveau (v0.5), à valider |

---

## 12. Annexe : DDL des contraintes délicates

À reprendre dans `V1__schema_initial.sql`.

### 12.1 RG19 : un véhicule, pas deux missions qui se chevauchent

```sql
CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE vehicle_reservation
  ADD CONSTRAINT ex_vehicle_reservation_overlap
  EXCLUDE USING gist (vehicle_id WITH =, time_slot WITH &&)
  WHERE (active);
```

### 12.2 RG20 : un pompier, pas deux missions qui se chevauchent

```sql
ALTER TABLE mission_registration
  ADD CONSTRAINT ex_mission_registration_overlap
  EXCLUDE USING gist (firefighter_id WITH =, time_slot WITH &&)
  WHERE (status IN ('REGISTERED', 'CONFIRMED'));

CREATE FUNCTION propagate_mission_time_slot() RETURNS trigger AS $$
BEGIN
  UPDATE vehicle_reservation SET time_slot = NEW.time_slot WHERE mission_id = NEW.id;
  UPDATE mission_registration  SET time_slot = NEW.time_slot WHERE mission_id = NEW.id;
  RETURN NEW;
END $$ LANGUAGE plpgsql;

CREATE TRIGGER trg_planned_mission_time_slot
  AFTER UPDATE OF starts_at, ends_at ON planned_mission
  FOR EACH ROW EXECUTE FUNCTION propagate_mission_time_slot();
```

Un nouveau créneau qui crée un chevauchement fait échouer toute la mise à jour : comportement voulu.

### 12.3 UC19 2b : la dernière place

```sql
UPDATE planned_mission
   SET registered_count = registered_count + 1, version = version + 1
 WHERE id = :missionId AND status = 'OPEN'
RETURNING registered_count, required_firefighter_count;
-- 0 ligne : mission plus ouverte → refus. Violation de ck_planned_mission_capacity → refus (2b).
-- registered_count = required_firefighter_count : FULL + inscriptions CONFIRMED (RG21), même transaction.

INSERT INTO mission_registration (mission_id, firefighter_id, time_slot)
SELECT id, :firefighterId, time_slot FROM planned_mission WHERE id = :missionId;
-- Violation de ex_mission_registration_overlap : RG20.
```

### 12.4 UC04 5a : un véhicule engagé une seule fois

```sql
CREATE UNIQUE INDEX ux_vehicle_assignment_active
  ON vehicle_assignment (vehicle_id)
  WHERE status IN ('DISPATCHED', 'EN_ROUTE', 'ON_SITE', 'RETURNING');
```

### 12.5 Idempotence du service de décision

```sql
CREATE UNIQUE INDEX ux_intervention_proposed_incident
  ON intervention (incident_id)
  WHERE status = 'PROPOSED' AND reinforcement_request_id IS NULL;

CREATE UNIQUE INDEX ux_intervention_proposed_reinforcement
  ON intervention (reinforcement_request_id)
  WHERE status = 'PROPOSED';

CREATE UNIQUE INDEX ux_intervention_active_radio_number
  ON intervention (radio_number)
  WHERE status IN ('DISPATCHED', 'IN_PROGRESS', 'ON_SITE');
```

Le service insère sa proposition avec `ON CONFLICT DO NOTHING` ; aucune ligne insérée → un autre calcul l'a déjà fait, il s'arrête.

### 12.6 Transitions qui dépendent des lignes sœurs (UC06, UC09, UC10)

Ordre des verrous, le même pour tous : véhicules (par `vehicle_id` croissant), intervention, incident, pompiers.

```sql
-- Traitement d'une trame STATUT 3 « fin » ; :t est l'heure retenue (§8.5)
SELECT 1 FROM vehicle_radio_state WHERE vehicle_id = :vehicleId FOR UPDATE;    -- 1. trames du véhicule en série
SELECT 1 FROM intervention WHERE id = :interventionId FOR UPDATE;              -- 2. véhicules de l'intervention en série

UPDATE vehicle_assignment
   SET status = 'RETURNING', work_completed_at = :t, last_status_frame_at = :t
 WHERE id = :assignmentId
   AND status IN ('DISPATCHED', 'EN_ROUTE', 'ON_SITE')         -- jamais en arrière
   AND (last_status_frame_at IS NULL OR last_status_frame_at <= :t); -- trame plus ancienne ignorée
-- « <= » : deux statuts peuvent porter la même seconde ; la progression suffit à les ordonner.
UPDATE vehicle SET status = 'RETURNING', version = version + 1 WHERE id = :vehicleId;
-- puis réévaluation de l'intervention et de l'incident, ci-dessous.
```

**Réévaluation**, par une méthode unique appelée après **chaque** fin, annulation ou panne, et après chaque rejet de proposition ou refus de renfort. L'oublier à un seul endroit laisse un incident ouvert pour toujours.

```sql
-- Intervention : plus aucun véhicule au travail → COMPLETED si l'un d'eux a fini, sinon CANCELLED
UPDATE intervention i
   SET status     = CASE WHEN f.completed THEN 'COMPLETED' ELSE 'CANCELLED' END,
       completed_at = CASE WHEN f.completed THEN :t::timestamptz END,
       cancelled_at  = CASE WHEN f.completed THEN NULL ELSE :t::timestamptz END,
       version    = i.version + 1
  FROM (SELECT EXISTS (SELECT 1 FROM vehicle_assignment
                        WHERE intervention_id = :interventionId AND work_completed_at IS NOT NULL) AS completed) f
 WHERE i.id = :interventionId
   AND i.status IN ('DISPATCHED', 'IN_PROGRESS', 'ON_SITE')
   AND NOT EXISTS (SELECT 1 FROM vehicle_assignment
                    WHERE intervention_id = :interventionId
                      AND status IN ('DISPATCHED', 'EN_ROUTE', 'ON_SITE'));

-- Incident : rien en cours, rien à valider, aucun renfort ni aggravation en attente
SELECT 1 FROM incident WHERE id = :incidentId FOR UPDATE;                      -- 3. incident
UPDATE incident i
   SET status  = CASE WHEN EXISTS (SELECT 1 FROM intervention
                                    WHERE incident_id = i.id AND status = 'COMPLETED')
                      THEN 'RESOLVED' ELSE 'AWAITING_VALIDATION' END,          -- H28
       version = version + 1
 WHERE i.id = :incidentId AND i.status = 'IN_PROGRESS'
   AND i.severity <= i.processed_severity
   AND NOT EXISTS (SELECT 1 FROM intervention
                    WHERE incident_id = i.id
                      AND status IN ('PROPOSED', 'DISPATCHED', 'IN_PROGRESS', 'ON_SITE'))
   AND NOT EXISTS (SELECT 1 FROM reinforcement_request
                    WHERE incident_id = i.id AND status = 'PENDING');
```

Une intervention **sans véhicule** (mission planifiée, RG16) n'a pas de trame de fin : l'opérateur la termine lui-même, puis l'incident est réévalué.

**Annulation d'une intervention par l'opérateur** (`DISPATCHED` ou `IN_PROGRESS`), avec les mêmes verrous, pris **avant** de numéroter la trame ANNULATION :

| Véhicule | Affectation | Véhicule | Équipiers |
|---|---|---|---|
| Pas encore parti (`DISPATCHED`) | `CANCELLED` | `AVAILABLE` | Libérés aussitôt, alertes en attente `CANCELLED` |
| Déjà parti (`EN_ROUTE`) | `RETURNING`, sans `work_completed_at` | `RETURNING`, puis `AVAILABLE` à la trame STATUT 4 | Libérés au retour en caserne |

Le véhicule en route garde ainsi une affectation active : la trame « disponible en caserne » s'y rattache, et il ne peut pas être engagé ailleurs entre-temps.

**Panne en intervention** (STATUT 5) : l'affectation passe `INTERRUPTED`, le véhicule `UNAVAILABLE`, les alertes en attente `CANCELLED` ; les équipiers sont libérés, donc de nouveau alertables ; le journal reçoit `VEHICLE_BROKEN_DOWN` et le QG est prévenu pour choisir un remplaçant (H30). L'intervention est ensuite réévaluée.

### 12.7 Numéro radio d'intervention

```sql
CREATE SEQUENCE intervention_radio_number_seq MINVALUE 1 MAXVALUE 65535 CYCLE;

-- À la validation (UC03, UC04, UC20) :
-- après le verrou des vehicle_radio_state concernés (§12.6)
UPDATE intervention
   SET status = 'DISPATCHED', radio_number = nextval('intervention_radio_number_seq'),
       validated_by = :operatorId, validated_at = now(), version = version + 1
 WHERE id = :id AND version = :version AND status = 'PROPOSED';
-- Violation de ux_intervention_active_radio_number (après 65 535 validations,
-- si une intervention très ancienne est encore active) : réessayer avec la valeur suivante.
```

### 12.8 Alertes : sélection et réponse

```sql
-- Choix des candidats pour un véhicule (P5) :
SELECT p.user_account_id
  FROM firefighter p
  JOIN station c ON c.id = p.station_id
 WHERE p.active AND p.status = 'AVAILABLE'
   AND NOT EXISTS (SELECT 1 FROM alert a
                    WHERE a.firefighter_id = p.user_account_id
                      AND ((a.vehicle_assignment_id = :assignmentId AND a.alert_round = :alert_round)
                           -- sans relance, un refus vaut pour toute l'intervention
                           OR (:alert_round = 0 AND a.intervention_id = :interventionId
                               AND a.status IN ('DECLINED', 'EXPIRED'))))
   AND NOT EXISTS (SELECT 1 FROM mission_registration i
                    WHERE i.firefighter_id = p.user_account_id AND i.status IN ('REGISTERED','CONFIRMED')
                      AND i.time_slot && tstzrange(now(), now() + :duration))
 -- La caserne du véhicule est à distance 0 : elle passe en premier.
 ORDER BY ST_Distance(c.position, (SELECT position FROM station WHERE id = :vehicleStationId)),
          p.status_changed_at
 LIMIT :missingCount
 FOR UPDATE OF p SKIP LOCKED;
-- puis, même transaction : firefighter.status = 'ALERTED' et INSERT INTO alert.

-- Réponse du pompier :
UPDATE alert SET status = 'ACCEPTED', responded_at = now()
 WHERE id = :alertId AND firefighter_id = :currentUserId
   AND status = 'SENT' AND expires_at > now();
-- 0 ligne → 409 « alerte expirée ou déjà traitée ».
```

### 12.9 Tables de suivi et purge

```sql
CREATE TABLE vehicle_position (
  vehicle_id     bigint      NOT NULL REFERENCES vehicle(id),
  recorded_at      timestamptz NOT NULL,
  received_at        timestamptz NOT NULL DEFAULT now(),
  position        geography(Point,4326) NOT NULL,
  speed_kmh     smallint CHECK (speed_kmh BETWEEN 0 AND 255),
  heading_deg         smallint CHECK (heading_deg BETWEEN 0 AND 359),
  during_intervention boolean     NOT NULL,
  CONSTRAINT pk_vehicle_position PRIMARY KEY (vehicle_id, recorded_at)
);
CREATE INDEX ix_vehicle_position_purge ON vehicle_position (recorded_at) WHERE NOT during_intervention;

CREATE TABLE sensor_measurement (
  vehicle_id  bigint      NOT NULL REFERENCES vehicle(id),
  sensor_code smallint    NOT NULL REFERENCES sensor_code(code),
  recorded_at   timestamptz NOT NULL,
  raw_value smallint    NOT NULL,
  CONSTRAINT pk_sensor_measurement PRIMARY KEY (vehicle_id, sensor_code, recorded_at)
);
CREATE INDEX ix_sensor_measurement_recorded_at ON sensor_measurement (recorded_at);

-- Purge quotidienne (tâche planifiée du backend) :
DELETE FROM vehicle_position WHERE NOT during_intervention AND recorded_at < now() - interval '7 days';
DELETE FROM sensor_measurement    WHERE recorded_at < now() - interval '7 days';
```

### 12.10 Clé d'idempotence dans la transaction métier

```sql
BEGIN;
INSERT INTO idempotency_key (user_account_id, key, request_fingerprint, method_route)
VALUES (:u, :key, :fingerprint, :route)
ON CONFLICT DO NOTHING;
-- 0 ligne insérée : relire la ligne (une requête concurrente attend ici le commit de la première).
--   empreinte différente → 422 ; http_status renseigné → rejouer la réponse.
-- 1 ligne insérée : traitement métier, puis
UPDATE idempotency_key SET http_status = :code, response_body = :corps
 WHERE user_account_id = :u AND key = :key;
COMMIT;
```

### 12.11 Création d'un compte (UC13)

`keycloak_sub` est obligatoire : le compte Keycloak est donc créé **avant** l'insertion en base.

1. Vérifier en base que l'`username` est libre et que la caserne existe.
2. Chercher le compte Keycloak par `username` : s'il existe sans ligne `user_account` (tentative précédente interrompue), reprendre son `sub` et réappliquer le rôle demandé ; sinon, le créer (API d'administration) et récupérer son `sub`.
3. Insérer `user_account` (et `firefighter`) avec ce `sub`, dans une seule transaction.
4. Si cette transaction échoue, supprimer le compte Keycloak créé à l'étape 2 (compensation) et renvoyer l'erreur.

Si le backend s'arrête entre les étapes 2 et 3, le compte existe dans Keycloak seulement : il ne donne accès à rien (`403`, P3), et une nouvelle tentative le reprend à l'étape 2.

### 12.12 Index spatiaux et index utiles

```sql
CREATE INDEX ix_incident_position       ON incident            USING gist (position);
CREATE INDEX ix_vehicle_radio_state_position  ON vehicle_radio_state USING gist (last_position);
CREATE INDEX ix_station_position        ON station             USING gist (position);
CREATE INDEX ix_planned_mission_position        ON planned_mission   USING gist (position);
CREATE INDEX ix_incident_occurred_at           ON incident (occurred_at);
CREATE INDEX ix_firefighter_station_status  ON firefighter (station_id, status) WHERE active;
CREATE UNIQUE INDEX ux_received_frame      ON received_frame (vehicle_id, sequence_number, fingerprint);
CREATE UNIQUE INDEX ux_sent_frame_pending ON sent_frame (vehicle_id, sequence_number)
  WHERE status IN ('PENDING', 'SENT');
-- + un index par clé étrangère (§1), vérifié en CI.
```

### 12.13 « Réservé » : un état déduit (RG18, UC08)

```sql
-- Véhicule réservé en ce moment (affichage QG)
SELECT EXISTS (SELECT 1 FROM vehicle_reservation r
                WHERE r.vehicle_id = :vehicleId AND r.active AND r.time_slot @> now());

-- Pompier retenu par une mission en ce moment (affichage, et refus d'un changement de disponibilité, UC08 2a)
SELECT EXISTS (SELECT 1 FROM mission_registration i
                WHERE i.firefighter_id = :firefighterId AND i.status IN ('REGISTERED', 'CONFIRMED') AND i.time_slot @> now());
```

L'API renvoie ce résultat dans un champ `reserved`, à côté du `status` ; le QG affiche « Réservé » quand il est vrai et que le statut est `AVAILABLE` (ou `UNAVAILABLE` pour un pompier). Pour **proposer** une ressource, on n'utilise pas cette requête mais celle de P4, qui tient aussi compte des créneaux à venir.
