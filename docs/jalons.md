# Jalons et livrables

Source : [page du module](https://cpe.yosko.net/4irc-projet/presentation.html) (Yannick Joly). En cas de changement, cette page fait foi.

## Jalons

| Séances | Dates | Phase | Objectif | Version Git |
| --- | --- | --- | --- | --- |
| 1–2 | 10/11/2026 matin, 24/11/2026 matin | Analyse du cahier des charges | Appropriation du sujet | — |
| 2–3 | 24/11/2026 matin, 09/12/2026 après-midi | **Jalon : pré-validation fonctionnelle** | Périmètre fonctionnel des différents systèmes, pistes d'architecture | — |
| 4–5 | 10/12/2026 après-midi, 11/12/2026 matin | **Jalon : validation d'architecture** | Choix techniques et architecture d'ensemble (diagrammes, interactions, protocoles). Retours : [`jalon-validation.md`](jalon-validation.md) | — |
| 6–7 | 11/12/2026 après-midi, 04/01/2027 matin | Prototype initial (POC) | Première intégration : flux simulé complet entre l'émetteur, la passerelle et l'application SDMIS | `v0.1.0` |
| 8–12 | 04 au 07/01/2027 | Réalisation de la CI et du MVP | — | — |
| 13–14 | 07/01/2027 après-midi, 08/01/2027 matin | **Jalon : démonstration de mi-parcours** | Prototype intégré démontrable ; discussion des choix finaux et des correctifs | `v0.2.0` |
| 15–18 | 08 au 14/01/2027 | Réalisation | — | — |
| 19–20 | 15/01/2027 | **Jalon : démonstration finale** | Présentation complète du système, justification des choix techniques, retour critique | `v1.0.0` |

Les versions suivent [`CONTRIBUTING.md`](../CONTRIBUTING.md) : un tag sur `main` à chaque démonstration.

### Jalons internes

Fixés par l'équipe le 22/12, en plus du calendrier du module, pour que personne n'attende une autre équipe :

| Date | Jalon | Objectif |
| --- | --- | --- |
| 30/12/2026 | Contrats figés | Format des trames et routes de l'API décidés ; sans réponse, la proposition s'applique |
| 06/01/2027 au soir | Livraison de la mi-parcours | Une nuit pour assembler avant la démonstration |
| 12/01/2027 | Fonctions complètes | Toutes les fonctions du SFD intégrées |
| 13/01/2027 au soir | Fin des nouveautés | Corrections et répétitions seulement jusqu'au 15/01 |

## Livrables

| Livrable | Quand | Contenu | Dans le dépôt |
| --- | --- | --- | --- |
| Spécifications fonctionnelles détaillées (SFD) | Premier jet aux séances 2–3, version « finale » aux séances 4–5 | Fonctionnalités, acteurs, cas d'usage | [`SFD.md`](SFD.md) |
| Spécifications techniques générales (STG) | Séances 4 et 5 | Architecture, technologies et protocoles, communications, sécurité, schémas utiles (classes, base de données…) | [`STG.md`](STG.md) |
| Code source | Dépôt partagé avec les enseignants dès sa mise en place | Code, pipelines, instructions de déploiement | Ce dépôt |
| Application fonctionnelle | Démo de mi-parcours (séances 13–14), démo finale (séances 19–20) | Démonstration et revue du code et de l'infrastructure | — |

Selon nos choix, d'autres livrables sont attendus :

| Livrable | Dans le dépôt |
| --- | --- |
| Documentation technique (API, manuel de déploiement) | [`installation.md`](installation.md), `contrat/openapi.yaml` |
| Protection et robustesse de la solution | [`STG.md`](STG.md) §6, §7 et §10 |
| Documentation utilisateur | À écrire |

Le cahier des charges (§5.1) demande aussi une documentation d'architecture, des tests unitaires de l'API et du backend, et un tableau des charges (licences, serveurs, coûts des API).
