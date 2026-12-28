# Schéma de la base de données

**Projet :** Système de gestion et de suivi des incidents pour le SDMIS de Lyon (4IRC – Projet scientifique)
**Version :** 0.5, 22/12/2026 (revue du modèle, parcours rejoués sur PostgreSQL 17 + PostGIS : accès concurrents, droits du service de décision, cycles de vie sans impasse, état « Réservé » déduit et non stocké, tables de suivi non partitionnées)
**Versions précédentes :** 0.4 du 11/12/2026 (retours du jalon de validation) ; 0.3 et 0.2 du 11/12/2026 ; 0.1 du 10/12/2026 (premier jet)
**Sources :** SFD v0.9 (`docs/SFD.md`), choix techniques v1.16 (`docs/choix-techniques.md`), points à définir (`docs/STG-points-a-definir.md`), revue du schéma (document de travail, hors dépôt)
**Diagrammes :** modèle conceptuel `docs/modele-conceptuel-donnees.png` ; modèle physique en Mermaid au §2.2 (affiché par GitHub)

**Base retenue (W6, décidé) :** PostgreSQL + PostGIS, accès par JPA / Hibernate (+ Hibernate Spatial), migrations Flyway, le backend est seul propriétaire du schéma (W11). Le service de décision lit et écrit dans la même base, avec un utilisateur SQL aux droits limités (§8.9), et communique par `LISTEN/NOTIFY` (W17). Keycloak a sa propre base `keycloak` sur le même serveur (W24) : elle n'est pas décrite ici.

> Ce document **propose** un modèle. Les choix qui n'étaient pas tranchés dans `choix-techniques.md` sont signalés par 🟡 : le §9 propose une réponse pour chacun (P1 à P6), appliquée dans les tables. Les points qui demandent l'accord de l'équipe Mobile ou une correction du SFD sont signalés par 🤝 et listés au §11. Rien n'est figé tant que l'équipe ne l'a pas validé.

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

Le statut de l'affectation ne décrit **que le véhicule**. L'état de l'équipage est porté à part (`equipage_constitue_le`, et le décompte des `equipier`). Voir la proposition P7 (§9) pour l'ordre des événements.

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
| Transitions automatiques | Les changements d'état venus de la radio, des tâches planifiées ou du service de décision se font par `UPDATE … WHERE statut = <état attendu>` en SQL natif (0 ligne = l'état a changé entre-temps), pas par l'entité versionnée. **Tout `UPDATE` natif d'une table qui a une colonne `version` fait aussi `version = version + 1`** : sans cela, l'opérateur qui enregistre ensuite réécrit l'ancien statut sans recevoir de `409` (Hibernate écrit toutes les colonnes par défaut). Une transition qui dépend des lignes « sœurs » (intervention terminée quand tous ses véhicules ont fini, incident résolu quand toutes ses interventions sont terminées) verrouille d'abord le parent (`SELECT … FOR UPDATE`), voir §12.6. |
| Ordre des verrous | Toute transaction, y compris celles de l'opérateur, prend ses verrous dans le même ordre : `vehicule_etat_radio` (par `vehicule_id` croissant), `intervention`, `incident`, puis `pompier`. Une transaction qui émet une trame (validation, annulation) verrouille donc `vehicule_etat_radio` **en premier**, car elle y prend son numéro de séquence. |
| Traçabilité | `cree_le timestamptz NOT NULL DEFAULT now()` et `modifie_le timestamptz` sur les tables métier (non répétées). `modifie_le` est tenu par un déclencheur `BEFORE UPDATE` générique, pour couvrir aussi les `UPDATE` natifs et le service de décision. |
| Suppression | Pas de suppression physique des référentiels et des comptes : colonne `actif boolean` (UC12 2a, UC13 4a). |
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

Cardinalités à lire avec les cycles de vie : un incident `SIGNALE` n'a pas encore d'intervention, et une mission planifiée sans véhicule (RG16) donne une intervention sans affectation, dont les équipiers ne sont rattachés à aucun véhicule.

Correspondance avec les tables : `OPERATEUR` et `POMPIER` → `utilisateur` (+ `pompier`) ; `AFFECTATION` → `affectation_vehicule` ; `ORDRE_DE_MISSION` → `trame_emise` de type `0x10` et `affectation_vehicule.ordre_mission_le` ; `POSITION` → `position_vehicule` ; `RESERVATION` → `reservation_vehicule` ; `INSCRIPTION` → `inscription_mission` ; `POMPIER.simule` se déduit de `utilisateur.type_compte`. Les autres entités portent le nom de leur table. Le détail est au §2.2 et aux §4 à §8.

### 2.2 Modèle physique

Toutes les tables. Les colonnes sont simplifiées ; le détail est aux §4 à §8.

```mermaid
erDiagram
    CASERNE ||--o{ VEHICULE : "rattache"
    CASERNE ||--o{ POMPIER : "rattache"
    TYPE_VEHICULE ||--o{ VEHICULE : "type"
    TYPE_INCIDENT ||--o{ MOYEN_REQUIS : "moyens par gravité"
    TYPE_VEHICULE ||--o{ MOYEN_REQUIS : "type demandé"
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
| `statut_intervention` | `PROPOSEE`, `ENGAGEE`, `EN_COURS`, `SUR_PLACE`, `TERMINEE`, `REJETEE`, `ANNULEE` | SFD §7.2 |
| `mode_intervention` | `AUTO` (calculée par le service de décision), `MANUELLE` (UC04, UC05 1a) | Revue §2.9 |
| `motif_intervention` | `INITIALE`, `RENFORT` (UC05, avec une demande), `AGGRAVATION` (gravité relevée sur un incident en cours de traitement), `MISSION_PLANIFIEE` (UC20) | Revue §2.9, v0.5 |
| `statut_vehicule` | `DISPONIBLE`, `ENGAGE`, `EN_ROUTE`, `SUR_PLACE`, `RETOUR`, `INDISPONIBLE` (code radio 5 seulement) | SFD §7.3 ; la panne décidée par l'administrateur est `en_service = false` (H13). « Réservé » est déduit (§12.13) |
| `statut_affectation_vehicule` | `PROPOSE`, `RETIRE` (retiré avant validation, UC03 2a), `ENGAGE`, `EN_ROUTE`, `SUR_PLACE`, `RETOUR`, `TERMINE`, `ANNULE` (annulé avant le départ), `INTERROMPU` (panne en intervention, code radio 5). Ordre de progression : `ENGAGE < EN_ROUTE < SUR_PLACE < RETOUR < TERMINE` (une trame ne fait jamais reculer) | Suit le véhicule *sur cette intervention* |
| `statut_pompier` | `INDISPONIBLE`, `DISPONIBLE`, `ALERTE`, `MOBILISE` | SFD §7.4. « Réservé » est déduit (§12.13) |
| `statut_alerte` | `ENVOYEE`, `ACCEPTEE`, `REFUSEE`, `EXPIREE` (RG08, 2 min), `ANNULEE` | UC07, RG08 |
| `origine_equipier` | `ALERTE`, `MISSION_PLANIFIEE`, `MANUELLE` | |
| `statut_demande_renfort` | `EN_ATTENTE`, `ACCEPTEE`, `REFUSEE` | UC05 |
| `statut_mission` | `BROUILLON`, `OUVERTE`, `COMPLETE`, `EN_COURS`, `TERMINEE`, `ANNULEE` | SFD §7.5 |
| `statut_inscription` | `INSCRIT`, `VALIDEE` (RG21, ou lancement en sous-effectif), `DESINSCRIT`, `ANNULEE`, `HONOREE` (mission terminée : le pompier n'est plus retenu, même avant la fin du créneau) | UC19, RG21, UC20 |
| `type_compte` | `HUMAIN`, `OPERATEUR_SIMULE`, `POMPIER_SIMULE`. **Informatif seulement** (affichage, filtres de l'historique) : n'est jamais utilisé pour autoriser une action. Les comptes techniques (passerelle, simulation) n'ont pas de ligne `utilisateur` (P3). | UC13 2a, UC15, UC21 |
| `statut_trame_emise` | `EN_ATTENTE`, `ENVOYEE`, `ACQUITTEE`, `ECHEC` | SFD §10.2 |
| `plateforme_mobile` | `ANDROID`, `IOS` | C17 |
| `type_evenement_incident` | `INCIDENT_DECLARE`, `GRAVITE_MODIFIEE`, `HORODATAGE_CORRIGE`, `PROPOSITION_CALCULEE`, `PROPOSITION_INCOMPLETE`, `PROPOSITION_ANNULEE`, `INTERVENTION_VALIDEE`, `INTERVENTION_REJETEE`, `VEHICULE_AJOUTE`, `VEHICULE_RETIRE`, `ORDRE_MISSION_ACQUITTE`, `ORDRE_MISSION_ECHEC`, `ALERTE_ENVOYEE`, `ALERTE_ACCEPTEE`, `ALERTE_REFUSEE`, `ALERTE_EXPIREE`, `PLUS_DE_POMPIER_DISPONIBLE`, `ALERTES_RELANCEES`, `EQUIPAGE_REDUIT_ACCEPTE`, `EQUIPAGE_CONSTITUE`, `EQUIPAGE_INCOMPLET_AU_DEPART`, `DEPART`, `ARRIVEE`, `FIN`, `RETOUR_CASERNE`, `VEHICULE_EN_PANNE`, `TRAME_INCOHERENTE`, `RENFORT_DEMANDE`, `RENFORT_ACCEPTE`, `RENFORT_REFUSE`, `COMPTE_RENDU`, `INTERVENTION_ANNULEE`, `INCIDENT_RESOLU`, `INCIDENT_CLOS`, `INCIDENT_ANNULE` | Journal (P2). **Pas de `CHECK` en base** : un journal en ajout seul ne doit jamais refuser une ligne ; la liste est tenue par l'énumération Java. |
| `type_evenement_mission` | `MISSION_CREEE`, `MISSION_MODIFIEE`, `VEHICULE_RESERVE`, `VEHICULE_LIBERE`, `NOTIFICATION_ENVOYEE`, `INSCRIPTION`, `DESINSCRIPTION`, `MISSION_COMPLETE`, `LANCEMENT_PROPOSE`, `MISSION_LANCEE`, `MISSION_TERMINEE`, `MISSION_ANNULEE`, `MISSION_NON_LANCEE` | Journal des missions (revue §2.7), pas de `CHECK` |
| `type_notification` | `ALERTE`, `MISSION_OUVERTE`, `MISSION_CONFIRMEE`, `MISSION_MODIFIEE`, `MISSION_ANNULEE`, `REPONSE_RENFORT` | H17 |

Les **rôles** restent dans Keycloak, seule source des droits : `operator`, `simulated_operator` (nouveau : déclarer un incident et modifier la gravité des siens, H20), `administrator`, `firefighter` ; comptes techniques `gateway`, `simulation` (C33, à mettre à jour). Ils ne sont pas copiés en base.

Codes numériques de la radio (SFD §10.2), gardés en `smallint` : type de trame (`0x01` à `0x7F`), code statut véhicule (1 = en route … 5 = indisponible), code capteur (table `code_capteur`), code type d'incident (`type_incident.code_radio`). **Valeurs d'ID radio non attribuables** 🤝 : `0` (serveur) et `65535` (canal de la simulation, revue §2.4).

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

### `moyen_requis` (matrice du SFD §9.2)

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
| `id_radio` | `integer` | NOT NULL, UNIQUE, CHECK `1..65534` | Octets 1–2 de la trame ; UC12 3a. `0` et `65535` non attribuables 🤝 |
| `immatriculation` | `varchar(20)` | NOT NULL, UNIQUE | |
| `type_vehicule_id` | `bigint` | NOT NULL, FK | |
| `caserne_id` | `bigint` | NOT NULL, FK | |
| `statut` | `varchar(30)` | NOT NULL DEFAULT `'DISPONIBLE'`, CHECK `statut_vehicule` | État opérationnel. **Recopie** de l'affectation active, mise à jour dans la même transaction ; la garantie contre la double affectation est l'index `ux_affectation_vehicule_active` (§12.4) |
| `en_service` | `boolean` | NOT NULL DEFAULT true | Panne / maintenance décidée par l'administrateur (UC12). Une trame radio ne la change jamais (H13) |
| `simule` | `boolean` | NOT NULL DEFAULT false | Affichage QG seulement (UC12, UC16) |
| `actif` | `boolean` | NOT NULL DEFAULT true | Désactivé = retiré du parc |
| `version` | `integer` | NOT NULL DEFAULT 0 | `@Version` |

Un véhicule est **proposable** si `actif AND en_service AND statut = 'DISPONIBLE'` et s'il n'a pas de réservation qui empiète (P4). C'est cette requête, et non un statut, qui retire un véhicule réservé du pool d'urgence (RG18).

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
| `actif` | `boolean` | NOT NULL DEFAULT true | `false` si le rôle `firefighter` est retiré (UC13 étape 4) : plus alertable |
| `version` | `integer` | NOT NULL DEFAULT 0 | |

Index `(caserne_id, statut) WHERE actif` : effectifs par caserne (UC02) et choix des pompiers à alerter (P5).

### `jeton_fcm` (C17)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `utilisateur_id` | `bigint` | NOT NULL, FK | |
| `jeton` | `varchar(512)` | NOT NULL, UNIQUE | Un jeton FCM fait ~160 à 200 caractères ; un téléphone qui change de compte → la ligne est réattribuée |
| `plateforme` | `varchar(10)` | NOT NULL, CHECK `plateforme_mobile` | |
| `modifie_le` | `timestamptz` | NOT NULL | |

Un jeton refusé par FCM (`UNREGISTERED`) est supprimé. Les pompiers simulés n'ont pas de jeton (H21) : l'absence de jeton n'est pas une erreur.

---

## 6. Tables : incidents et interventions (UC01 à UC07, UC09 à UC11)

### `incident`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `type_incident_id` | `bigint` | NOT NULL, FK | |
| `gravite` | `smallint` | NOT NULL, CHECK `1..3` | Modifiable (opérateur ; opérateur simulé sur ses incidents, H20) |
| `gravite_traitee` | `smallint` | NOT NULL, CHECK `1..3` | Gravité prise en compte par le dernier calcul de moyens. Égale à `gravite` tant que l'incident n'est pas en cours de traitement ; ensuite, `gravite > gravite_traitee` signale une aggravation à traiter (§8.9) |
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

Le service de décision réserve l'incident **avant** d'écrire sa proposition, dans la même transaction : `UPDATE incident SET statut = 'EN_ATTENTE_VALIDATION', version = version + 1 WHERE id = :id AND statut = 'SIGNALE' AND gravite = :graviteLue` ; 0 ligne (incident annulé ou gravité modifiée pendant le calcul) → il abandonne.

**Changement de gravité (H27) :**
- **avant l'engagement** (`SIGNALE`, `EN_ATTENTE_VALIDATION`) : le backend recopie `gravite` dans `gravite_traitee`, passe la proposition ouverte à `ANNULEE` (`PROPOSITION_ANNULEE`), remet l'incident à `SIGNALE` et notifie `incident_a_traiter` ;
- **après l'engagement** (`EN_COURS_TRAITEMENT`) : une hausse laisse `gravite_traitee` inchangée, annule une éventuelle proposition `AGGRAVATION` ouverte et notifie `incident_a_traiter`. Le service propose les moyens de la matrice qui ne sont pas déjà engagés (`motif = 'AGGRAVATION'`), ou rien s'ils suffisent, et met `gravite_traitee` à jour dans tous les cas. Une baisse ne déclenche rien.

**Annulation (UC06 1a) :** dans la même transaction, la proposition ouverte passe à `ANNULEE` et ses affectations à `RETIRE`.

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

Rejeter la **proposition** ne refuse pas la **demande** : elle reste `EN_ATTENTE`, sans nouveau calcul automatique, jusqu'à ce que l'opérateur choisisse lui-même les moyens (intervention `MANUELLE` avec `demande_renfort_id`, la demande passe `ACCEPTEE`) ou refuse la demande (`REFUSEE`). Tant qu'elle attend, l'incident ne peut pas passer `RESOLU` (§12.6).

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
| `numero_radio` | `integer` | NULL, CHECK `1..65535` | Numéro radio d'intervention dans les trames (H10). **NULL tant que `PROPOSEE`**, attribué à la validation par `nextval('seq_numero_radio')` (séquence qui reboucle, §12.7) |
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
- `ck_intervention_validee CHECK (statut IN ('PROPOSEE','REJETEE','ANNULEE') OR (valide_par IS NOT NULL AND valide_le IS NOT NULL))` (RG06). `ANNULEE` est admise sans validation : une proposition ouverte est annulée avec son incident.
- `ck_intervention_numero CHECK (statut IN ('PROPOSEE','REJETEE','ANNULEE') OR numero_radio IS NOT NULL)`.
- `ck_intervention_renfort CHECK ((motif = 'RENFORT') = (demande_renfort_id IS NOT NULL))`.
- **Une seule proposition ouverte** par incident et par demande de renfort (idempotence du service de décision, §12.5).
- `numero_radio` unique parmi les interventions actives (`ENGAGEE`, `EN_COURS`, `SUR_PLACE`). Le backend **ne retrouve pas** l'intervention d'une trame par ce numéro : il la retrouve par le véhicule (son affectation active) et compare le numéro de la trame à `affectation_vehicule.numero_radio` ; s'ils diffèrent, la trame est acquittée, ignorée et journalisée (`TRAME_INCOHERENTE`). Un véhicule **sans affectation active** reste piloté par sa radio : code 4 → `DISPONIBLE`, code 5 → `INDISPONIBLE` ; les autres codes sont acquittés et journalisés.

### `affectation_vehicule`

Un véhicule sur une intervention (§0 : *affectation*), avec les horaires de son parcours. `statut` ne décrit **que le véhicule** ; l'équipage est suivi par `equipage_constitue_le`, `alerte` et `equipier`.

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
| `ordre_mission_le` | `timestamptz` | NULL | **Véhicule** : ordre de mission (trame 0x10) acquitté |
| `relance_alertes` | `smallint` | NOT NULL DEFAULT 0 | **Pompiers** : nombre de fois où l'opérateur a relancé les alertes de ce véhicule (UC07 2c) |
| `equipage_constitue_le` | `timestamptz` | NULL | **Pompiers** : équipage minimum atteint (RG09). Reste NULL si la mobilisation est désactivée (P8). Indépendant de `statut`, qui ne décrit que le véhicule (§0, P7) |
| `depart_le` / `arrivee_le` / `fin_le` / `retour_caserne_le` | `timestamptz` | NULL | Horodatages des trames STATUT |
| `derniere_trame_le` | `timestamptz` | NULL | Heure retenue (§8.5) de la dernière trame STATUT appliquée : une trame plus ancienne est ignorée |

Contraintes :
- `UNIQUE (intervention_id, vehicule_id)`.
- `ck_affectation_numero CHECK (statut IN ('PROPOSE','RETIRE') OR numero_radio IS NOT NULL)` : seule la validation par le backend engage un véhicule. Le service de décision n'a pas le droit d'écrire `numero_radio` (§8.9).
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
| `relance` | `smallint` | NOT NULL DEFAULT 0 | Copie de `affectation_vehicule.relance_alertes` à l'envoi |
| `envoyee_le` | `timestamptz` | NOT NULL DEFAULT now() | |
| `expire_le` | `timestamptz` | NOT NULL | `envoyee_le + 2 min` (RG08) |
| `repondue_le` | `timestamptz` | NULL | |

Contraintes et index :
- `ux_alerte_en_attente (pompier_id) WHERE statut = 'ENVOYEE'` : une alerte en attente par pompier.
- `uq_alerte_affectation_pompier UNIQUE (affectation_vehicule_id, pompier_id, relance)` : un pompier n'est alerté qu'une fois par véhicule et par relance. Il peut l'être de nouveau pour un véhicule de remplacement, ou si l'opérateur relance. Sans relance, un refus vaut pour toute l'intervention : c'est la requête de §12.8 qui l'applique.
- `ix_alerte_expiration (expire_le) WHERE statut = 'ENVOYEE'` pour la tâche d'expiration.
- Réponse **conditionnée au délai** : voir §12.8.

### `equipier`

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `intervention_id` | `bigint` | NOT NULL, FK | |
| `pompier_id` | `bigint` | NOT NULL, FK | |
| `affectation_vehicule_id` | `bigint` | NULL | FK composée `(affectation_vehicule_id, intervention_id)`. Toujours renseigné si `origine = 'ALERTE'` ; à UC20, les inscrits sont répartis dans les véhicules réservés ; NULL seulement pour une mission sans véhicule (RG16) |
| `caserne_id` | `bigint` | NOT NULL, FK | Caserne du pompier au moment de sa mobilisation (UC14) |
| `origine` | `varchar(20)` | NOT NULL, CHECK `origine_equipier` | |
| `alerte_id` | `bigint` | NULL, FK, UNIQUE | |
| `disponible_avant` | `boolean` | NOT NULL | Le pompier était `DISPONIBLE` ou `ALERTE` avant sa mobilisation. `false` pour un volontaire hors astreinte (RG17) : il redevient `INDISPONIBLE` à sa libération, pas `DISPONIBLE` |
| `mobilise_le` | `timestamptz` | NOT NULL DEFAULT now() | |
| `libere_le` | `timestamptz` | NULL | Fin de l'affectation de son véhicule (`TERMINE`, `ANNULE`, `INTERROMPU`), ou de l'intervention s'il n'a pas de véhicule |

Contraintes : `uq_equipier_affectation_pompier UNIQUE (affectation_vehicule_id, pompier_id)` (un pompier peut changer de véhicule sur la même intervention) ; `ux_equipier_actif (pompier_id) WHERE libere_le IS NULL` ; `ck_equipier_alerte CHECK (origine <> 'ALERTE' OR (alerte_id IS NOT NULL AND affectation_vehicule_id IS NOT NULL))`. RG09 compte les équipiers par `affectation_vehicule_id`.

### `compte_rendu` (UC11)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `id` | `bigint` | PK, identity | |
| `intervention_id` | `bigint` | NOT NULL, FK | |
| `pompier_id` | `bigint` | NOT NULL, FK → `pompier` | |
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

**Aucune mission ne reste ouverte après son créneau.** Une tâche planifiée passe à `ANNULEE` (`MISSION_NON_LANCEE`) toute mission `BROUILLON`, `OUVERTE` ou `COMPLETE` dont la `fin` est passée. Quand l'intervention d'une mission `EN_COURS` se termine ou est annulée, la mission passe `TERMINEE`, ses réservations à `active = false` et ses inscriptions à `HONOREE` : les ressources réintègrent le pool d'urgence même avant la fin du créneau (UC20).

Au lancement en sous-effectif (`OUVERTE` → `EN_COURS`), les inscriptions `INSCRIT` passent `VALIDEE`.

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

### 8.2 `position_vehicule` (W9 : table classique)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `vehicule_id` | `bigint` | PK, FK | |
| `horodatage` | `timestamptz` | PK | Heure retenue de la trame POSITION (§8.5) |
| `recue_le` | `timestamptz` | NOT NULL DEFAULT now() | RG13 |
| `position` | `geography(Point,4326)` | NOT NULL | |
| `vitesse_kmh` | `smallint` | NULL, CHECK `0..255` | |
| `cap_deg` | `smallint` | NULL, CHECK `0..359` | |
| `en_intervention` | `boolean` | NOT NULL | Le véhicule avait une affectation active à la réception : décide de la rétention |

Clé primaire `(vehicule_id, horodatage)` : insertion par `INSERT … ON CONFLICT DO NOTHING`, donc une trame renvoyée par la passerelle n'est pas dupliquée. Rétention : positions `en_intervention` gardées (trajet d'UC14) ; les autres supprimées au bout de 7 jours par une purge quotidienne (§12.9). Le trajet d'une affectation se lit entre `depart_le` et `retour_caserne_le`.

**Pas de partitionnement** (H18) : environ 430 000 lignes par jour pour 50 véhicules, dont la plupart purgées à 7 jours, ne le justifient pas. Il ajouterait une tâche de création de partitions dont l'oubli bloque les insertions, ou, avec une partition de secours, la création des suivantes. À reconsidérer au-delà de quelques dizaines de millions de lignes.

### 8.3 `mesure_capteur` (télémétrie)

| Colonne | Type | Contraintes | Remarque |
|---|---|---|---|
| `vehicule_id` | `bigint` | PK, FK | |
| `code_capteur` | `smallint` | PK, FK → `code_capteur` | Un code inconnu est d'abord créé dans `code_capteur` (`declare = false`, `ON CONFLICT DO NOTHING`), H12 |
| `horodatage` | `timestamptz` | PK | Heure retenue de la trame (§8.5) |
| `valeur_brute` | `smallint` | NOT NULL | Entier signé 2 octets (P6) |

On n'enregistre une mesure que si la valeur **a changé** depuis `vehicule_capteur_courant`, ou au plus **une par minute** et par capteur. Rétention 7 jours (§12.9). Ordre de grandeur sans ce filtre : 2,6 millions de lignes par jour pour 50 véhicules (revue §1.7).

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
| `recue_passerelle_le` | `timestamptz` | NOT NULL | `recueLe` : heure de réception radio, donnée par la passerelle (C18) |
| `recue_le` | `timestamptz` | NOT NULL DEFAULT now() | Heure d'arrivée au backend |
| `trame` | `bytea` | NULL | Trame brute, pour le débogage |

`ux_trame_recue (vehicule_id, numero_sequence, empreinte)` : un renvoi (mêmes octets) est reconnu ; une **nouvelle** trame qui reprend un numéro après redémarrage du terminal a un autre horodatage, donc une autre empreinte, et est appliquée. Purge des lignes de plus de 24 h.

**Heure retenue d'une trame (H29).** L'heure de la trame vient du terminal, qui peut être déréglé. Une seule trame STATUT datée du futur ferait paraître toutes les suivantes plus anciennes, donc ignorées. Pour les trames POSITION, TÉLÉMÉTRIE et STATUT, le backend compare donc l'horodatage à `recueLe` :

- écart d'une minute au plus : l'horodatage de la trame est retenu ;
- au-delà, dans un sens ou dans l'autre : `recueLe` est retenu, et l'écart est noté au journal pour un STATUT (`HORODATAGE_CORRIGE`). L'information n'est pas perdue et la trame est acquittée normalement.

`recueLe` est l'heure de réception **radio**, pas celle de l'envoi au backend : une trame gardée dans le tampon de la passerelle conserve ainsi la bonne heure. L'horloge du PC passerelle doit être synchronisée (NTP).

**Renvoi légitime ou rejeu malveillant (retour du jalon, point 5).** La distinction se fait à deux niveaux :

Le choix C26 (décidé le 11/12) met dans le nonce l'ID radio, le sens, le **n° de séquence** et un **horodatage**. Tout se joue sur cet horodatage : si c'est l'heure de l'événement (la même à chaque renvoi), un renvoi est octet pour octet identique à un rejeu, et le micro:bit serveur ne peut pas les distinguer. C'est exactement la remarque du jury. Proposition : l'horodatage du nonce est l'**heure d'émission**, reprise à chaque essai.

| | Renvoi légitime (pas d'ACK au bout de 2 s) | Rejeu malveillant (trame captée puis réémise) |
|---|---|---|
| N° de séquence (dans le nonce et dans la trame en clair) | **Le même** qu'au premier envoi | Le même que la trame captée |
| Horodatage d'émission (dans le nonce) | **Nouveau** : la trame est rechiffrée, donc chiffré et étiquette changent | **Ancien** : l'attaquant ne peut pas le changer sans casser l'étiquette d'authentification |
| Micro:bit serveur (anti-rejeu) | Accepte : couple (séquence, horodatage) jamais vu, horodatage récent | **Rejette** : couple déjà vu, ou horodatage hors de la fenêtre (ex. plus de 30 s). La trame n'atteint jamais la passerelle |
| Backend (`trame_recue`, anti-doublon) | Reconnaît le doublon (même séquence, même trame en clair) : réacquitte sans réappliquer | — |

Autrement dit, l'**anti-rejeu** est fait par les micro:bit avec l'horodatage d'émission, et l'**anti-doublon** par le backend avec le n° de séquence. Le backend ne voit ni clés ni nonces (C23) : la trame en clair qu'il reçoit ne contient pas l'horodatage d'émission, donc un renvoi lui arrive identique au premier envoi. 🤝 Points pour Théo (C26), hors de cette base : le micro:bit n'a pas d'horloge, l'heure doit venir de l'App Terrain (GPS) à la montée et de la passerelle à la descente ; et la liste des couples déjà vus doit tenir dans la mémoire du micro:bit serveur (fenêtre courte par véhicule).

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

Depuis la décision du 11/12, les véhicules simulés sont joués par le **simulateur de camions** : un programme sur PC relié en série à un micro:bit dédié, qui émet par radio vers le micro:bit serveur (équipe IoT). Chaque véhicule simulé a son propre `id_radio` et sa propre clé, et ses trames passent par la même chaîne que celles d'un vrai véhicule : elles sont enregistrées ici comme les autres.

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

| Droit | Tables et colonnes |
|---|---|
| `SELECT` | référentiels, `vehicule`, `vehicule_etat_radio`, `pompier`, `incident`, `intervention`, `affectation_vehicule`, `demande_renfort`, `demande_renfort_moyen`, `reservation_vehicule`, `inscription_mission` |
| `INSERT` (colonnes) | `intervention (incident_id, demande_renfort_id, statut, mode, motif, nb_pompiers_proposes, moyens_manquants)` ; `affectation_vehicule (intervention_id, vehicule_id, caserne_id, statut, distance_m, duree_trajet_s, rang_proposition)` |
| `UPDATE` (colonnes) | `incident (statut, gravite_traitee, version)` |

Il n'a **aucun `UPDATE`** sur `intervention` ni sur `affectation_vehicule`, et ne peut écrire ni `valide_par` ni `numero_radio` : les contraintes `ck_intervention_validee` et `ck_affectation_numero` refusent alors toute intervention ou tout véhicule engagé venant de lui. RG06 est donc garantie par la base, pas seulement par le code. Reste une limite : un droit par colonne ne limite pas la **valeur** de `incident.statut` ; un test vérifie que le service n'écrit que `EN_ATTENTE_VALIDATION`.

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
| `incident_a_traiter` | Backend : incident déclaré (UC01), demande de renfort (UC05), gravité modifiée (UC15, H27) | `{"v":1,"incidentId":123,"demandeRenfortId":null}` |
| `proposition_prete` | Service de décision, après écriture de l'intervention `PROPOSEE` | `{"v":1,"interventionId":456}` |

**Relecture toutes les 30 s**, des deux côtés, car une notification émise pendant une coupure est perdue :

- **service de décision** : ce qui reste à calculer (requête ci-dessous) ;
- **backend** : les interventions `PROPOSEE` qui n'ont pas encore d'événement `PROPOSITION_CALCULEE`, pour les journaliser et les pousser au QG.

```sql
-- Incidents sans proposition, et incidents aggravés après leur engagement
SELECT i.id AS incident_id, NULL::bigint AS demande_renfort_id FROM incident i
 WHERE (i.statut = 'SIGNALE'
        OR (i.statut = 'EN_COURS_TRAITEMENT' AND i.gravite > i.gravite_traitee))
   AND NOT EXISTS (SELECT 1 FROM intervention x
                    WHERE x.incident_id = i.id AND x.demande_renfort_id IS NULL AND x.statut = 'PROPOSEE')
UNION ALL
-- Demandes de renfort qui n'ont JAMAIS eu de proposition : une proposition rejetée n'est pas recalculée
SELECT d.incident_id, d.id FROM demande_renfort d
 WHERE d.statut = 'EN_ATTENTE'
   AND NOT EXISTS (SELECT 1 FROM intervention x WHERE x.demande_renfort_id = d.id);
```

Un calcul en double est sans effet grâce aux index de §12.5 (`ON CONFLICT DO NOTHING`).

### 8.10 Données simulées et environnements (revue §2.6)

La simulation ne tourne que sur une base de **démonstration** (profil Spring `demo`), jamais sur une base qui contient des données réelles. Les données de démonstration (comptes simulés, véhicules simulés) sont dans un dossier de migrations à part (`db/demo`), ajouté à `spring.flyway.locations` par le profil `demo`, avec des `INSERT … ON CONFLICT DO NOTHING`. Le script de remise à zéro refuse de s'exécuter hors de ce profil.

### 8.11 Sauvegardes (W15)

`pg_dump` quotidien des bases applicative **et** `keycloak` au même moment (sinon les `sub` peuvent se désaligner à la restauration). Les données de `position_vehicule` et `mesure_capteur` sont exclues du dump quotidien (`--exclude-table-data`) et sauvegardées à part, une fois par semaine.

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
| **Proposition** | `utilisateur.keycloak_sub varchar(255)` UNIQUE. **Comptes humains** : créés par UC13 (§12.11, avec compensation). **Comptes simulés** : déclarés dans l'export du realm avec un identifiant fixe, recopiés par les migrations `db/demo`. **Comptes techniques** (passerelle, simulation) : pas de ligne `utilisateur`, reconnus par leur `azp` et leur rôle. Une requête d'un jeton à rôle `operator`, `simulated_operator`, `administrator` ou `firefighter` dont le `sub` est inconnu → `403` (« compte non provisionné »). Identité rafraîchie depuis le jeton à chaque connexion ; `actif` vérifié à chaque requête. |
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
| **Proposition** | Alertes **par véhicule**, **par vagues** : on alerte en même temps autant de pompiers qu'il manque pour l'équipage minimum (RG09), puis le suivant à chaque refus ou expiration. Ordre : 1) disponibles de la caserne du véhicule, du plus anciennement disponible au plus récent (`statut_modifie_le` ; un refus remet le compteur à zéro, celui qui refuse repasse donc en fin de file) ; 2) autres casernes, de la plus proche à la plus lointaine ; 3) liste épuisée → l'opérateur est prévenu (UC07 2c, `PLUS_DE_POMPIER_DISPONIBLE`) et choisit : **relancer** (`relance_alertes + 1`, `ALERTES_RELANCEES` : ceux qui avaient refusé ou pas répondu peuvent l'être de nouveau), **changer de véhicule** (l'affectation passe `ANNULE`, ses alertes en attente aussi, ses équipiers sont libérés), ou **accepter un équipage réduit** (`EQUIPAGE_REDUIT_ACCEPTE`). Sans relance, un refus vaut pour toute l'intervention. Sélection en `FOR UPDATE SKIP LOCKED` (§12.8). |
| **Écarté** | Le plus proche d'abord (position inconnue) ; tous en même temps ; un par un. |

### P6. Codes capteurs (C29)

| | |
|---|---|
| **Proposition** | Table `code_capteur` paramétrable, chargée avec les 4 codes du SFD. Valeur brute en entier signé sur 2 octets (`smallint`). FK gardée : un code inconnu est créé automatiquement avec `declare = false`, que l'administrateur complète ensuite. |
| **À confirmer** 🤝 | Signe de la valeur dans la trame ; nombre de mesures par trame après l'ajout de l'étiquette d'authentification (C25), sans effet sur le schéma. |

### P7. Ordre des événements entre véhicule et pompiers (retour du jalon, points 1 et 4 ; H24)

| | |
|---|---|
| **Proposition** | À la validation, **deux suivis indépendants** démarrent en même temps : 1) **engagement du véhicule** : l'affectation passe `ENGAGE` et l'ordre de mission part aussitôt par radio ; 2) **mobilisation des pompiers** : les alertes partent (P5). Aucun des deux n'attend l'autre. Le départ (STATUT 1) vient du véhicule : le backend l'enregistre toujours (la radio dit ce qui se passe dans la réalité). S'il arrive alors que l'équipage n'est pas constitué, le backend écrit `EQUIPAGE_INCOMPLET_AU_DEPART` dans le journal et le QG l'affiche en avertissement, sans demander de confirmation : quand la trame arrive, le véhicule est déjà parti. |
| **Pourquoi** | C'est ce que demande le retour : ne pas mélanger les deux. Le terminal du véhicule reçoit son ordre au plus tôt, comme dans une caserne où l'ordre de départ et le bip partent ensemble. Les pompiers rejoignent le véhicule, et RG09 reste visible sans bloquer un message radio qui décrit un fait accompli. Cela tranche aussi l'incohérence H24 du SFD (UC04 étape 5 contre §12.1). |
| **Écarté** | Envoyer l'ordre de mission seulement une fois l'équipage constitué (SFD §12.1) : le véhicule dépend de l'App Pompier, ce qui contredit aussi la priorité POC (P8), et l'ordre peut attendre plusieurs minutes de refus. |
| **Effet sur le schéma** | `affectation_vehicule.equipage_constitue_le` (nouveau) ; `intervention.statut` `MOBILISATION` renommé `ENGAGEE` ; `pompier.statut` `ENGAGE` renommé `MOBILISE` ; `equipier.engage_le` renommé `mobilise_le` ; nouveaux types de journal `EQUIPAGE_CONSTITUE` et `EQUIPAGE_INCOMPLET_AU_DEPART`. Repris dans le SFD v0.9 (§2, §7.2, §7.4 et §12.1). |

### P8. POC sans App Pompier (retour du jalon, point 3)

| | |
|---|---|
| **Proposition** | La mobilisation des pompiers est **désactivable par configuration** (`sdmis.mobilisation-pompiers.active=false` dans `application.yml`, pas en base). Désactivée : aucune alerte n'est envoyée, aucun `equipier` n'est créé, RG09 n'est pas contrôlé, `equipage_constitue_le` reste NULL et le QG affiche « équipage non suivi ». Le parcours d'un incident devient : déclaration → proposition → validation → **ordre de mission** → départ, arrivée, fin par radio → clôture. |
| **Pourquoi** | Grâce à P7, le suivi du véhicule ne dépend pas des pompiers : il suffit de ne pas lancer le second suivi. Aucune table n'est à changer, `alerte` et `equipier` sont déjà facultatives. On active la mobilisation quand l'App Pompier et Firebase sont prêts, sans migration. |
| **Effet sur le schéma** | Aucun. Ordre de développement conseillé des tables : référentiels, `incident`, `intervention`, `affectation_vehicule`, radio et suivi (§8) d'abord ; `pompier`, `alerte`, `equipier`, `jeton_fcm`, `notification_push`, puis les missions planifiées, ensuite. |

---

## 10. Correspondance avec les cas d'usage

### 10.1 Cas d'usage → tables

**É** = écrite, **L** = lue. `evenement_incident`, `evenement_mission` et `cle_idempotence` sont écrites par presque tous les cas d'usage métier ; elles sont indiquées quand elles jouent un rôle particulier.

| UC | Acteur (réel ou simulé) | Tables écrites (É) | Tables lues (L) |
|---|---|---|---|
| UC01 Déclarer un incident | Opérateur QG, **opérateur simulé** (rôle `simulated_operator`) | `incident`, `evenement_incident` ; `NOTIFY incident_a_traiter` | `type_incident`, `utilisateur`, `incident` (doublon proche, 2b) |
| UC02 Superviser | Opérateur QG | — | `incident`, `intervention`, `affectation_vehicule`, `vehicule`, `vehicule_etat_radio`, `vehicule_capteur_courant`, `caserne`, `pompier`, `mission_planifiee`, `demande_renfort` |
| UC03 Valider la proposition | Opérateur QG ; service de décision | `intervention` (`PROPOSEE` → `ENGAGEE`, `numero_radio`), `affectation_vehicule`, `vehicule.statut`, `incident.statut`, `alerte`, `trame_emise`, `notification_push` | `moyen_requis`, `type_vehicule`, `reservation_vehicule`, `inscription_mission`, `vehicule_etat_radio` |
| UC04 Intervention manuelle | Opérateur QG | comme UC03, `mode = 'MANUELLE'` | `vehicule`, `reservation_vehicule` (3b) |
| UC05 Renfort | Pompier, **pompier simulé** ; Opérateur QG | `demande_renfort`, `demande_renfort_moyen` ; `NOTIFY incident_a_traiter` ; `intervention` (`motif = 'RENFORT'`, `demande_renfort_id`) ; `notification_push` (réponse) | `intervention`, `equipier` |
| UC06 Clôturer | Opérateur QG | `incident` (`CLOS` / `ANNULE`) ; à l'annulation, `intervention` et `affectation_vehicule` de la proposition ouverte | `intervention`, `affectation_vehicule`, `compte_rendu`, `evenement_incident` |
| UC07 Accepter une alerte | Pompier, **pompier simulé** | `alerte`, `equipier`, `pompier.statut` | `jeton_fcm`, `intervention`, `incident`, `vehicule`, `caserne` |
| UC08 Disponibilité | Pompier, **pompier simulé** | `pompier.statut` | `inscription_mission`, `alerte`, `equipier` |
| UC09 Départ / arrivée | Équipe véhicule, **véhicule simulé** | `trame_recue`, `affectation_vehicule`, `vehicule.statut`, `intervention.statut`, `vehicule_etat_radio`, `position_vehicule`, `mesure_capteur`, `vehicule_capteur_courant` | `vehicule` (par `id_radio`), affectation active du véhicule |
| UC10 Fin d'intervention | Équipe véhicule, **véhicule simulé** | `trame_recue`, `affectation_vehicule`, `vehicule.statut`, `intervention.statut` (verrou du parent), `incident.statut` (`RESOLU`), `equipier.libere_le`, `pompier.statut` | `affectation_vehicule` |
| UC11 Compte rendu | Pompier, **pompier simulé** | `compte_rendu` | `equipier`, `incident.statut` |
| UC12 Référentiels | Administrateur | `caserne`, `type_vehicule`, `type_incident`, `moyen_requis`, `vehicule` (+ `vehicule_etat_radio`), `code_capteur` | — |
| UC13 Comptes | Administrateur | `utilisateur`, `pompier` (+ Keycloak, avec compensation) | `caserne` |
| UC14 Historique | Opérateur, Administrateur | — | `incident`, `evenement_incident`, `intervention`, `affectation_vehicule` (caserne recopiée), `equipier`, `compte_rendu`, `position_vehicule` |
| UC15 Générer des incidents | Simulation | via UC01 ; évolution : `incident.gravite`, `gravite_traitee` + `evenement_incident` (`GRAVITE_MODIFIEE`) par l'opérateur simulé sur ses incidents (H20) | — |
| UC16 Simuler les véhicules | **Simulateur de camions** : programme sur PC relié en série à un micro:bit dédié (équipe IoT, décision du 11/12) ; ne fait plus partie du module de simulation | via la radio, comme un vrai véhicule (UC09, UC10) | `vehicule.simule` (affichage) |
| UC17 Créer une mission | Opérateur QG | `mission_planifiee`, `reservation_vehicule`, `evenement_mission` | `vehicule`, `reservation_vehicule` |
| UC18 Notifier les volontaires | Opérateur QG | `mission_planifiee`, `notification_push`, `evenement_mission` | `jeton_fcm` |
| UC19 S'inscrire | Pompier, **pompier simulé** | `inscription_mission`, `mission_planifiee`, `evenement_mission` | `mission_planifiee` |
| UC20 Lancer la mission | Opérateur QG (proposé par le système) | `mission_planifiee` (`lancement_propose_le`, `EN_COURS`, `incident_id`), `incident`, `intervention` (`motif = 'MISSION_PLANIFIEE'`), `affectation_vehicule`, `equipier`, `trame_emise` | `reservation_vehicule`, `inscription_mission` |
| UC21 Simuler les pompiers | Simulation | via l'API de l'App Pompier (UC05, UC07, UC08, UC11, UC19) | mêmes lectures qu'un vrai pompier (H21) |

### 10.2 Tables → cas d'usage

| Table | Domaine | Créée / modifiée par | Lue par |
|---|---|---|---|
| `caserne`, `type_vehicule`, `type_incident`, `moyen_requis`, `code_capteur` | Référentiels | UC12 (`code_capteur` aussi par la télémétrie) | UC01 à UC04, UC07, UC09, UC17, service de décision |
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

La simulation n'écrit jamais directement en base (CDC §3.1) et ne tourne que sur une base de démonstration (§8.10). Depuis le 11/12, le **module de simulation** (Java) joue les incidents, les opérateurs simulés et les pompiers simulés, tous par l'API ; les **véhicules simulés** sont sur un micro:bit dédié, côté radio. Ni l'un ni l'autre ne fait plus que les systèmes réels : ils les imitent, avec les mêmes droits et les mêmes canaux.

| Simulation | Trace en base | Comment la reconnaître |
|---|---|---|
| Opérateurs simulés (UC15 → UC01) | `incident`, `evenement_incident` | `declare_par` / `auteur_id` → `utilisateur.type_compte = 'OPERATEUR_SIMULE'` |
| Incidents transmis à l'opérateur humain (UC15, 2e mode) | `incident` saisi par un compte `HUMAIN` | **Indiscernable** d'un vrai appel : c'est pourquoi la simulation ne tourne que sur une base de démonstration |
| Véhicules simulés (UC16, simulateur de camions) | `position_vehicule`, `mesure_capteur`, `trame_recue`, `affectation_vehicule`… | `vehicule.simule = true` ; leurs trames sont identiques à celles d'un vrai véhicule |
| Pompiers simulés (UC21) | `alerte`, `equipier`, `inscription_mission`, `compte_rendu`, `demande_renfort` | `utilisateur.type_compte = 'POMPIER_SIMULE'` |

---

## 11. Hypothèses de modélisation et points à valider

| # | Hypothèse | Statut |
|---|---|---|
| H8 | « Événement planifié » est un `type_incident` avec `systeme = true`, créé par migration, non modifiable (code radio compris). | À valider |
| H9 | « Réservé » **n'est pas stocké** : il se déduit du créneau de la mission (§12.13). La version 0.4 le stockait pour l'affichage et le blocage d'UC08, avec une tâche planifiée ; le service de décision ne s'y fiait déjà pas. | Revu (v0.5) |
| H10 | `numero_radio` distinct de `id`, attribué à la validation par une séquence qui reboucle ; l'intervention d'une trame est retrouvée par le véhicule. | Corrigé (v0.3) |
| H11 | 🤝 Les renvois au bout de 2 s sont faits par la passerelle ; le backend suit le résultat final (`echeance_le` ≈ 15 s). Numéros de séquence en `bigint` en attendant C26. | À valider avec l'équipe Mobile |
| H12 | Un code capteur inconnu est créé automatiquement (`declare = false`) ; la FK est gardée. | Corrigé (v0.3) |
| H13 | `en_service` (administrateur) séparé du statut opérationnel ; `INDISPONIBLE` = code radio 5 seulement. | Corrigé (v0.3) |
| H15 | Un renfort accepté est une **nouvelle intervention** (`motif = 'RENFORT'`) sur le même incident. | À valider |
| H16 | Comptes simulés dans `utilisateur` (`type_compte`), véhicules simulés `simule = true`, simulation sur base de démonstration seulement. | À valider |
| H17 | Table `notification_push` ajoutée. | Ajouté (v0.3), facultatif |
| H18 | `position_vehicule` et `mesure_capteur` sont des tables classiques, comme décidé en W9 ; positions en intervention gardées, le reste purgé chaque jour au-delà de 7 jours. | Revu (v0.5) |
| H19 | Longueurs de texte arbitraires (2 000, 500). | À valider |
| H20 | Un **opérateur simulé** (rôle Keycloak `simulated_operator`) peut déclarer un incident et modifier la gravité des incidents qu'il a déclarés, sauf s'ils sont clos ou annulés. Effet d'un changement de gravité : H27. | SFD corrigé (v0.9, UC13 2a) |
| H21 | Les **pompiers simulés n'ont pas de jeton FCM**. La simulation interroge l'API de l'App Pompier (`GET /api/v1/moi/alertes?statut=ENVOYEE`, `GET /api/v1/missions?statut=OUVERTE`) toutes les 5 s environ. Le client « mot de passe direct » de la simulation est désactivé dans le realm de production. | À valider |
| H22 | La durée estimée dépend du type seulement, pas de la gravité. | À valider, peut attendre |
| H23 | 🤝 ID radio non attribuable : `0` (serveur). L'exclusion de `65535` pour la simulation **n'est plus utile** depuis que les véhicules simulés sont sur un micro:bit dédié avec leurs propres ID ; `id_radio` peut revenir à `1..65535`. | Revu (v0.4), à valider avec l'équipe Radio |
| H24 | Incohérence du SFD sur le moment de l'ORDRE DE MISSION (UC04 étape 5 contre RG09 et §12.1). | Réponse proposée par P7 (v0.4) : à la validation, en parallèle des alertes. SFD corrigé (v0.9, §12.1 et RG09) |
| H25 | Les véhicules simulés du micro:bit dédié sont déclarés dans `vehicule` comme des véhicules réels (`simule = true` pour l'affichage seulement) ; leurs clés sont dérivées de la clé principale comme celles des vrais véhicules, sur les micro:bit. | Nouveau (v0.4), à valider avec l'équipe Radio |
| H26 | Les noms de P7 (`ENGAGEE`, `MOBILISE`) sont repris dans le SFD v0.9 ; ils le seront dans le code partagé (énumérations) et l'App QG. | SFD aligné (v0.5) |
| H27 | Un changement de gravité avant l'engagement annule la proposition ouverte et la recalcule ; une hausse après l'engagement donne une proposition complémentaire (`motif = 'AGGRAVATION'`). | Nouveau (v0.5), à valider |
| H28 | Un incident dont **toutes** les interventions ont été annulées ou interrompues, sans qu'aucune n'ait abouti, revient `EN_ATTENTE_VALIDATION` : l'opérateur engage d'autres moyens ou annule l'incident. | Nouveau (v0.5), à valider |
| H29 | 🤝 L'heure d'une trame est corrigée par `recueLe` au-delà d'une minute d'écart ; l'horloge du PC passerelle est synchronisée. | Nouveau (v0.5), à valider avec l'équipe Mobile |
| H30 | Après la panne d'un véhicule, le remplaçant est choisi par l'opérateur (UC04) parmi les véhicules disponibles du même type, du plus proche au plus loin ; pas de calcul automatique. | Nouveau (v0.5), à valider |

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

### 12.6 Transitions qui dépendent des lignes sœurs (UC06, UC09, UC10)

Ordre des verrous, le même pour tous : véhicules (par `vehicule_id` croissant), intervention, incident, pompiers.

```sql
-- Traitement d'une trame STATUT 3 « fin » ; :t est l'heure retenue (§8.5)
SELECT 1 FROM vehicule_etat_radio WHERE vehicule_id = :vehiculeId FOR UPDATE;  -- 1. trames du véhicule en série
SELECT 1 FROM intervention WHERE id = :interventionId FOR UPDATE;              -- 2. véhicules de l'intervention en série

UPDATE affectation_vehicule
   SET statut = 'RETOUR', fin_le = :t, derniere_trame_le = :t
 WHERE id = :affectationId
   AND statut IN ('ENGAGE', 'EN_ROUTE', 'SUR_PLACE')           -- jamais en arrière
   AND (derniere_trame_le IS NULL OR derniere_trame_le <= :t); -- trame plus ancienne ignorée
-- « <= » : deux statuts peuvent porter la même seconde ; la progression suffit à les ordonner.
UPDATE vehicule SET statut = 'RETOUR', version = version + 1 WHERE id = :vehiculeId;
-- puis réévaluation de l'intervention et de l'incident, ci-dessous.
```

**Réévaluation**, par une méthode unique appelée après **chaque** fin, annulation ou panne, et après chaque rejet de proposition ou refus de renfort. L'oublier à un seul endroit laisse un incident ouvert pour toujours.

```sql
-- Intervention : plus aucun véhicule au travail → TERMINEE si l'un d'eux a fini, sinon ANNULEE
UPDATE intervention i
   SET statut     = CASE WHEN f.finie THEN 'TERMINEE' ELSE 'ANNULEE' END,
       termine_le = CASE WHEN f.finie THEN :t::timestamptz END,
       annule_le  = CASE WHEN f.finie THEN NULL ELSE :t::timestamptz END,
       version    = i.version + 1
  FROM (SELECT EXISTS (SELECT 1 FROM affectation_vehicule
                        WHERE intervention_id = :interventionId AND fin_le IS NOT NULL) AS finie) f
 WHERE i.id = :interventionId
   AND i.statut IN ('ENGAGEE', 'EN_COURS', 'SUR_PLACE')
   AND NOT EXISTS (SELECT 1 FROM affectation_vehicule
                    WHERE intervention_id = :interventionId
                      AND statut IN ('ENGAGE', 'EN_ROUTE', 'SUR_PLACE'));

-- Incident : rien en cours, rien à valider, aucun renfort ni aggravation en attente
SELECT 1 FROM incident WHERE id = :incidentId FOR UPDATE;                      -- 3. incident
UPDATE incident i
   SET statut  = CASE WHEN EXISTS (SELECT 1 FROM intervention
                                    WHERE incident_id = i.id AND statut = 'TERMINEE')
                      THEN 'RESOLU' ELSE 'EN_ATTENTE_VALIDATION' END,          -- H28
       version = version + 1
 WHERE i.id = :incidentId AND i.statut = 'EN_COURS_TRAITEMENT'
   AND i.gravite <= i.gravite_traitee
   AND NOT EXISTS (SELECT 1 FROM intervention
                    WHERE incident_id = i.id
                      AND statut IN ('PROPOSEE', 'ENGAGEE', 'EN_COURS', 'SUR_PLACE'))
   AND NOT EXISTS (SELECT 1 FROM demande_renfort
                    WHERE incident_id = i.id AND statut = 'EN_ATTENTE');
```

Une intervention **sans véhicule** (mission planifiée, RG16) n'a pas de trame de fin : l'opérateur la termine lui-même, puis l'incident est réévalué.

**Annulation d'une intervention par l'opérateur** (`ENGAGEE` ou `EN_COURS`), avec les mêmes verrous, pris **avant** de numéroter la trame ANNULATION :

| Véhicule | Affectation | Véhicule | Équipiers |
|---|---|---|---|
| Pas encore parti (`ENGAGE`) | `ANNULE` | `DISPONIBLE` | Libérés aussitôt, alertes en attente `ANNULEE` |
| Déjà parti (`EN_ROUTE`) | `RETOUR`, sans `fin_le` | `RETOUR`, puis `DISPONIBLE` à la trame STATUT 4 | Libérés au retour en caserne |

Le véhicule en route garde ainsi une affectation active : la trame « disponible en caserne » s'y rattache, et il ne peut pas être engagé ailleurs entre-temps.

**Panne en intervention** (STATUT 5) : l'affectation passe `INTERROMPU`, le véhicule `INDISPONIBLE`, les alertes en attente `ANNULEE` ; les équipiers sont libérés, donc de nouveau alertables ; le journal reçoit `VEHICULE_EN_PANNE` et le QG est prévenu pour choisir un remplaçant (H30). L'intervention est ensuite réévaluée.

### 12.7 Numéro radio d'intervention

```sql
CREATE SEQUENCE seq_numero_radio MINVALUE 1 MAXVALUE 65535 CYCLE;

-- À la validation (UC03, UC04, UC20) :
-- après le verrou des vehicule_etat_radio concernés (§12.6)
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
SELECT p.utilisateur_id
  FROM pompier p
  JOIN caserne c ON c.id = p.caserne_id
 WHERE p.actif AND p.statut = 'DISPONIBLE'
   AND NOT EXISTS (SELECT 1 FROM alerte a
                    WHERE a.pompier_id = p.utilisateur_id
                      AND ((a.affectation_vehicule_id = :affectationId AND a.relance = :relance)
                           -- sans relance, un refus vaut pour toute l'intervention
                           OR (:relance = 0 AND a.intervention_id = :interventionId
                               AND a.statut IN ('REFUSEE', 'EXPIREE'))))
   AND NOT EXISTS (SELECT 1 FROM inscription_mission i
                    WHERE i.pompier_id = p.utilisateur_id AND i.statut IN ('INSCRIT','VALIDEE')
                      AND i.creneau && tstzrange(now(), now() + :duree))
 -- La caserne du véhicule est à distance 0 : elle passe en premier.
 ORDER BY ST_Distance(c.position, (SELECT position FROM caserne WHERE id = :caserneVehicule)),
          p.statut_modifie_le
 LIMIT :nbManquants
 FOR UPDATE OF p SKIP LOCKED;
-- puis, même transaction : pompier.statut = 'ALERTE' et INSERT INTO alerte.

-- Réponse du pompier :
UPDATE alerte SET statut = 'ACCEPTEE', repondue_le = now()
 WHERE id = :alerteId AND pompier_id = :moi
   AND statut = 'ENVOYEE' AND expire_le > now();
-- 0 ligne → 409 « alerte expirée ou déjà traitée ».
```

### 12.9 Tables de suivi et purge

```sql
CREATE TABLE position_vehicule (
  vehicule_id     bigint      NOT NULL REFERENCES vehicule(id),
  horodatage      timestamptz NOT NULL,
  recue_le        timestamptz NOT NULL DEFAULT now(),
  position        geography(Point,4326) NOT NULL,
  vitesse_kmh     smallint CHECK (vitesse_kmh BETWEEN 0 AND 255),
  cap_deg         smallint CHECK (cap_deg BETWEEN 0 AND 359),
  en_intervention boolean     NOT NULL,
  CONSTRAINT pk_position_vehicule PRIMARY KEY (vehicule_id, horodatage)
);
CREATE INDEX ix_position_vehicule_purge ON position_vehicule (horodatage) WHERE NOT en_intervention;

CREATE TABLE mesure_capteur (
  vehicule_id  bigint      NOT NULL REFERENCES vehicule(id),
  code_capteur smallint    NOT NULL REFERENCES code_capteur(code),
  horodatage   timestamptz NOT NULL,
  valeur_brute smallint    NOT NULL,
  CONSTRAINT pk_mesure_capteur PRIMARY KEY (vehicule_id, code_capteur, horodatage)
);
CREATE INDEX ix_mesure_capteur_horodatage ON mesure_capteur (horodatage);

-- Purge quotidienne (tâche planifiée du backend) :
DELETE FROM position_vehicule WHERE NOT en_intervention AND horodatage < now() - interval '7 days';
DELETE FROM mesure_capteur    WHERE horodatage < now() - interval '7 days';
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

`keycloak_sub` est obligatoire : le compte Keycloak est donc créé **avant** l'insertion en base.

1. Vérifier en base que l'`identifiant` est libre et que la caserne existe.
2. Chercher le compte Keycloak par `username` : s'il existe sans ligne `utilisateur` (tentative précédente interrompue), reprendre son `sub` et réappliquer le rôle demandé ; sinon, le créer (API d'administration) et récupérer son `sub`.
3. Insérer `utilisateur` (et `pompier`) avec ce `sub`, dans une seule transaction.
4. Si cette transaction échoue, supprimer le compte Keycloak créé à l'étape 2 (compensation) et renvoyer l'erreur.

Si le backend s'arrête entre les étapes 2 et 3, le compte existe dans Keycloak seulement : il ne donne accès à rien (`403`, P3), et une nouvelle tentative le reprend à l'étape 2.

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

### 12.13 « Réservé » : un état déduit (RG18, UC08)

```sql
-- Véhicule réservé en ce moment (affichage QG)
SELECT EXISTS (SELECT 1 FROM reservation_vehicule r
                WHERE r.vehicule_id = :vehiculeId AND r.active AND r.creneau @> now());

-- Pompier retenu par une mission en ce moment (affichage, et refus d'un changement de disponibilité, UC08 2a)
SELECT EXISTS (SELECT 1 FROM inscription_mission i
                WHERE i.pompier_id = :pompierId AND i.statut IN ('INSCRIT', 'VALIDEE') AND i.creneau @> now());
```

L'API renvoie ce résultat dans un champ `reserve`, à côté du `statut` ; le QG affiche « Réservé » quand il est vrai et que le statut est `DISPONIBLE` (ou `INDISPONIBLE` pour un pompier). Pour **proposer** une ressource, on n'utilise pas cette requête mais celle de P4, qui tient aussi compte des créneaux à venir.
