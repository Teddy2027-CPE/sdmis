# Jalon de validation de la conception : retours du jury

**Date :** 11/12/2026
**Équipe :** Teddy2027

Ce document garde la trace des retours du jury et de ce qu'ils impliquent. Rien n'est encore corrigé dans les spécifications : chaque point renvoie à ce qu'il faudra reprendre.

## Retour général

Bonne appropriation du sujet. Les ajouts non demandés (missions planifiées, App Pompier) sont jugés pertinents et proches de la réalité, mais ils ajoutent de la complexité à maîtriser.

## Points à approfondir

| # | Sujet | Retour du jury | À reprendre |
| --- | --- | --- | --- |
| 1 | Ordre des événements | Bien distinguer la mobilisation des pompiers (alerte, acceptation) de l'engagement du camion (ordre de mission), sans les mélanger | SFD : UC03, UC07, §7.3, §12.1 |
| 2 | Vocabulaire | Tenir un glossaire avec la définition exacte de chaque terme (mobilisation des pompiers, engagement du camion, ordre de mission, affectation…), pour ne pas les confondre dans les specs, les cycles de vie et le code | SFD §2 |
| 3 | Priorités POC / MVP | L'App Pompier n'a pas besoin d'être fonctionnelle tout de suite. Dans le parcours d'un incident (slide 17), on peut d'abord contourner l'alerte Firebase et l'acceptation | Périmètre du POC |
| 4 | Cycles de vie | Revoir l'ordre des changements de statut et ce qui provoque chacun, en séparant ce qui concerne les pompiers de ce qui concerne le camion | SFD §7 |
| 5 | Acquittement radio (slide 15) | Un ACK géré par nous est jugé cohérent. Mais renvoyer une trame (flèche 3), c'est techniquement du rejeu, alors qu'on annonce une protection anti-rejeu. Il faut un mécanisme qui distingue un renvoi légitime d'un rejeu malveillant | STG §4.3, §4.4 |
| 6 | Clés par camion | Expliquer comment les clés des camions sont dérivées d'une clé principale, et comment la passerelle reconnaît chaque clé de camion | STG §4.3 |
| 7 | Tunnel IPsec | Idée d'un tunnel entre la passerelle et le serveur, à approfondir | `docs/tunnel-passerelle.md` |
| 8 | « Sonnerie » de la base | Expliquer le fonctionnement de LISTEN/NOTIFY, et préciser si c'est une fonction de PostgreSQL ou de PostGIS | STG §3.5 |
| 9 | Simulation | Pas assez détaillée à l'oral ni dans les slides. Préciser comment elle se connecte au système (API ou non), ce qu'elle simule exactement (véhicules et passerelle, opérateurs du QG, App Pompier), et si elle fait plus que ces systèmes réels ou les imite seulement. Le jury attend des ajouts intéressants, comme pour les autres parties | SFD §11, UC15, UC16, UC21 ; STG |
| 10 | Diagramme de cas d'utilisation | Il manque un diagramme de cas d'utilisation complet, avec tous les acteurs | SFD §5.1 |
| 11 | Modèle de données | Il manque un modèle de données | STG §5.2 |

## Décision prise avec les enseignants après le jalon

- **Simulation des camions sortie du module de simulation** : la partie qui fait vivre les camions simulés quitte le module `simulation` existant et passe côté micro:bit, où elle simule plusieurs camions en même temps. Le module `simulation` garde le reste : incidents, opérateurs et pompiers simulés.
- **Un programme sur PC, relié en série à un troisième micro:bit**, simule plusieurs camions. Ce micro:bit gère la liaison radio avec le micro:bit serveur pour tous les camions simulés, en plus du micro:bit embarqué (camion réel) et du micro:bit serveur.
- **Même chemin que les camions réels** : les trames des camions simulés suivent la même chaîne (micro:bit, chiffrement, micro:bit serveur, passerelle, backend). Le backend ne fait pas la différence entre un camion simulé et un camion réel.
- **Ce qu'elle simule** (UC16) : l'envoi des positions toutes les 10 s, la réception et l'acquittement des ordres de mission, les statuts (en route, sur place, fin) et le trajet de chaque camion.
- **Réalisée par Théo Bazin**, côté IoT.

Reporté le 11/12 dans le README, les `AGENTS.md`, le SFD v0.8 (UC16, §3, §11, décision 22) et la STG : simulation des camions par Théo (IoT, `iot/`), reste de la simulation par l'équipe Web (`java/simulation`).

## Constats après relecture du SFD

**Point 1 :** l'ordre n'est écrit que dans le diagramme de séquence (§12.1) : validation, alerte des pompiers, acceptation, équipage constitué, ordre de mission au camion, puis statuts. Pour une mission planifiée (§12.2), les pompiers sont inscrits à l'avance et le camion réservé : pas d'alerte ni d'acceptation.

Deux trous restaient (traités le 22/12 dans le SFD v0.9 : UC07 2c, RG09, §12.1) :

- UC03 et le cycle de vie du véhicule (§7.3) passent le camion en « Engagé » dès la validation, avant que l'équipage soit constitué, alors que RG09 interdit le départ sans équipage minimum.
- Rien n'est prévu si l'équipage n'est jamais complet (tous les pompiers refusent ou ne répondent pas) : RG08 alerte seulement le pompier suivant.

**Point 2 :** le glossaire (§2) existe, mais ne définit ni mobilisation, ni engagement, ni ordre de mission, ni affectation, ni équipage, ni réservation. La mission planifiée y est définie comme une « Mobilisation prévue », alors que « Mobilisation » est aussi un statut de l'intervention (§7.2).

**Point 5 :** réponse dans la STG §4.4 (renvoi rechiffré avec l'heure du moment, source de l'heure), à valider par l'équipe IoT. Reste la taille de la fenêtre d'acceptation.

**Point 6 :** principe dans la STG §4.3 (clé maître, ID radio en clair). Reste la fonction de dérivation, par l'équipe IoT (#16).

**Point 9 :** traité le 28/12 dans la STG v0.3 (§3.4) : connexion au système, ce qui est simulé, ce que la simulation apporte de plus.

**Point 10 :** le SFD a un diagramme de cas d'utilisation par acteur (§5.1), mais aucun qui les réunit tous. Traité le 28/12 dans le SFD v0.10 : vue d'ensemble au début du §5.1.

**Point 11 :** le schéma de la base est dans `docs/schema-base-de-donnees.md` (modèle conceptuel présentable en §2.1 et `docs/modele-conceptuel-donnees.png`, modèle physique ensuite). C'est la seule référence ; la STG §5.2 y renvoie. Reste à l'ajouter à la présentation.

**Point 8 :** `LISTEN/NOTIFY` est une fonction native de PostgreSQL (depuis la version 9.0). PostGIS, l'extension géographique, n'y est pour rien.

## Informations transmises par les enseignants

- **Chiffrement radio :** il doit être fait sur les micro:bit. C'est déjà notre choix (SFD, décision 21 ; STG, choix C23).
- **App Terrain :** les données automatiques du camion (position, capteurs, télémétrie) passent obligatoirement par radio. Les échanges humains de l'App Terrain (fin d'intervention, destination, renfort) peuvent passer par le canal de notre choix. Notre conception, avec une App Terrain 100 % radio, reste valable ; faire passer ces échanges par Internet est une option à discuter en équipe.
- Ces deux points seront corrigés dans le sujet.
