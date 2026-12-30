# Spécifications Fonctionnelles Détaillées (SFD) — premier jet

**Projet :** Système de gestion et de suivi des incidents pour le SDMIS de Lyon (4IRC – Projet scientifique)
**Version :** 0.11, 30/12/2026 (UC13 : mot de passe oublié)
**Version 0.10 :** 28/12/2026 (diagramme de cas d'usage complet, avec tous les acteurs ; acteur du renfort et droits de l'opérateur simulé alignés sur les fiches)
**Version 0.9 :** 22/12/2026 (cycles de vie sans impasse : annulation en route, panne, renfort et aggravation en attente, mission non lancée ; « Réservé » n'est plus un état ; ordre de mission et alertes en parallèle ; glossaire unique, un seul nom par élément ; trames alignées sur le paquet de 40 octets)
**Version 0.8 :** 11/12/2026 (simulation des véhicules sortie du module de simulation : simulateur de camions relié en série à un micro:bit dédié, décision du 11/12 avec les enseignants)
**Version 0.7 :** 10/12/2026 (un diagramme de cas d'usage par acteur, simulation des pompiers, opérateurs simulés, chiffrement radio sur les micro:bit)
**Version précédente :** 0.3 – 10/11/2026 (décisions d'équipe + CDC mis à jour le 10/11 à 11:45), conservée dans `SFD-premier-jet-v0.3.md`
**Statut :** premier jet (séance 2-3), à compléter pour la version finale (séance 4-5)

> Les schémas sont écrits en Mermaid : ils s'affichent directement sur GitLab, GitHub, dans VS Code (extension *Markdown Preview Mermaid*) ou sur mermaid.live.

---

## Sommaire

1. Objet et périmètre
2. Glossaire
3. Acteurs
4. Diagramme de contexte
5. Cas d'usage
6. Fiches détaillées des cas d'usage
7. Cycles de vie (incident, intervention, véhicule, pompier, mission planifiée)
8. Règles de gestion
9. Référentiels (types d'incidents, types de véhicules)
10. Échanges terrain (radio et HTTPS)
11. Simulation
12. Scénarios de bout en bout
13. Exigences non fonctionnelles
14. Décisions prises

---

## 1. Objet et périmètre

Ce document décrit **ce que fait le système**, du point de vue de ses utilisateurs. Les choix techniques (langages, protocoles, BDD, sécurité détaillée) relèvent des Spécifications Techniques Générales (STG).

Le système doit permettre :

- le **suivi en temps réel** des incidents, des interventions et des ressources (véhicules et personnel) sur une carte ;
- une **coordination optimisée** des équipes, grâce à une proposition automatique d'affectation des ressources, validée par un opérateur ;
- la **remontée d'informations du terrain** sur deux canaux séparés par application : l'**App Terrain** du véhicule est **100 % radio** (micro:bit) pour le suivi (positions GPS, capteurs, télémétrie) et les statuts du véhicule ; l'**App Pompier**, sur le téléphone personnel du pompier, est **100 % 4G en HTTPS** pour les interactions humaines (alerte, acceptation, renfort, compte rendu, inscriptions, guidage) ;
- la **planification de missions** à l'avance (mobilisation pour un événement), pourvues par des **pompiers volontaires** qui s'inscrivent eux-mêmes ;
- la **simulation** de tous les éléments extérieurs au système (incidents, opérateurs supplémentaires, véhicules, pompiers) pour tester et démontrer son fonctionnement.

Le système se compose de quatre applications :

| Application | Utilisateurs | Rôle |
|---|---|---|
| **App QG** (web) | Opérateurs, administrateur | Supervision sur carte, déclaration d'incidents, validation des interventions |
| **App Pompier** (téléphone personnel, anciennement App Astreinte) | Pompiers (d'astreinte ou non) | 100 % 4G / HTTPS : alertes et acceptation, disponibilité, demande de renfort, compte rendu, bouton « Y aller » (Maps / Waze), consultation des missions planifiées et inscription volontaire |
| **App Terrain** (terminal embarqué) | Équipe du véhicule | 100 % radio, sans 4G : réception de l'ordre de mission, statuts du véhicule (en route, sur place, fin, disponible), envoi du suivi GPS et capteurs |
| **Simulation** | Testeurs | Génère et fait évoluer les incidents, joue des opérateurs supplémentaires et simule les pompiers (App Pompier) |
| **Simulateur de camions** | Testeurs | Programme sur PC relié en série à un micro:bit dédié : simule plusieurs véhicules à la fois, qui émettent par la radio comme de vrais véhicules |

**Hors périmètre :** le fonctionnement de l'**App Pompier sans couverture 4G**. Sans réseau mobile, ses interactions ne passent pas et aucun mode dégradé n'est prévu. L'App Terrain, elle, ne dépend pas de la 4G : le suivi et les statuts du véhicule continuent de passer par radio.

---

## 2. Glossaire

**Référence unique du vocabulaire**, pour les documents, le code et les interfaces : un élément porte un seul nom, et un nom ne désigne qu'un élément. Les autres documents renvoient ici sans redéfinir ces termes.

**Règle :** *engager* ne s'emploie que pour un **véhicule** (et, par extension, pour son intervention), *mobiliser* que pour un **pompier**, *réserver* que pour une **mission planifiée**.

| Terme | Définition | Nom dans la base et le code |
|---|---|---|
| **Incident** | Événement nécessitant une intervention des secours (incendie, secours à personne, accident…). Il a un type, une position, une gravité et une date de survenance. | `incident` |
| **Intervention** | Réponse organisée à un incident : ensemble des véhicules et des pompiers envoyés. Un incident peut donner lieu à plusieurs interventions (renforts). | `intervention` |
| **Proposition** | Intervention calculée par le service de décision, pas encore validée par l'opérateur. | `intervention.status = 'PROPOSED'` |
| **Validation** | Décision de l'opérateur qui transforme une proposition en intervention **Engagée** (RG06). Elle déclenche, en parallèle, l'engagement des véhicules et la mobilisation des pompiers. | `intervention.validated_at`, `validated_by` |
| **Moyens requis** | Nombre de véhicules de chaque type demandés par un type d'incident, selon la gravité (§9.2). | `required_resource` |
| **Ressource** | Véhicule ou pompier pouvant intervenir. | |
| **Véhicule** | Tout engin suivi par le système, réel ou simulé. On n'écrit pas « camion », sauf dans le nom propre « simulateur de camions ». | `vehicle` |
| **Affectation** | Lien entre **un véhicule** et **une intervention**, de la proposition jusqu'au retour en caserne. Jamais employé pour un pompier. | `vehicle_assignment` |
| **Engagement** | Le véhicule est retenu par une intervention validée, et n'est plus proposable ailleurs jusqu'à son retour en caserne. | `vehicle_assignment.status`, `vehicle.status` |
| **Ordre de mission** | Message radio envoyé au terminal du véhicule engagé (trame ORDRE DE MISSION, `0x10`). Il ne dit rien des pompiers. | `vehicle_assignment.mission_order_acknowledged_at` |
| **Départ, arrivée, fin, retour** | Étapes du véhicule, signalées par l'App Terrain (trame STATUT, codes 1 à 4). | `departed_at`, `arrived_at`, `work_completed_at`, `returned_at` |
| **Mobilisation** | Recherche de l'équipage d'un véhicule engagé : alertes, réponses, jusqu'à l'équipage constitué. Ce n'est pas un statut de l'intervention. | `alert`, `crew_member` |
| **Alerte** | Notification envoyée à **un** pompier disponible pour **un** véhicule engagé. Il accepte, refuse, ou ne répond pas en 2 minutes (RG08). | `alert` |
| **Équipier** | Pompier mobilisé : il a accepté une alerte, ou il était inscrit à la mission planifiée lancée. | `crew_member`, `firefighter.status = 'MOBILIZED'` |
| **Équipage** | Ensemble des équipiers d'un véhicule. Il est **constitué** quand il atteint l'équipage minimum du type de véhicule (RG09). L'acteur « équipe véhicule » est cet équipage, à bord. | `vehicle_assignment.crew_complete_at` |
| **Renfort** | Intervention supplémentaire sur un incident qui en a déjà une, demandée par le terrain ou décidée par l'opérateur. | `reinforcement_request`, `reason = 'REINFORCEMENT'` |
| **ID radio** | Numéro du véhicule dans les trames (2 octets). À ne pas confondre avec sa clé en base. | `vehicle.radio_id` |
| **Numéro radio d'intervention** | Numéro de l'intervention dans les trames (2 octets), attribué à la validation et **réutilisé en boucle**. À ne pas confondre avec `intervention.id`. | `intervention.radio_number` |
| **Astreinte** | État d'un pompier qui s'est déclaré disponible et peut recevoir des alertes (pas de gestion de planning). | `firefighter.status = 'AVAILABLE'` |
| **Caserne** | Lieu de rattachement des véhicules et des pompiers. | `station` |
| **Interaction** | Action d'un pompier sur son téléphone (accepter une alerte, demander un renfort, compte rendu, s'inscrire, « Y aller »). Transmise en **HTTPS** sur 4G par l'App Pompier. | |
| **Suivi** | Données du véhicule : remontées automatiques (position GPS, capteurs, télémétrie) et statuts du véhicule. Transmises par **radio** par l'App Terrain. | `vehicle_position`, `sensor_measurement` |
| **Mission planifiée** | Présence prévue à l'avance par l'opérateur sur un créneau futur (ex. : concert, manifestation sportive), avec un lieu, un nombre de pompiers voulus et éventuellement des véhicules. Le jour J, elle devient une intervention. | `planned_mission` |
| **Créneau** | Période entre la date et l'heure de début et de fin d'une mission planifiée. | `time_slot` |
| **Réservation** | Véhicule retenu pour une mission planifiée, sur son créneau. « Réservé » n'est pas un statut : il se déduit du créneau. | `vehicle_reservation` |
| **Volontaire** | Pompier, d'astreinte ou non, qui s'inscrit de lui-même à une mission planifiée. | |
| **Inscription** | Lien entre un volontaire et une mission planifiée. | `mission_registration` |
| **Pool d'urgence** | Ensemble des ressources proposables pour une urgence. Celles d'une mission planifiée en sont retirées sur son créneau. | |
| **Clôture** | Fin administrative d'un incident résolu, par l'opérateur. | `incident.status = 'CLOSED'` |

---

## 3. Acteurs

| Acteur | Type | Description | Application |
|---|---|---|---|
| **Opérateur QG** | Humain, principal | Supervise la carte, déclare les incidents, valide ou ajuste les interventions proposées. | App QG |
| **Pompier d'astreinte** | Humain, principal | Reçoit les alertes, les accepte ou les refuse, rejoint son véhicule. | App Pompier |
| **Pompier volontaire** | Humain, principal | Pompier (d'astreinte ou non) qui consulte les missions planifiées et s'y inscrit. | App Pompier |
| **Équipe véhicule** | Humain, principal | Signale le départ, l'arrivée et la fin d'intervention sur le terminal du véhicule (radio). Demande des renforts et envoie le compte rendu depuis l'App Pompier (HTTPS). | App Terrain, App Pompier |
| **Administrateur** | Humain, secondaire | Gère les référentiels (casernes, véhicules, types d'incidents) et les comptes. | App QG |
| **Simulation** | Système, externe | Joue le monde extérieur : crée et fait évoluer les incidents, en déclare une partie comme des **opérateurs simulés** et transmet les autres à l'opérateur humain, fait agir les **pompiers simulés**. | — |
| **Simulateur de camions** | Système, externe | Programme sur PC relié en **série** à un micro:bit dédié (le troisième, en plus du micro:bit embarqué et du micro:bit serveur). Il simule **plusieurs véhicules** à la fois : positions, trajets, ordres de mission reçus et acquittés, statuts. Ses trames suivent la même chaîne que celles d'un vrai véhicule (chiffrement, micro:bit serveur, passerelle, backend). | — |
| **Boîtier GPS** | Système, externe | Relié à l'App Terrain, il lui fournit la position du véhicule. L'App Terrain la transmet périodiquement par radio via le micro:bit embarqué, avec les données des capteurs. | App Terrain |

---

## 4. Diagramme de contexte

```mermaid
flowchart LR
    OP(["👤 Opérateur QG"])
    ADM(["👤 Administrateur"])
    PA(["👤 Pompier d'astreinte / volontaire<br/>(App Pompier)"])
    EQ(["👤 Équipe véhicule<br/>(App Terrain)"])
    SIM[["⚙️ Simulation"]]
    GPS[["📡 Boîtier GPS / capteurs"]]

    SYS["Système de gestion<br/>et suivi des incidents"]

    OP -- "déclare, supervise, valide, planifie des missions" --> SYS
    SYS -- "carte temps réel, propositions" --> OP
    ADM -- "référentiels, comptes" --> SYS
    SYS -- "alertes, notifications de missions planifiées, réponses aux renforts (HTTPS)" --> PA
    PA -- "acceptation / refus, inscriptions (HTTPS)" --> SYS
    GPS -- "position, capteurs" --> EQ
    PA -- "renfort, compte rendu (HTTPS)" --> SYS
    EQ -. "statuts véhicule, positions GPS, capteurs (radio via micro:bit)" .-> SYS
    SYS -. "ordre de mission, accusés (radio)" .-> EQ
    SIM -- "transmet des incidents à saisir (comme un appel au 18)" --> OP
    SIM -- "déclare des incidents (opérateurs simulés, API)" --> SYS
    SIM -- "actions des pompiers simulés (API de l'App Pompier)" --> SYS
    SIM -. "statuts et positions des véhicules simulés (radio)" .-> SYS
```

---

## 5. Cas d'usage

### 5.1 Diagrammes de cas d'usage

Une vue d'ensemble avec tous les acteurs, puis un diagramme par acteur. La liste complète est au §5.2.

#### Vue d'ensemble : tous les acteurs

```mermaid
flowchart LR
    OP(["👤 Opérateur QG"])
    ADM(["👤 Administrateur"])

    subgraph S["Système de gestion et suivi des incidents"]
        direction TB
        subgraph INC["Incidents et interventions"]
            UC01(["UC01 Déclarer un incident"])
            UC02(["UC02 Superviser sur la carte"])
            UC03(["UC03 Valider / ajuster la proposition"])
            UC04(["UC04 Déclencher une intervention manuellement"])
            UC06(["UC06 Clôturer un incident"])
            UC05(["UC05 Demander un renfort"])
            UC07(["UC07 Recevoir et accepter une alerte"])
            UC08(["UC08 Se déclarer disponible / indisponible"])
            UC11(["UC11 Transmettre un compte rendu"])
            UC09(["UC09 Signaler le départ / l'arrivée"])
            UC10(["UC10 Signaler la fin d'intervention"])
        end
        subgraph MIS["Missions planifiées"]
            UC17(["UC17 Créer une mission planifiée"])
            UC18(["UC18 Notifier les pompiers volontaires"])
            UC20(["UC20 Lancer la mission le jour J"])
            UC19(["UC19 S'inscrire à une mission planifiée"])
        end
        subgraph GES["Administration et historique"]
            UC14(["UC14 Consulter l'historique"])
            UC12(["UC12 Gérer les référentiels"])
            UC13(["UC13 Gérer les comptes"])
        end
    end

    PA(["👤 Pompier d'astreinte"])
    PV(["👤 Pompier volontaire"])
    EQ(["👤 Équipe véhicule"])
    GPS[["📡 Boîtier GPS / capteurs"]]

    subgraph SM["Monde simulé, hors du système"]
        direction TB
        UC15(["UC15 Générer et faire évoluer des incidents"])
        UC21(["UC21 Simuler les pompiers"])
        UC16(["UC16 Simuler les véhicules"])
    end
    SIM[["⚙️ Simulation"]]
    SIMC[["⚙️ Simulateur de camions"]]

    OP --- UC01 & UC02 & UC03 & UC04 & UC05 & UC06
    OP --- UC17 & UC18 & UC20
    OP --- UC14
    ADM --- UC14 & UC12 & UC13
    UC05 & UC07 & UC08 & UC11 --- PA
    UC19 --- PV
    UC09 & UC10 --- EQ
    UC02 --- GPS
    UC15 & UC21 --- SIM
    UC16 --- SIMC
    UC01 -. "opérateurs simulés" .- UC15
    PA & PV -. "joué par" .- UC21
    EQ & GPS -. "joué par" .- UC16
```

- **Trait plein** : l'acteur participe au cas d'usage. **Pointillés** : la simulation joue cet acteur, par les mêmes cas d'usage et les mêmes interfaces que lui (§5.1.5).
- UC15 déclare une partie des incidents avec des opérateurs simulés et transmet les autres à l'opérateur humain, qui les saisit (UC01).

#### 5.1.1 Opérateur QG (App QG)

```mermaid
flowchart LR
    OP(["👤 Opérateur QG"])
    subgraph S["Système de gestion et suivi des incidents"]
        direction TB
        UC01(["UC01 Déclarer un incident"])
        UC02(["UC02 Superviser sur la carte"])
        UC03(["UC03 Valider / ajuster la proposition"])
        UC04(["UC04 Déclencher une intervention manuellement"])
        UC05(["UC05 Décider d'un renfort"])
        UC06(["UC06 Clôturer un incident"])
        UC14(["UC14 Consulter l'historique"])
        UC17(["UC17 Créer une mission planifiée"])
        UC18(["UC18 Notifier les pompiers volontaires"])
        UC20(["UC20 Lancer la mission le jour J"])
    end
    OP --- UC01 & UC02 & UC03 & UC04 & UC05 & UC06 & UC14 & UC17 & UC18 & UC20
```

#### 5.1.2 Administrateur (App QG)

```mermaid
flowchart LR
    ADM(["👤 Administrateur"])
    subgraph S["Système de gestion et suivi des incidents"]
        direction TB
        UC12(["UC12 Gérer les référentiels"])
        UC13(["UC13 Gérer les comptes"])
        UC14(["UC14 Consulter l'historique"])
    end
    ADM --- UC12 & UC13 & UC14
```

#### 5.1.3 Pompier (App Pompier, téléphone personnel, HTTPS)

```mermaid
flowchart LR
    PA(["👤 Pompier d'astreinte / volontaire"])
    subgraph S["Système de gestion et suivi des incidents"]
        direction TB
        UC07(["UC07 Recevoir et accepter une alerte"])
        UC08(["UC08 Se déclarer disponible / indisponible"])
        UC05(["UC05 Demander un renfort"])
        UC11(["UC11 Transmettre un compte rendu"])
        UC19(["UC19 S'inscrire à une mission planifiée"])
    end
    PA --- UC07 & UC08 & UC05 & UC11 & UC19
```

#### 5.1.4 Équipe véhicule (App Terrain, radio)

```mermaid
flowchart LR
    EQ(["👤 Équipe véhicule"])
    subgraph S["Système de gestion et suivi des incidents"]
        direction TB
        UC09(["UC09 Signaler le départ / l'arrivée"])
        UC10(["UC10 Signaler la fin d'intervention"])
    end
    EQ --- UC09 & UC10
```

#### 5.1.5 Simulation

La simulation n'a pas de cas d'usage « à elle » dans le système : elle **joue les autres acteurs** en passant par leurs cas d'usage normaux (CDC §3.1). Ce diagramme montre ce qu'elle joue.

```mermaid
flowchart LR
    SIM[["⚙️ Simulation"]]
    subgraph SM["Simulation"]
        direction TB
        UC15(["UC15 Générer et faire évoluer des incidents"])
        UC16(["UC16 Simuler les véhicules"])
        UC21(["UC21 Simuler les pompiers"])
    end
    subgraph S["Système de gestion et suivi des incidents"]
        direction TB
        UC01(["UC01 Déclarer un incident<br/>(opérateurs simulés)"])
        UC07(["UC07 Accepter une alerte"])
        UC08(["UC08 Disponibilité"])
        UC09(["UC09 Départ / arrivée"])
        UC10(["UC10 Fin d'intervention"])
        UC05(["UC05 Demander un renfort"])
        UC11(["UC11 Compte rendu"])
        UC19(["UC19 S'inscrire à une mission"])
    end
    OP(["👤 Opérateur QG humain"])
    SIM --- UC15 & UC21
    UC15 -- "une partie déclarée en direct" --> UC01
    UC15 -- "le reste transmis à saisir" --> OP
    SIMC[["⚙️ Simulateur de camions<br/>(série → micro:bit dédié)"]]
    SIMC --- UC16
    UC16 -- "radio" --> UC09 & UC10
    UC21 -- "API App Pompier" --> UC07 & UC08 & UC05 & UC11 & UC19
```

### 5.2 Liste des cas d'usage

| ID | Cas d'usage | Acteur principal | Priorité | Réf. CDC |
|---|---|---|---|---|
| UC01 | Déclarer un incident | Opérateur QG | Must | §2.1.2, §3.1 |
| UC02 | Superviser incidents, interventions et ressources sur la carte | Opérateur QG | Must | §2.1.1 |
| UC03 | Valider ou ajuster la proposition | Opérateur QG | Must | §2.1.2 |
| UC04 | Déclencher une intervention et affecter des ressources manuellement | Opérateur QG | Must | §2.1.2 |
| UC05 | Demander un renfort, avec un message pour l'opérateur | Pompier de l'équipe (App Pompier) ou Opérateur QG | Should | §2.2 |
| UC06 | Clôturer un incident | Opérateur QG | Must | — |
| UC07 | Recevoir et accepter (ou refuser) une alerte | Pompier d'astreinte | Must | ajout équipe |
| UC08 | Se déclarer disponible / indisponible | Pompier d'astreinte | Must | ajout équipe |
| UC09 | Signaler le départ et l'arrivée sur les lieux | Équipe véhicule | Must | §2.2 |
| UC10 | Signaler la fin d'intervention | Équipe véhicule | Must | §2.2 |
| UC11 | Transmettre des informations terrain (compte rendu…) | Pompier de l’équipe (App Pompier) | Could | §2.2 |
| UC12 | Gérer les référentiels (casernes, véhicules, types d'incidents) | Administrateur | Must | §3.2 |
| UC13 | Gérer les comptes | Administrateur | Should | §5.2 |
| UC14 | Consulter l'historique des incidents | Opérateur / Administrateur | Could | §2.4 |
| UC15 | Générer et faire évoluer des incidents, les déclarer (opérateurs simulés) ou les transmettre à l'opérateur | Simulation | Must | §2.3, §3.1 |
| UC16 | Simuler les véhicules (positions, déplacements, saisies terminal) | Simulateur de camions | Must | §2.3 |
| UC17 | Créer une mission planifiée (événement futur) | Opérateur QG | Should | ajout équipe |
| UC18 | Notifier les pompiers volontaires d'une mission planifiée | Opérateur QG | Should | ajout équipe |
| UC19 | S'inscrire (ou se désinscrire) à une mission planifiée | Pompier volontaire | Should | ajout équipe |
| UC20 | Lancer la mission planifiée le jour J (conversion en intervention) | Opérateur QG / Système | Should | ajout équipe |
| UC21 | Simuler les pompiers (disponibilité, alertes, renforts, comptes rendus, inscriptions) | Simulation | Must | §2.3 |

*Priorités MoSCoW : Must = obligatoire, Should = important, Could = bonus.*

---

## 6. Fiches détaillées des cas d'usage

### UC01 — Déclarer un incident

| Rubrique | Contenu |
|---|---|
| **Acteur** | Opérateur QG |
| **Déclencheur** | Appel au 18, alarme, ou incident transmis par la simulation. Un opérateur simulé peut aussi déclarer l'incident lui-même (UC15). |
| **Préconditions** | L'opérateur est authentifié avec le rôle *opérateur*. |
| **Scénario nominal** | 1. L'opérateur clique sur « Nouvel incident ».<br/>2. Il saisit le type, la localisation (adresse ou clic sur la carte), la gravité et une description.<br/>3. Le système enregistre l'incident au statut **Signalé** et l'affiche sur la carte.<br/>4. Le système calcule une proposition (voir UC03). |
| **Scénarios alternatifs** | 2a. Adresse introuvable : l'opérateur place le point à la main sur la carte.<br/>2b. Un incident proche du même type existe déjà : le système le signale pour éviter un doublon. |
| **Postconditions** | L'incident est visible par tous les opérateurs. Une proposition d'intervention est prête. |

### UC02 — Superviser incidents, interventions et ressources sur la carte

| Rubrique | Contenu |
|---|---|
| **Acteur** | Opérateur QG |
| **Préconditions** | L'opérateur est authentifié avec le rôle *opérateur*. |
| **Scénario nominal** | 1. L'opérateur ouvre l'App QG : la carte de Lyon/Villeurbanne s'affiche.<br/>2. Le système affiche les **incidents** (pictogramme par type, couleur par gravité), les **véhicules** (position, couleur par statut), les **casernes** et les **missions planifiées** à venir.<br/>3. Le système met la carte à jour en temps réel, au fil des positions et statuts reçus (RG13).<br/>4. L'opérateur clique sur un élément : un panneau affiche son détail (incident : type, gravité, heure, interventions et ressources ; véhicule : statut, intervention, équipage, dernière position et son heure, dernières mesures des capteurs).<br/>5. L'opérateur peut filtrer l'affichage (type d'incident, statut, caserne). |
| **Scénarios alternatifs** | 3a. Aucune position reçue d'un véhicule engagé depuis 60 s (6 trames manquées, hypothèse à valider) : le véhicule est affiché grisé avec la mention « position ancienne ».<br/>3b. La connexion entre l'App QG et le serveur est perdue : un bandeau « Déconnecté » s'affiche et l'application se reconnecte automatiquement. |
| **Postconditions** | L'opérateur dispose d'une vue à jour de la situation. Aucune donnée n'est modifiée. |
| **Règles** | RG12, RG13 |

### UC03 — Valider ou ajuster la proposition

| Rubrique | Contenu |
|---|---|
| **Acteur** | Opérateur QG |
| **Préconditions** | Un incident au statut **En attente de validation** possède une proposition. |
| **Scénario nominal** | 1. Le système affiche la proposition : véhicules et nombre de pompiers proposés, avec la distance au lieu de l'incident.<br/>2. L'opérateur valide en un clic.<br/>3. Le système crée l'intervention, passe les véhicules en **Engagé** et envoie les alertes aux pompiers d'astreinte (UC07). |
| **Scénarios alternatifs** | 2a. L'opérateur retire ou ajoute un véhicule avant de valider.<br/>2b. L'opérateur rejette la proposition et affecte les ressources manuellement (UC04).<br/>3a. Aucune ressource adaptée n'est disponible : le système le signale et propose les ressources les plus proches, même partiellement adaptées. |
| **Postconditions** | Intervention au statut **Engagée**, véhicules engagés, pompiers alertés. |
| **Règles** | RG01 à RG06 |

### UC04 — Déclencher une intervention et affecter des ressources manuellement

| Rubrique | Contenu |
|---|---|
| **Acteur** | Opérateur QG |
| **Préconditions** | Un incident est au statut **Signalé** ou **En attente de validation**, ou l'opérateur vient de rejeter la proposition (UC03, 2b). |
| **Scénario nominal** | 1. Sur la fiche de l'incident, l'opérateur clique sur « Nouvelle intervention ».<br/>2. Le système affiche les véhicules **Disponibles**, avec leur type, leur caserne et leur distance à l'incident ; les véhicules compatibles avec le type d'incident sont en tête de liste.<br/>3. L'opérateur sélectionne un ou plusieurs véhicules.<br/>4. Il valide.<br/>5. Le système crée l'intervention au statut **Engagée**, passe les véhicules en **Engagé**, envoie l'ordre de mission par radio à chaque véhicule et envoie les alertes aux pompiers (UC07). |
| **Scénarios alternatifs** | 3a. Le véhicule choisi n'est pas compatible avec le type d'incident : le système avertit l'opérateur, qui peut confirmer quand même (RG06).<br/>3b. Un véhicule est réservé pour une mission planifiée sur ce créneau : il n'apparaît pas dans la liste (RG18). Pour l'utiliser, l'opérateur doit d'abord le retirer de la mission (UC17, 4a).<br/>5a. Un véhicule a été engagé entre-temps par un autre opérateur : le système refuse la validation pour ce véhicule et rafraîchit la liste. |
| **Postconditions** | Intervention au statut **Engagée**, véhicules engagés, pompiers alertés. |
| **Règles** | RG06, RG09, RG18 |

### UC05 — Demander un renfort

| Rubrique | Contenu |
|---|---|
| **Acteur** | Pompier de l'équipe (via l'App Pompier), ou Opérateur QG |
| **Préconditions** | Le véhicule est **En route** ou **Sur place** sur une intervention. |
| **Scénario nominal** | 1. Un pompier de l'équipe appuie sur « Renfort » dans l'App Pompier, choisit le type de moyens souhaités et peut ajouter un message court pour l'opérateur.<br/>2. La demande est transmise en HTTPS.<br/>3. Le système affiche une notification à l'opérateur avec le message et calcule une proposition complémentaire.<br/>4. L'opérateur valide ou ajuste (comme UC03) ; les nouvelles ressources sont ajoutées à l'incident. |
| **Scénarios alternatifs** | 1a. L'opérateur décide lui-même d'un renfort, sans demande du terrain.<br/>4a. L'opérateur refuse la demande : le pompier en est informé sur l'App Pompier (réponse HTTPS).<br/>4b. L'opérateur rejette seulement la proposition : la demande reste en attente, sans nouveau calcul, jusqu'à ce qu'il choisisse lui-même les moyens (UC04) ou refuse la demande. |
| **Postconditions** | Les ressources supplémentaires sont engagées sur l'incident. |
| **Règles** | RG06, RG15 |

### UC06 — Clôturer un incident

| Rubrique | Contenu |
|---|---|
| **Acteur** | Opérateur QG |
| **Préconditions** | L'incident est au statut **Résolu** : toutes ses interventions sont terminées. |
| **Scénario nominal** | 1. L'opérateur ouvre l'incident résolu.<br/>2. Le système affiche un récapitulatif : interventions, ressources engagées, horaires (déclaration, départs, arrivées, fins), comptes rendus.<br/>3. L'opérateur saisit une note de clôture (facultative).<br/>4. Il clique sur « Clôturer ».<br/>5. Le système passe l'incident au statut **Clos**, le retire de la carte et le rend consultable dans l'historique (UC14). |
| **Scénarios alternatifs** | 1a. Fausse alerte ou doublon, avant toute intervention : l'opérateur clique sur « Annuler » et saisit un motif ; l'incident passe au statut **Annulé** (§7.1), et sa proposition éventuelle est annulée avec lui.<br/>4a. Une intervention est encore en cours : le bouton « Clôturer » est indisponible. |
| **Postconditions** | L'incident est clos et n'est plus modifiable. |

### UC07 — Recevoir et accepter une alerte

| Rubrique | Contenu |
|---|---|
| **Acteur** | Pompier d'astreinte |
| **Préconditions** | Le pompier est d'astreinte et **Disponible**. |
| **Scénario nominal** | 1. Le pompier reçoit une alerte : type d'incident, adresse, caserne et véhicule de rattachement.<br/>2. Il appuie sur « Accepter ».<br/>3. Le système le passe en **Mobilisé** et l'affiche dans l'intervention côté QG.<br/>4. Le pompier peut appuyer sur « Y aller » : l'App Pompier ouvre Maps ou Waze vers sa caserne ou le lieu de l'intervention. |
| **Scénarios alternatifs** | 2a. Le pompier refuse : le système alerte le pompier disponible suivant.<br/>2b. Pas de réponse au bout du délai défini (RG08) : même traitement que 2a.<br/>2c. Plus aucun pompier disponible : l'opérateur est prévenu et choisit de relancer les alertes, de changer de véhicule ou d'accepter un équipage réduit. |
| **Postconditions** | L'équipage du véhicule est constitué. |

### UC08 — Se déclarer disponible / indisponible

| Rubrique | Contenu |
|---|---|
| **Acteur** | Pompier (via l'App Pompier) |
| **Préconditions** | Le pompier est authentifié (Keycloak) sur l'App Pompier et a une couverture 4G. |
| **Scénario nominal** | 1. Le pompier ouvre l'App Pompier et voit son état actuel.<br/>2. Il appuie sur « Disponible » (HTTPS).<br/>3. Le système le passe en **Disponible** : il devient alertable et est compté dans les effectifs de sa caserne sur la carte du QG.<br/>4. Plus tard, il appuie sur « Indisponible » : il n'est plus alertable. |
| **Scénarios alternatifs** | 2a. Le pompier est pendant le créneau d'une mission planifiée où il est inscrit : il ne peut pas changer d'état (RG18).<br/>4a. Le pompier est **Alerté** ou **Mobilisé** : il ne peut pas se déclarer indisponible ; il doit d'abord refuser l'alerte (UC07) ou attendre la fin de l'intervention.<br/>2b. Pas de 4G : hors périmètre (§1). |
| **Postconditions** | L'état du pompier est à jour pour l'envoi des alertes. |
| **Règles** | RG08, RG18 |

### UC09 — Signaler le départ et l'arrivée

| Rubrique | Contenu |
|---|---|
| **Acteur** | Équipe véhicule (via l'App Terrain) |
| **Préconditions** | Le véhicule est affecté à une intervention au statut **Engagée**. |
| **Scénario nominal** | 1. L'équipe appuie sur « Départ » sur le terminal.<br/>2. Le statut est transmis par radio (trame STATUT, §10.2) ; le système passe le véhicule en **En route** et l'intervention en **En cours**.<br/>3. Les positions GPS (et les données capteurs) sont transmises périodiquement **par radio** et affichées sur la carte.<br/>4. À l'arrivée, l'équipe appuie sur « Sur place ». |
| **Scénarios alternatifs** | 2a. La trame n'est pas acquittée : le terminal la renvoie automatiquement (RG11).<br/>2b. L'équipage minimum n'est pas constitué : le départ est enregistré et le QG affiche un avertissement (RG09).<br/>3a. L'opérateur annule l'intervention : le véhicule en route passe en **Retour**, puis **Disponible** à la caserne (RG23).<br/>3b. Le véhicule tombe en panne (statut « indisponible ») : le QG est prévenu et choisit un remplaçant (RG24). |
| **Postconditions** | Le QG voit le véhicule se déplacer en temps réel. |

### UC10 — Signaler la fin d'intervention

| Rubrique | Contenu |
|---|---|
| **Acteur** | Équipe véhicule |
| **Préconditions** | Le véhicule est **Sur place**. |
| **Scénario nominal** | 1. L'équipe appuie sur « Fin d'intervention » sur le terminal (trame STATUT par radio). Un compte rendu court facultatif peut être saisi depuis l'App Pompier (HTTPS, UC11).<br/>2. Le système passe le véhicule en **Retour**, puis en **Disponible** à son retour en caserne.<br/>3. Si tous les véhicules de l'intervention ont terminé, l'intervention passe en **Terminée**.<br/>4. L'opérateur peut alors clôturer l'incident (UC06). |
| **Postconditions** | Les ressources sont libérées et de nouveau proposables. |

### UC11 — Transmettre des informations terrain

| Rubrique | Contenu |
|---|---|
| **Acteur** | Pompier de l'équipe (via l'App Pompier) |
| **Préconditions** | Le pompier est **Mobilisé** sur une intervention. |
| **Scénario nominal** | 1. Le pompier appuie sur « Compte rendu ».<br/>2. Il saisit un texte court (bilan, nombre de victimes, besoin particulier…).<br/>3. Le compte rendu est envoyé en HTTPS.<br/>4. Le système l'ajoute à l'intervention et affiche une notification non bloquante à l'opérateur. |
| **Scénarios alternatifs** | 3a. La requête échoue (coupure 4G passagère) : l'App Pompier la renvoie automatiquement (RG11).<br/>1a. Après la fin d'intervention, le pompier peut encore ajouter un compte rendu tant que l'incident n'est pas clos.<br/>2a. Le besoin exprimé est un renfort : le pompier utilise plutôt « Renfort » (UC05). |
| **Postconditions** | L'information est visible dans la fiche de l'intervention et dans l'historique. |
| **Règles** | RG11 |

### UC12 — Gérer les référentiels

| Rubrique | Contenu |
|---|---|
| **Acteur** | Administrateur |
| **Préconditions** | L'utilisateur est authentifié avec le rôle *administrateur*. |
| **Scénario nominal** | 1. L'administrateur ouvre « Référentiels » : casernes, véhicules, types de véhicules, types d'incidents.<br/>2. Il crée, modifie ou désactive un élément :<br/>– **caserne** : nom, adresse, position ;<br/>– **véhicule** : ID radio (1 à 65 534), immatriculation, type, caserne, état (en service / indisponible), véhicule réel ou simulé ;<br/>– **type de véhicule** : code, libellé en français et en anglais, équipage minimum (RG09) ;<br/>– **type d'incident** : libellé en français et en anglais, pictogramme, moyens par gravité (§9.2).<br/>3. Le système contrôle la saisie (champs obligatoires, ID radio unique).<br/>4. Le système enregistre ; le changement est pris en compte aussitôt, y compris par le service de décision, sans modifier le code (RG14). |
| **Scénarios alternatifs** | 2a. Suppression d'un élément utilisé (véhicule engagé, type ayant des incidents) : refusée ; le système propose de le désactiver.<br/>3a. ID radio déjà attribué : refusé. |
| **Postconditions** | Les référentiels sont à jour. |
| **Règles** | RG09, RG14 |

### UC13 — Gérer les comptes

| Rubrique | Contenu |
|---|---|
| **Acteur** | Administrateur |
| **Préconditions** | L'utilisateur est authentifié avec le rôle *administrateur*. |
| **Scénario nominal** | 1. L'administrateur clique sur « Nouveau compte ».<br/>2. Il saisit le nom, le prénom, l'identifiant, le rôle (*opérateur*, *pompier*, *administrateur*) et, pour un pompier, sa caserne.<br/>3. Le système crée le compte dans Keycloak avec un mot de passe initial à changer à la première connexion.<br/>4. L'administrateur peut ensuite modifier le rôle ou la caserne, ou désactiver le compte. |
| **Scénarios alternatifs** | 4a. Départ d'un pompier : le compte est désactivé, pas supprimé, pour garder l'historique.<br/>4b. Mot de passe oublié : l'utilisateur s'adresse à un administrateur, qui lui donne un mot de passe provisoire, affiché une seule fois. L'utilisateur choisit le sien à la connexion suivante. Aucun e-mail n'est envoyé.<br/>2a. Compte technique (PC passerelle, opérateur simulé, pompier simulé) : rôle dédié aux droits limités au strict nécessaire (CDC §3.1). Un opérateur simulé ne peut que déclarer des incidents et modifier la gravité des siens ; un pompier simulé n'a que les droits d'un pompier. |
| **Postconditions** | L'utilisateur accède aux seules fonctions de son rôle. |
| **Règles** | RG12 |

### UC14 — Consulter l'historique des incidents

| Rubrique | Contenu |
|---|---|
| **Acteur** | Opérateur QG ou Administrateur |
| **Préconditions** | L'utilisateur est authentifié. |
| **Scénario nominal** | 1. L'utilisateur ouvre « Historique ».<br/>2. Il filtre par période, type d'incident, gravité, caserne ou statut final (clos, annulé).<br/>3. Le système affiche la liste des incidents correspondants.<br/>4. L'utilisateur ouvre un incident : le système affiche sa chronologie (déclaration, validation, départs, arrivées, renforts, comptes rendus, fins, clôture), les ressources engagées et le trajet des véhicules sur la carte. |
| **Scénarios alternatifs** | 3a. Aucun résultat : le système le signale.<br/>3b. Export de la liste en CSV (bonus). |
| **Postconditions** | Aucune donnée n'est modifiée (consultation seule). |

### UC15 — Générer et faire évoluer des incidents (Simulation)

| Rubrique | Contenu |
|---|---|
| **Acteur** | Simulation (dont les opérateurs simulés) |
| **Préconditions** | La simulation est démarrée par un testeur. Des comptes « opérateur simulé » existent (UC13), avec le seul droit de déclarer des incidents et de modifier la gravité des leurs. |
| **Scénario nominal** | 1. À intervalles aléatoires et paramétrables, la simulation crée un incident : type, position dans Lyon/Villeurbanne, gravité, heure.<br/>2. Selon une proportion réglée par le testeur, elle :<br/>– **le déclare elle-même** comme le ferait un autre opérateur du QG, en passant par le cas d'usage normal UC01 (API, compte « opérateur simulé ») ; l'incident apparaît sur la carte de l'opérateur humain comme s'il avait été saisi par un collègue ;<br/>– ou **le transmet à l'opérateur humain** sur l'interface de simulation, comme un appel au 18 ; l'opérateur le saisit dans l'App QG (UC01).<br/>3. Elle fait évoluer chaque incident : aggravation, propagation ou extinction. Ces évolutions sont transmises comme un nouvel appel (nouvelle saisie ou mise à jour de la gravité par l'opérateur simulé). |
| **Scénarios alternatifs** | 2a. Le testeur règle la proportion à 0 % : tous les incidents passent par l'opérateur humain (mode « un seul opérateur »).<br/>2b. Le testeur règle plusieurs opérateurs simulés : le flux d'incidents augmente, pour tester la charge et les accès concurrents (UC04, 5a). |
| **Postconditions** | Le système reçoit un flux d'incidents réaliste, comme si plusieurs opérateurs travaillaient en même temps. La simulation n'écrit jamais directement en base (§3.1). |
| **Règles** | RG06, RG12 |

### UC16 — Simuler les véhicules

| Rubrique | Contenu |
|---|---|
| **Acteur** | Simulateur de camions (programme sur PC relié en série à un micro:bit dédié) |
| **Préconditions** | Le simulateur de camions est démarré. Les véhicules simulés existent dans le référentiel (UC12), marqués « simulés », chacun avec son ID radio et sa clé dérivée de la clé maître, comme un vrai véhicule. |
| **Scénario nominal** | 1. Pour chaque véhicule simulé, le simulateur envoie par la liaison série une trame POSITION toutes les 10 s au micro:bit dédié, qui la chiffre avec la clé de ce véhicule et l'émet par radio (§10.2).<br/>2. Elle reçoit un ORDRE DE MISSION et l'acquitte.<br/>3. Après un délai de départ, elle envoie le STATUT « en route », calcule le trajet jusqu'à l'incident et fait avancer le véhicule.<br/>4. À l'arrivée, elle envoie le STATUT « sur place ».<br/>5. Après une durée qui dépend du type, de la gravité et de l'évolution de l'incident (UC15), elle envoie le STATUT « fin », ramène le véhicule à sa caserne, puis envoie le STATUT « disponible ». |
| **Scénarios alternatifs** | 2a. Le testeur pilote un véhicule à la main depuis l'interface du simulateur de camions (boutons Départ, Sur place, Fin).<br/>3a. Le testeur simule une perte de trames ou une panne (véhicule indisponible) pour tester RG11 et la réaction du QG.<br/>2b. Une ANNULATION est reçue : le véhicule rentre en caserne. |
| **Postconditions** | Le système traite les véhicules simulés exactement comme des véhicules réels (§4.1). |
| **Règles** | RG10, RG11 |

### UC17 — Créer une mission planifiée

| Rubrique | Contenu |
|---|---|
| **Acteur** | Opérateur QG |
| **Déclencheur** | Un événement futur nécessite une présence des pompiers (concert, match, manifestation…). |
| **Préconditions** | L'opérateur est authentifié avec le rôle *opérateur*. |
| **Scénario nominal** | 1. L'opérateur clique sur « Nouvelle mission planifiée ».<br/>2. Il saisit le titre, la date et l'heure de début et de fin, le lieu (adresse ou clic sur la carte), la description, le nombre de pompiers voulus et, éventuellement, les véhicules à réserver.<br/>3. Le système vérifie que les véhicules choisis sont libres sur le créneau (RG19).<br/>4. Le système enregistre la mission au statut **Brouillon** et l'affiche dans la liste des missions planifiées et sur la carte (pictogramme distinct). |
| **Scénarios alternatifs** | 3a. Un véhicule est déjà réservé sur un créneau qui chevauche : le système le signale et propose un autre véhicule du même type.<br/>4a. L'opérateur modifie ou annule la mission tant qu'elle n'a pas démarré ; les volontaires inscrits sont prévenus. |
| **Postconditions** | La mission existe, prête à être ouverte aux volontaires (UC18). |
| **Règles** | RG16, RG19 |

### UC18 — Notifier les pompiers volontaires

| Rubrique | Contenu |
|---|---|
| **Acteur** | Opérateur QG |
| **Préconditions** | Une mission planifiée est au statut **Brouillon** ou **Ouverte**, et n'est pas complète. |
| **Scénario nominal** | 1. L'opérateur clique sur « Notifier les pompiers volontaires ».<br/>2. Le système passe la mission au statut **Ouverte** (si ce n'est pas déjà le cas).<br/>3. Le système envoie une notification (HTTPS) à tous les pompiers sur l'App Pompier, qu'ils soient d'astreinte ou non : titre, créneau, lieu, places restantes.<br/>4. L'opérateur voit le taux de remplissage (ex. : « 4 / 6 »). |
| **Scénarios alternatifs** | 1a. La mission n'est pas complète à l'approche du début : l'opérateur relance la notification (même bouton). |
| **Postconditions** | Les pompiers savent qu'ils peuvent s'inscrire. |
| **Règles** | RG17 |

### UC19 — S'inscrire à une mission planifiée

| Rubrique | Contenu |
|---|---|
| **Acteur** | Pompier volontaire |
| **Préconditions** | La mission est au statut **Ouverte**. Le pompier est authentifié (Keycloak) sur l'App Pompier. |
| **Scénario nominal** | 1. Le pompier ouvre la notification ou la liste des missions planifiées.<br/>2. Il consulte le détail et appuie sur « Je m'inscris » (HTTPS).<br/>3. Le système enregistre l'inscription et met à jour le taux de remplissage côté QG.<br/>4. Quand le nombre de pompiers voulus est atteint, le système **valide automatiquement** toutes les inscriptions, ferme la mission aux inscriptions (statut **Complète**) et prévient les inscrits. |
| **Scénarios alternatifs** | 2a. Le pompier est déjà inscrit à une autre mission sur un créneau qui chevauche : inscription refusée (RG20).<br/>2b. La mission vient d'être complétée par un autre pompier : inscription refusée, le pompier en est informé.<br/>2c. Le pompier se désinscrit avant que la mission soit complète : la place se libère. |
| **Postconditions** | Le pompier est réservé sur le créneau et retiré du pool d'urgence (RG18). |
| **Règles** | RG17, RG18, RG20, RG21 |

### UC20 — Lancer la mission le jour J

| Rubrique | Contenu |
|---|---|
| **Acteur** | Opérateur QG (le système le propose automatiquement) |
| **Préconditions** | La mission est au statut **Complète** (ou **Ouverte** si l'opérateur accepte de partir en sous-effectif) et l'heure de début approche. |
| **Scénario nominal** | 1. À l'heure de début, le système propose à l'opérateur de lancer la mission.<br/>2. L'opérateur valide (RG06).<br/>3. Le système crée un incident de type **Événement planifié** et son intervention au statut **Engagée**, avec les ressources réservées (pas de calcul de proposition).<br/>4. La suite est celle d'une intervention normale : départ, sur place et fin par radio depuis l'App Terrain (UC09, UC10), suivi GPS par radio, interactions des pompiers sur l'App Pompier. |
| **Scénarios alternatifs** | 1a. Un véhicule réservé est indisponible (panne) : le système le signale et propose un remplacement.<br/>1b. La mission n'est jamais lancée : à la fin du créneau, elle passe **Annulée** et ses ressources sont libérées.<br/>3a. Une urgence survient sur place pendant l'événement : l'équipe demande un renfort (UC05) comme pour toute intervention. |
| **Postconditions** | La mission planifiée passe **En cours** ; à la fin de l'intervention, elle passe **Terminée** et les ressources réintègrent le pool d'urgence. |
| **Règles** | RG06, RG18, RG22 |


### UC21 — Simuler les pompiers

| Rubrique | Contenu |
|---|---|
| **Acteur** | Simulation (pompiers simulés) |
| **Préconditions** | La simulation est démarrée. Des comptes « pompier simulé » existent (UC13), rattachés à des casernes. |
| **Scénario nominal** | 1. Chaque pompier simulé se déclare disponible ou indisponible au fil du temps (UC08), selon un taux de présence réglable.<br/>2. Quand il reçoit une alerte, il l'accepte ou la refuse après un délai aléatoire, parfois sans répondre, pour tester le délai de 2 min (UC07, RG08).<br/>3. Une fois mobilisé, il peut demander un renfort (UC05) ou envoyer un compte rendu (UC11), selon l'évolution de l'incident (UC15).<br/>4. Quand une mission planifiée est notifiée, une partie des pompiers simulés s'y inscrit (UC19).<br/>5. Toutes ces actions passent par l'**API de l'App Pompier** (HTTPS), avec les mêmes contrôles que pour un vrai pompier. |
| **Scénarios alternatifs** | 2a. Le testeur force la réponse d'un pompier depuis l'interface de simulation (accepter, refuser, ne pas répondre).<br/>1a. Le testeur règle un manque de personnel (peu de pompiers disponibles) pour tester UC07 2c. |
| **Postconditions** | Le système traite les pompiers simulés exactement comme des pompiers réels ; des pompiers réels et simulés peuvent coexister. |
| **Règles** | RG08, RG12, RG17 |
---

## 7. Cycles de vie

### 7.1 Incident

```mermaid
stateDiagram-v2
    [*] --> Signalé : déclaration (UC01)
    Signalé --> EnAttenteValidation : proposition calculée
    EnAttenteValidation --> Signalé : gravité modifiée, proposition recalculée
    EnAttenteValidation --> EnCoursTraitement : intervention validée (UC03/UC04)
    EnCoursTraitement --> EnCoursTraitement : renfort (UC05) ou aggravation
    EnCoursTraitement --> EnAttenteValidation : toutes les interventions annulées
    EnCoursTraitement --> Résolu : interventions terminées, rien en attente (RG25)
    Résolu --> Clos : clôture par l'opérateur (UC06)
    Signalé --> Annulé : fausse alerte / doublon
    EnAttenteValidation --> Annulé : fausse alerte / doublon
    Clos --> [*]
    Annulé --> [*]
```

### 7.2 Intervention

```mermaid
stateDiagram-v2
    [*] --> Proposée : calcul par le service de décision
    Proposée --> Engagée : validée par l'opérateur
    Proposée --> Rejetée : rejetée par l'opérateur
    Proposée --> Annulée : incident annulé ou gravité modifiée
    Engagée --> EnCours : premier départ de véhicule
    EnCours --> SurPlace : premier véhicule arrivé
    SurPlace --> Terminée : plus aucun véhicule au travail, au moins un a fini
    SurPlace --> Annulée : tous les véhicules en panne
    Engagée --> Annulée : annulation opérateur
    EnCours --> Annulée : annulation opérateur, ou tous les véhicules en panne
    Terminée --> [*]
    Rejetée --> [*]
    Annulée --> [*]
```

### 7.3 Véhicule

```mermaid
stateDiagram-v2
    [*] --> Disponible
    Disponible --> Engagé : affecté à une intervention
    Engagé --> EnRoute : départ (UC09)
    EnRoute --> SurPlace : arrivée (UC09)
    SurPlace --> Retour : fin d'intervention (UC10)
    Retour --> Disponible : retour en caserne
    Engagé --> Disponible : intervention annulée avant le départ
    EnRoute --> Retour : intervention annulée en route (RG23)
    Disponible --> Indisponible : maintenance / panne
    Engagé --> Indisponible : panne (RG24)
    EnRoute --> Indisponible : panne (RG24)
    SurPlace --> Indisponible : panne (RG24)
    Retour --> Indisponible : panne
    Indisponible --> Disponible : remis en service
```

*« Réservé » n'est pas un état du véhicule : c'est une information déduite du créneau de sa mission planifiée, affichée à côté de son état. Un véhicule réservé reste **Disponible**, mais il n'est proposé ni pendant le créneau, ni pour une urgence dont la durée estimée empiéterait dessus (RG18). Au lancement de la mission (UC20), il passe directement en **Engagé**.*

### 7.4 Pompier d'astreinte

```mermaid
stateDiagram-v2
    [*] --> Indisponible
    Indisponible --> Disponible : se déclare disponible (UC08)
    Disponible --> Indisponible : se déclare indisponible (UC08)
    Disponible --> Alerté : alerte reçue
    Alerté --> Mobilisé : accepte (UC07)
    Alerté --> Disponible : refuse / pas de réponse en 2 min / alerte annulée
    Disponible --> Mobilisé : mission où il est inscrit lancée (UC20)
    Indisponible --> Mobilisé : mission où il est inscrit lancée (UC20)
    Mobilisé --> Disponible : son véhicule est rentré, annulé ou en panne
    Mobilisé --> Indisponible : idem, s'il était indisponible avant la mission
```

*Tout pompier, d'astreinte ou non, peut s'inscrire à une mission planifiée. Pendant le créneau, il n'est plus alertable pour les urgences (RG18) : comme pour les véhicules, « Réservé » se déduit de son inscription et n'est pas un état. Un volontaire qui n'était pas d'astreinte redevient **Indisponible** après la mission : s'inscrire ne le rend pas alertable.*

### 7.5 Mission planifiée

```mermaid
stateDiagram-v2
    [*] --> Brouillon : création (UC17)
    Brouillon --> Ouverte : notification des volontaires (UC18)
    Ouverte --> Ouverte : inscription / désinscription (UC19)
    Ouverte --> Complète : quota atteint, inscriptions validées automatiquement
    Complète --> EnCours : lancée le jour J (UC20)
    Ouverte --> EnCours : lancée en sous-effectif (décision opérateur)
    EnCours --> Terminée : intervention associée terminée ou annulée
    Brouillon --> Annulée : annulation opérateur, ou créneau passé
    Ouverte --> Annulée : annulation opérateur, ou créneau passé
    Complète --> Annulée : annulation opérateur, ou créneau passé
    Terminée --> [*]
    Annulée --> [*]
```

---

## 8. Règles de gestion

| ID | Règle | Réf. CDC |
|---|---|---|
| RG01 | Dès qu'un incident est déclaré, le système propose automatiquement une intervention avec les véhicules adaptés. | §2.1.2 |
| RG02 | Seuls les véhicules **compatibles** avec le type d'incident sont proposés (voir §9). | §2.1.2 |
| RG03 | Parmi les véhicules compatibles, le système privilégie les plus **proches** du lieu de l'incident. | §2.1.2 |
| RG04 | Un véhicule n'est proposé que s'il est **Disponible** et en état de fonctionner. Les jauges (eau, carburant…) ne sont pas gérées. | §2.1.2 |
| RG05 | Le système cherche à **équilibrer** la charge entre casernes : il évite de vider une caserne si une autre peut répondre dans un délai comparable. | §2.1.2 |
| RG06 | La **décision finale** appartient toujours à l'opérateur : aucune intervention n'est déclenchée sans sa validation. | §2.1.2 |
| RG07 | Le nombre de véhicules proposés dépend de la **gravité** de l'incident. | — |
| RG08 | Une alerte sans réponse au bout de **2 minutes** est considérée comme refusée ; le pompier disponible suivant est alerté. | ajout équipe |
| RG09 | Un véhicule doit partir avec son **équipage minimum**, défini par type de véhicule dans le référentiel (§9.1). S'il part sans, le départ est enregistré (la radio décrit un fait) et le QG affiche un **avertissement**. *Hypothèse à valider :* FPT 4, EPA 2, VSAV 3, VSR 3, CCF 4, VTU 2. | ajout équipe |
| RG10 | Le **suivi** (position, capteurs, télémétrie) de chaque véhicule engagé est transmis **par radio toutes les 10 secondes**. Les **statuts du véhicule** sont transmis **par radio, à la demande**. Les **interactions** des pompiers (acceptation, renfort, compte rendu, inscription) sont transmises **en HTTPS par l'App Pompier, à la demande**. | §4.2.2 |
| RG11 | Toute trame radio non acquittée est **renvoyée** (3 renvois au plus, voir §10.2) ; toute requête HTTPS en échec est **réessayée** par l'App Pompier. Un message reçu en double (même véhicule, même numéro de séquence) n'est traité qu'une fois. | §4.2.2 |
| RG12 | Chaque utilisateur n'accède qu'aux fonctions de son **rôle** (opérateur, pompier, administrateur). | §5.2 |
| RG13 | La carte du QG se met à jour en **temps réel** : **2,5 secondes maximum** entre la réception d'une information et son affichage. | §2.1.1 |
| RG14 | Les types d'incidents et de véhicules sont **paramétrables** sans modifier le code. | §3.2 |
| RG15 | Une demande de renfort de l'équipe véhicule est **signalée immédiatement à l'opérateur** avec son message ; le système calcule une proposition complémentaire, que l'opérateur valide (RG06). | ajout équipe |
| RG16 | Une mission planifiée a obligatoirement une date et une heure de début et de fin (fin après début, début dans le futur), un lieu et un nombre de pompiers voulus (≥ 1). Les véhicules sont facultatifs. | ajout équipe |
| RG17 | L'inscription à une mission planifiée est ouverte à **tous les pompiers**, d'astreinte ou non. Ils sont prévenus par le bouton « Notifier les pompiers volontaires » (UC18). | ajout équipe |
| RG18 | Les ressources (pompiers inscrits, véhicules réservés) d'une mission planifiée sont **retirées du pool d'urgence** sur tout le créneau. Le service de décision ne les propose pas pour une urgence pendant ce créneau. | ajout équipe |
| RG19 | Un véhicule ne peut pas être réservé par deux missions planifiées dont les créneaux se chevauchent. | ajout équipe |
| RG20 | Un pompier ne peut pas s'inscrire à deux missions planifiées dont les créneaux se chevauchent. | ajout équipe |
| RG21 | Quand le nombre de pompiers inscrits atteint le nombre voulu, les inscriptions sont **validées automatiquement** et la mission est fermée aux inscriptions. | ajout équipe |
| RG22 | Le jour J, la mission planifiée devient une **intervention normale** (incident de type « Événement planifié »), suivie comme les autres (radio pour le véhicule, HTTPS pour l'App Pompier). | ajout équipe |
| RG23 | Un véhicule dont l'intervention est annulée **avant son départ** redevient aussitôt disponible. **En route**, il passe en **Retour** et n'est de nouveau proposable qu'une fois rentré en caserne. | ajout équipe |
| RG24 | Un véhicule en panne sur intervention est retiré de celle-ci et son équipage est libéré. Le QG est prévenu et choisit un remplaçant parmi les véhicules disponibles du même type, du plus proche au plus loin. | ajout équipe |
| RG25 | Un incident ne passe **Résolu** que si aucune intervention n'est en cours ou à valider et qu'aucune demande de renfort ni aggravation n'est en attente. | ajout équipe |
| RG26 | Une **aggravation** d'un incident en cours de traitement déclenche une proposition complémentaire, limitée aux moyens manquants, que l'opérateur valide (RG06). Avant l'engagement, un changement de gravité fait recalculer la proposition. | ajout équipe |
| RG27 | Une trame dont l'heure s'écarte de plus d'une minute de l'heure de réception par la passerelle est traitée avec cette dernière, et l'écart est journalisé pour un statut. | ajout équipe |

---

## 9. Référentiels

### 9.1 Types de véhicules (exemples)

| Code | Véhicule | Usage principal | Équipage min. |
|---|---|---|---|
| FPT | Fourgon pompe-tonne | Incendie urbain | 4 |
| EPA | Échelle pivotante automatique | Incendie en hauteur, sauvetage | 2 |
| VSAV | Véhicule de secours et d'assistance aux victimes | Secours à personne | 3 |
| VSR | Véhicule de secours routier | Désincarcération | 3 |
| CCF | Camion-citerne feux de forêt | Feu de végétation | 4 |
| VTU | Véhicule tous usages | Opérations diverses (inondation, nid de guêpes…) | 2 |

### 9.2 Types d'incidents et moyens associés (exemples)

| Type d'incident | Gravité 1 (faible) | Gravité 2 (moyenne) | Gravité 3 (forte) |
|---|---|---|---|
| Incendie d'habitation | 1 FPT | 1 FPT + 1 EPA | 2 FPT + 1 EPA + 1 VSAV |
| Secours à personne | 1 VSAV | 1 VSAV | 2 VSAV |
| Accident de la route | 1 VSAV | 1 VSAV + 1 VSR | 2 VSAV + 1 VSR + 1 FPT |
| Feu de végétation | 1 CCF | 2 CCF | 3 CCF + 1 FPT |
| Inondation / opération diverse | 1 VTU | 2 VTU | 2 VTU + 1 FPT |

*Ces tables sont des exemples à valider ; elles doivent rester modifiables par l'administrateur (RG14).*

---

## 10. Échanges terrain (radio et HTTPS)

Chaque application a **un seul canal** :

| Application | Canal | Contenu |
|---|---|---|
| **App Terrain** (véhicule) | **100 % radio** : micro:bit embarqué → micro:bit serveur → PC passerelle → API | Suivi (GPS, capteurs, télémétrie), statuts du véhicule, ordre de mission, accusés |
| **App Pompier** (téléphone personnel) | **100 % 4G / HTTPS** : téléphone → API, authentification Keycloak | Alertes, acceptation, disponibilité, renfort, compte rendu, missions planifiées, « Y aller » |

Sans 4G, l'App Pompier ne fonctionne pas : ce cas est **hors périmètre** (§1). Le véhicule reste suivi par radio dans tous les cas.

### 10.1 Interactions (HTTPS, App Pompier)

| Message | Sens | Déclenchement | Contenu fonctionnel |
|---|---|---|---|
| Alerte | Système → Pompier | Intervention validée | Type d'incident, adresse, caserne, véhicule |
| Acceptation / refus d'alerte | Pompier → Système | Bouton « Accepter » / « Refuser » | Identifiant pompier, alerte, réponse, heure |
| Disponibilité | Pompier → Système | Bouton « Disponible » / « Indisponible » | Identifiant pompier, état |
| « Y aller » | Local au téléphone | Bouton « Y aller » | Ouvre Maps / Waze avec l'adresse de la caserne ou de l'intervention (aucun appel au système) |
| Demande de renfort | Pompier → Système | Bouton « Renfort » | Intervention, type de moyens demandés, message libre pour l'opérateur |
| Réponse à une demande de renfort | Système → Pompier | Décision de l'opérateur | Renfort accepté / refusé, message |
| Compte rendu | Pompier → Système | Bouton « Compte rendu » | Intervention, texte court, heure |
| Notification de mission planifiée | Système → Pompiers | Bouton « Notifier les pompiers volontaires » | Titre, créneau, lieu, places restantes |
| Inscription / désinscription | Pompier → Système | Bouton « Je m'inscris » / « Me désinscrire » | Identifiant pompier, mission |
| Confirmation de mission | Système → Pompiers inscrits | Quota atteint (RG21), modification ou annulation | Mission, statut |

### 10.2 Suivi et statuts (radio, App Terrain)

Le boîtier GPS et les capteurs sont reliés à l'App Terrain, qui envoie les trames au micro:bit embarqué par liaison série. Les trames sont **courtes et binaires**, pour tenir dans un paquet radio micro:bit, configuré à **40 octets** (choix C22, STG §4.2). Ce qui suit est la trame **en clair**, telle que l'App Terrain, la passerelle et le backend la voient.

#### Format commun d'une trame en clair (30 octets maximum)

| Octets | Champ | Taille | Description |
|---|---|---|---|
| 0 | Type | 1 | Type de trame (tableau ci-dessous) |
| 1–2 | ID radio | 2 | Identifiant du véhicule sur la radio (1 à 65 534 ; 0 et 65 535 ne sont pas attribuables) |
| 3–4 | N° de séquence | 2 | Incrémenté à chaque nouvelle trame par véhicule ; sert à l'acquittement et à l'élimination des doublons (RG11) |
| 5 | Longueur | 1 | Nombre d'octets de données qui suivent |
| 6 … 6+L−1 | Données | L ≤ 22 | Selon le type |
| 2 derniers | Checksum | 2 | CRC-16/CCITT-FALSE sur tous les octets précédents ; trame rejetée si invalide |

*En-tête 6 octets + données 22 octets maximum + CRC 2 octets = 30 octets. Le chiffrement est fait **par les micro:bit** (le micro:bit embarqué chiffre avant d'émettre, le micro:bit serveur déchiffre) : l'App Terrain, la passerelle et le backend ne voient que des trames en clair. Sur la radio, le paquet fait 40 octets : 18 octets d'en-tête et d'étiquette d'authentification, et 22 octets de données au plus. Le CRC-16 protège la liaison série : il ne passe pas par la radio, où l'étiquette AES-CCM le remplace. Encodage exact et liaison série : `contrat/radio.md`.*

#### Types de trames

| Code | Trame | Sens | Déclenchement | Données (taille) |
|---|---|---|---|---|
| 0x01 | POSITION | Véhicule → Système | Toutes les 10 s (RG10) | Horodatage Unix (4) · latitude ×10⁷ en entier signé (4) · longitude ×10⁷ (4) · vitesse en km/h (1) · cap en degrés ÷ 2 (1) → **14 octets** |
| 0x02 | TÉLÉMÉTRIE | Véhicule → Système | Toutes les 10 s, ou moins souvent | Horodatage (4) · une paire *code capteur (1) + valeur (2)* par mesure, jusqu'à 6 mesures → **jusqu'à 22 octets** |
| 0x03 | STATUT | Véhicule → Système | Bouton sur le terminal | Horodatage (4) · Numéro radio d'intervention (2) · code statut (1) → **7 octets** |
| 0x10 | ORDRE DE MISSION | Système → Véhicule | Intervention validée | Numéro radio d'intervention (2) · code type d'incident (1) · gravité (1) · latitude (4) · longitude (4) → **12 octets** |
| 0x11 | ANNULATION | Système → Véhicule | Intervention annulée | Numéro radio d'intervention (2) → **2 octets** |
| 0x7F | ACK | Dans les deux sens | À chaque STATUT, ORDRE DE MISSION ou ANNULATION reçu | N° de séquence acquitté (2) → **2 octets** |

**Codes statut (trame 0x03) :** 1 = en route, 2 = sur place, 3 = fin d'intervention (retour), 4 = disponible en caserne, 5 = indisponible.

**Codes capteur (trame 0x02, exemples à définir en STG) :** 1 = niveau d'eau (%), 2 = carburant (%), 3 = température moteur (°C), 4 = tension batterie (×100 V). Ces données servent au suivi et à l'affichage ; elles ne sont pas utilisées par le service de décision (RG04).

**Fiabilité :**
- Les trames POSITION et TÉLÉMÉTRIE ne sont **pas acquittées** : une position perdue est remplacée par la suivante 10 s plus tard.
- Les trames STATUT, ORDRE DE MISSION et ANNULATION **sont acquittées** (ACK). Sans ACK au bout de 2 s, l'émetteur renvoie la trame avec le même numéro de séquence, 3 fois maximum, puis signale l'échec (voyant sur le terminal, alerte côté QG).
- Le récepteur ignore une trame déjà reçue (même ID radio et même numéro de séquence), mais la réacquitte.
- L'heure de la trame est comparée à l'heure de réception par la passerelle (RG27) : un terminal mal réglé ne bloque pas le suivi.

#### Exemple : statut « Sur place » du véhicule 42

| Champ | Valeur | Octets (hex) |
|---|---|---|
| Type | STATUT | `03` |
| ID radio | 42 | `00 2A` |
| N° de séquence | 1 017 | `03 F9` |
| Longueur | 7 | `07` |
| Horodatage | 09/12/2026 14:30:00 UTC | `6B 19 65 E8` |
| Numéro radio d'intervention | 1 234 | `04 D2` |
| Code statut | 2 (sur place) | `02` |
| CRC-16 | calculé | `F1 BA` |

Soit **15 octets** au total. Le système répond par une trame ACK (`7F` · `00 2A` · nouveau n° · `02` · `03 F9` · CRC).

---

## 11. Simulation

| Responsabilité | Description | Réf. CDC |
|---|---|---|
| Générer des incidents | Type, localisation (Lyon/Villeurbanne), gravité, heure, à intervalles aléatoires et paramétrables | §2.3 |
| Faire évoluer les incidents | Aggravation, propagation, extinction au fil du temps | §2.3 |
| Transmettre les incidents | Deux modes, en proportion réglable : **déclaration directe par des opérateurs simulés** (UC01 via l'API, compte aux droits limités), ou **transmission à l'opérateur humain** sur l'interface de simulation, comme un appel, pour saisie dans l'App QG | §3.1 |
| Simuler les véhicules | **Simulateur de camions**, hors du module de simulation : programme sur PC relié en série à un micro:bit dédié, qui simule plusieurs véhicules. Positions, déplacements vers l'incident puis retour en caserne ; un seul micro:bit émetteur pour tous les véhicules simulés | §2.3, §4.2.1 |
| Simuler le terminal | Le simulateur de camions envoie aussi les trames STATUT (en route, sur place, fin) **par radio**, comme une vraie App Terrain, automatiquement ou via son interface testeur | §2.3 |
| Simuler les pompiers | Disponibilité, acceptation ou refus des alertes (avec délais et absences de réponse), demandes de renfort, comptes rendus et inscriptions aux missions planifiées, en passant par l'API de l'App Pompier comme un vrai pompier (UC21) | §2.3 |
| Interface de pilotage | Démarrer / arrêter, régler la fréquence des incidents, le nombre d'opérateurs simulés et leur proportion, le taux de présence et de réponse des pompiers, injecter un incident ou forcer une réponse à la main | ajout équipe |

**Principe (§3.1, version du 10/11 11:45) :** la simulation ne passe **que par les cas d'usage déjà prévus pour un usage normal** et n'écrit jamais directement en base. Les opérateurs simulés déclarent les incidents par l'API de l'App QG avec des comptes aux droits limités (le CDC autorise cet accès si les droits sont « clairement délimités ») ; le reste des incidents est transmis à l'opérateur humain, comme un appel. Les véhicules simulés (positions et statuts) passent par la radio, depuis le simulateur de camions et son micro:bit dédié ; les pompiers simulés passent par l'API de l'App Pompier en HTTPS. Le passage de la simulation à la réalité ne doit rien changer côté App QG (§4.1).

---

## 12. Scénarios de bout en bout

### 12.1 Incident

```mermaid
sequenceDiagram
    autonumber
    actor OP as Opérateur QG
    participant SYS as Système
    actor PA as Pompier d'astreinte
    actor EQ as Équipe véhicule (App Terrain)

    OP->>SYS: Déclare un incident (type, lieu, gravité)
    SYS->>SYS: Calcule la proposition
    SYS-->>OP: Propose véhicules + pompiers
    OP->>SYS: Valide la proposition
    par Engagement du véhicule
        SYS-)EQ: Ordre de mission (radio)
        EQ-)SYS: ACK (radio)
    and Mobilisation des pompiers
        SYS->>PA: Envoie une alerte (HTTPS)
        PA->>SYS: Accepte l'alerte (HTTPS)
        SYS-->>OP: Équipage constitué
    end
    EQ->>SYS: Statut « en route » (radio)
    loop Toutes les 10 s
        EQ-)SYS: Position GPS + capteurs (radio)
        SYS-->>OP: Mise à jour de la carte
    end
    EQ->>SYS: Statut « sur place » (radio)
    EQ->>SYS: Statut « fin » (radio)
    PA->>SYS: Compte rendu (App Pompier, HTTPS)
    SYS-->>OP: Intervention terminée, ressources libérées
    OP->>SYS: Clôture l'incident
```

### 12.2 Mission planifiée avec volontariat

```mermaid
sequenceDiagram
    autonumber
    actor OP as Opérateur QG
    participant SYS as Système
    participant DEC as Service décision
    actor PV as Pompiers volontaires (App Pompier)
    actor EQ as Équipe véhicule (App Terrain)

    OP->>SYS: Crée la mission (14/07, 18h–2h, lieu, 6 pompiers, 1 VSAV)
    OP->>SYS: « Notifier les pompiers volontaires »
    SYS-)PV: Notification (HTTPS)
    PV->>SYS: S'inscrivent (HTTPS)
    SYS-->>OP: Remplissage 4 / 6, puis 6 / 6
    SYS->>SYS: Quota atteint : inscriptions validées, mission Complète
    SYS-)PV: Confirmation (HTTPS)
    SYS->>DEC: Ressources retirées du pool d'urgence sur le créneau
    Note over SYS,DEC: Jour J, heure de début
    SYS-->>OP: Propose de lancer la mission
    OP->>SYS: Valide
    SYS->>SYS: Crée l'incident « Événement planifié » + intervention
    EQ->>SYS: Statuts en route, sur place, fin (radio)
    EQ-)SYS: Positions GPS (radio)
    SYS->>DEC: Ressources rendues au pool d'urgence
```

---

## 13. Exigences non fonctionnelles (rappel)

| Domaine | Exigence | Réf. CDC |
|---|---|---|
| Temps réel | Rafraîchissement de la carte en 2,5 s maximum (RG13) | §2.1.1 |
| Sécurité | Authentification et gestion des rôles (Keycloak pour l'App QG et l'App Pompier) ; échanges chiffrés (HTTPS, trames radio) ; bonnes pratiques OWASP Top 10 | §5.2 |
| Fiabilité | Faible sensibilité aux pertes radio (acquittement et renvoi des trames importantes, RG11) et aux coupures 4G passagères de l'App Pompier, cohérence des données, reprise après incident | §4.2.2, §5.2 |
| Réseau | L'App Terrain ne dépend que de la radio. L'App Pompier nécessite une couverture **4G** ; son fonctionnement sans 4G est hors périmètre. Un paquet radio fait 40 octets, dont 22 de données au plus (§10.2). | ajout équipe |
| Évolutivité | Types d'incidents et de véhicules paramétrables ; bascule simulation / réalité sans impact | §3.2, §4.1 |
| Langues | Applications et messages d'erreur en français et en anglais ; français par défaut | ajout équipe (28/12) |
| Qualité | Tests unitaires API/backend ; documentation d'installation, d'architecture et d'utilisation | §5.1 |

---

## 14. Décisions prises

| # | Question | Décision (10/11/2026) |
|---|---|---|
| 1 | Les incidents simulés sont-ils saisis par l'opérateur ou injectés automatiquement ? | 10/11 : saisis par l'opérateur uniquement. **Revu le 10/12** : une partie est déclarée par des **opérateurs simulés** via l'API (UC01, droits limités), le reste est transmis à l'opérateur humain (décision 19) |
| 2 | Délai avant qu'une alerte sans réponse soit considérée comme refusée ? | 2 minutes (RG08) |
| 3 | Fréquence d'envoi des positions GPS ? | 10 secondes (RG10) |
| 4 | L'App Pompier est-elle dans le périmètre de la démo de mi-parcours ? | Oui (UC07 et UC08 passent en Must) |
| 5 | Plannings d'astreinte ou simple disponibilité ? | Simple disponibilité, pas de planning |
| 6 | Intégration de données externes (météo, trafic Grand Lyon) ? | Bonus, à voir plus tard |
| 7 | Gestion des jauges des véhicules ? | Non, hors périmètre (RG04) |
| 8 | Délai d'affichage temps réel sur la carte ? | 2,5 secondes maximum (RG13) |
| 9 | Guidage vers l'intervention (bouton « Y aller » vers Maps / Waze) ? | Abandonné le 10/11 faute de données mobiles sur le terminal. **Repris le 09/12** sur l'App Pompier, qui a la 4G (décision 17). |

| # | Question | Décision (09/12/2026) |
|---|---|---|
| 10 | Par quel canal passent les interactions des pompiers ? | **HTTPS** sur 4G, uniquement depuis l'App Pompier (téléphone personnel, Keycloak) : alerte, acceptation, renfort, compte rendu, inscriptions |
| 11 | Par quel canal passent le suivi et les statuts du véhicule ? | **Radio** (micro:bit), l'App Terrain est 100 % radio : positions GPS, capteurs, télémétrie, statuts (en route, sur place, fin, disponible), ordre de mission |
| 12 | Que se passe-t-il sans 4G ? | L'App Pompier ne fonctionne pas, c'est hors périmètre. Le véhicule reste suivi par radio. |
| 13 | Faut-il planifier des interventions à l'avance ? | Oui : missions planifiées avec volontariat (UC17 à UC20) |
| 14 | Qui peut s'inscrire à une mission planifiée ? | Tous les pompiers, d'astreinte ou non, prévenus par le bouton « Notifier les pompiers volontaires » |
| 15 | Quand le quota est atteint ? | Inscriptions validées automatiquement, mission fermée aux inscriptions (RG21) |
| 16 | Les moyens réservés restent-ils disponibles pour l'urgence ? | Non, ils sont retirés du pool d'urgence sur le créneau ; le service de décision en tient compte (RG18) |
| 17 | Où se trouve le bouton « Y aller » ? | Sur l'App Pompier : il ouvre Maps / Waze vers la caserne ou le lieu de l'intervention (UC07) |
| 18 | Format des trames radio ? | Trames binaires de 32 octets maximum : type, ID radio, n° de séquence, longueur, données, CRC-16 (§10.2). À figer en STG. **Revu le 11/12** : paquet radio de 40 octets, 22 octets de données au plus (choix C22) |
| 19 | Comment la simulation transmet-elle les incidents ? | Comme s'il y avait plusieurs opérateurs : des opérateurs simulés en déclarent une partie via l'API, le reste est transmis à l'opérateur humain pour saisie (UC15) |
| 20 | La simulation simule-t-elle les pompiers ? | Oui, c'est obligatoire (UC21, Must) : disponibilité, alertes, renforts, comptes rendus, inscriptions, via l'API de l'App Pompier |
| 21 | Où se fait le chiffrement radio ? | Sur les micro:bit (embarqué et serveur) ; l'App Terrain, la passerelle et le backend manipulent des trames en clair (STG, choix C23) |

| # | Question | Décision (11/12/2026, avec les enseignants) |
|---|---|---|
| 22 | Qui simule les véhicules ? | Un **simulateur de camions** distinct du module de simulation : un programme sur PC relié en série à un micro:bit dédié, qui simule plusieurs véhicules. Ses trames suivent la même chaîne que celles d'un vrai véhicule ; le backend ne fait pas la différence (UC16, §11). Réalisé par l'équipe IoT. Le module de simulation garde les incidents, les opérateurs et les pompiers simulés |

| # | Question | Décision (22/12/2026, revue du modèle de données) |
|---|---|---|
| 23 | Que devient un véhicule annulé en route ? | Il passe en **Retour**, puis **Disponible** à la caserne (RG23) |
| 24 | « Réservé » est-il un état des véhicules et des pompiers ? | Non. Il se déduit du créneau de la mission planifiée. Stocké, il pouvait rester bloqué si la mission était annulée ou jamais lancée (§7.3, §7.4) |
| 25 | Un départ sans équipage minimum est-il bloqué ? | Non : avertissement au QG, sans confirmation. Quand la trame arrive, le véhicule est déjà parti (RG09) |
| 26 | Quand part l'ordre de mission ? | À la validation, en même temps que les alertes, sans attendre l'équipage (§12.1). Tranche l'écart entre UC04 et le §12.1 |
| 27 | Quand un incident est-il résolu ? | Quand plus rien n'est en cours, à valider ou en attente (RG25). Si toutes ses interventions ont été annulées, il revient en attente de validation |
| 28 | Que déclenche une aggravation ? | Une proposition complémentaire si l'incident est en cours de traitement, un nouveau calcul sinon (RG26) |
| 29 | Comment nomme-t-on chaque élément ? | Un seul nom, celui du glossaire (§2). Le statut « Mobilisation » de l'intervention devient **Engagée**, le statut « Engagé » du pompier devient **Mobilisé** (jalon, points 1 et 2) |
