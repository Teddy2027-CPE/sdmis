# Cas d'usage : vue d'ensemble

Synthèse des 21 cas d'usage du SFD v0.9 (22/12/2026), regroupés par acteur. Le détail de chaque cas (scénarios alternatifs, préconditions, règles) reste dans `SFD.md`, qui fait foi.

Priorités MoSCoW : **Must** = obligatoire, **Should** = important, **Could** = bonus.

## Opérateur QG (App QG)

| UC | Cas d'usage | Ce que fait le système | Priorité |
| --- | --- | --- | --- |
| UC01 | Déclarer un incident | Type, localisation (adresse ou clic sur la carte), gravité, description. Signale un incident proche du même type pour éviter un doublon. | Must |
| UC02 | Superviser sur la carte | Incidents (pictogramme par type, couleur par gravité), véhicules (couleur par statut), casernes, missions à venir. Mise à jour en 2,5 s maximum (RG13). Véhicule engagé sans position depuis 60 s : grisé, « position ancienne ». Connexion perdue : bandeau « Déconnecté » et reconnexion automatique. | Must |
| UC03 | Valider ou ajuster la proposition | Validation en un clic, ou ajout / retrait de véhicules avant validation. Sans ressource adaptée : proposition des plus proches, même partiellement adaptées. | Must |
| UC04 | Affecter des ressources manuellement | Véhicules disponibles, compatibles en tête. Les véhicules réservés pour une mission planifiée n'apparaissent pas (RG18). Véhicule engagé entre-temps par un autre opérateur : validation refusée pour ce véhicule. | Must |
| UC05 | Décider d'un renfort | Sur demande du terrain ou à l'initiative de l'opérateur ; proposition complémentaire à valider. | Should |
| UC06 | Clôturer un incident | Récapitulatif, note de clôture facultative, passage à Clos. Fausse alerte ou doublon avant intervention : Annulé, avec un motif. | Must |
| UC14 | Consulter l'historique | Filtres (période, type, gravité, caserne, statut final), chronologie, trajet des véhicules. Export CSV en bonus. | Could |
| UC17 | Créer une mission planifiée | Titre, créneau, lieu, description, nombre de pompiers voulus, véhicules à réserver (facultatifs, libres sur le créneau : RG19). | Should |
| UC18 | Notifier les pompiers volontaires | Notification à tous les pompiers, d'astreinte ou non ; taux de remplissage affiché (« 4 / 6 »). | Should |
| UC20 | Lancer la mission le jour J | Création d'un incident « Événement planifié » et de son intervention avec les ressources réservées, sans calcul de proposition. | Should |

## Administrateur (App QG)

| UC | Cas d'usage | Ce que fait le système | Priorité |
| --- | --- | --- | --- |
| UC12 | Gérer les référentiels | Casernes, véhicules (ID radio unique de 1 à 65 534, réel ou simulé), types de véhicules (équipage minimum), types d'incidents (moyens par gravité). Pris en compte aussitôt, sans modifier le code (RG14). Un élément utilisé ne se supprime pas : il se désactive. | Must |
| UC13 | Gérer les comptes | Création dans Keycloak, mot de passe initial à changer. Comptes désactivés, jamais supprimés. Comptes techniques aux droits limités (passerelle, opérateurs et pompiers simulés). | Should |
| UC14 | Consulter l'historique | Comme pour l'opérateur. | Could |

## Pompier (App Pompier, téléphone personnel, 4G / HTTPS)

| UC | Cas d'usage | Ce que fait le système | Priorité |
| --- | --- | --- | --- |
| UC07 | Recevoir et accepter une alerte | Alerte avec type, adresse, caserne, véhicule. Refus ou pas de réponse en 2 min (RG08) : le pompier disponible suivant est alerté. Bouton « Y aller » : ouvre Maps ou Waze. | Must |
| UC08 | Se déclarer disponible / indisponible | Impossible pendant un créneau de mission où il est inscrit, ou s'il est alerté ou mobilisé. | Must |
| UC05 | Demander un renfort | Type de moyens et message court pour l'opérateur ; réponse renvoyée sur l'App Pompier. | Should |
| UC11 | Transmettre un compte rendu | Texte court (bilan, victimes, besoin), possible jusqu'à la clôture de l'incident. | Could |
| UC19 | S'inscrire à une mission planifiée | Refus si une autre mission chevauche le créneau (RG20) ou si la mission vient d'être complétée. Quota atteint : inscriptions validées et mission fermée (RG21). | Should |

## Équipe véhicule (App Terrain, 100 % radio)

| UC | Cas d'usage | Ce que fait le système | Priorité |
| --- | --- | --- | --- |
| UC09 | Signaler le départ et l'arrivée | Boutons « Départ » et « Sur place » (trame STATUT). Positions GPS et capteurs envoyés toutes les 10 s. Trame non acquittée : renvoi automatique (RG11). | Must |
| UC10 | Signaler la fin d'intervention | Véhicule en Retour, puis Disponible à la caserne. Intervention Terminée quand tous les véhicules ont fini. | Must |

## Simulation

La simulation n'a pas de cas d'usage propre dans le système : elle joue les autres acteurs.

| UC | Cas d'usage | Ce que fait la simulation | Priorité |
| --- | --- | --- | --- |
| UC15 | Générer et faire évoluer des incidents | Incidents à intervalles aléatoires dans Lyon / Villeurbanne ; aggravation, propagation, extinction. | Must |
| UC16 | Simuler les véhicules | **Simulateur de camions** (programme sur PC relié en série à un micro:bit dédié, équipe IoT), qui simule plusieurs véhicules à la fois. Trames POSITION toutes les 10 s, acquittement des ordres de mission, statuts en route / sur place / fin / disponible. Pilotage manuel, perte de trames ou panne au choix du testeur. | Must |
| UC21 | Simuler les pompiers | Disponibilité, réponse aux alertes (parfois aucune), renforts, comptes rendus, inscriptions aux missions. | Must |

## Le parcours principal

L'opérateur déclare (UC01), le système propose, l'opérateur valide (UC03) ou affecte à la main (UC04), les pompiers acceptent (UC07), le véhicule signale départ, arrivée et fin par radio (UC09, UC10), l'opérateur clôture (UC06). Le reste (renforts, comptes rendus, missions planifiées, historique, administration, simulation) se greffe autour.

Ajouts de l'équipe par rapport au cahier des charges : l'App Pompier (UC07, UC08) et les missions planifiées (UC17 à UC20).

## Règles de gestion clés

| Règle | Contenu |
| --- | --- |
| RG02 à RG05 | Proposition : véhicules compatibles avec le type d'incident, disponibles, les plus proches, sans vider une caserne si une autre peut répondre. |
| RG06 | Aucune intervention sans validation de l'opérateur. |
| RG07 | Nombre de véhicules selon la gravité. |
| RG08 | Alerte sans réponse en 2 minutes = refus. |
| RG09 | Un véhicule doit partir avec son équipage minimum ; sinon, avertissement au QG. |
| RG11 | Renvoi des trames non acquittées (3 renvois au plus), doublons traités une seule fois. |
| RG13 | 2,5 s maximum entre la réception d'une information et son affichage. |
| RG18 | Ressources d'une mission planifiée retirées du pool d'urgence sur tout le créneau. |

## Comment la simulation accède au système

Décisions 19 et 20 du SFD (10/12/2026), reprises dans la règle 3 de `AGENTS.md` :

- les véhicules simulés passent par la radio, depuis le simulateur de camions relié en série à un micro:bit dédié (décision du 11/12) ;
- des opérateurs simulés déclarent une partie des incidents par l'API de l'App QG, avec un compte qui ne peut que déclarer des incidents et modifier la gravité des siens ; le reste est affiché à l'opérateur humain, qui le saisit ;
- les pompiers simulés passent par l'API de l'App Pompier, avec des comptes de pompier ordinaires ;
- la simulation n'écrit jamais en base.

Le CDC §3.1 autorise cet accès si les droits sont « clairement délimités ».

Encore à aligner : le support de présentation, qui décrit encore une simulation sans accès à l'API.
