# Codes et statuts

Valeurs échangées entre les services. Source : `docs/schema-base-de-donnees.md` §3 et SFD §10.2. L'API utilise les **noms** en majuscules, la radio les **nombres**.

## Véhicule

| Code radio | Bouton de l'App Terrain | Statut du véhicule dans l'API |
| --- | --- | --- |
| | (affecté à une intervention) | `DISPATCHED` |
| `1` | Départ | `EN_ROUTE` |
| `2` | Sur place | `ON_SITE` |
| `3` | Fin d'intervention | `RETURNING` |
| `4` | Disponible en caserne | `AVAILABLE` |
| `5` | Indisponible (panne) | `UNAVAILABLE` |

## Incident et intervention

| Objet | Statuts |
| --- | --- |
| Incident | `REPORTED`, `AWAITING_VALIDATION`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`, `CANCELLED` |
| Intervention | `PROPOSED`, `DISPATCHED`, `IN_PROGRESS`, `ON_SITE`, `COMPLETED`, `REJECTED`, `CANCELLED` |

L'App Pompier ne voit jamais une intervention `PROPOSED` ni `REJECTED` : aucun pompier n'y est mobilisé.

**Gravité** : `1` faible, `2` moyenne, `3` forte.

## Type d'incident

Un octet dans l'ORDRE DE MISSION. L'App Terrain n'a que la radio : elle doit embarquer ce tableau.

| Code radio | Code dans l'API | Libellé |
| --- | --- | --- |
| `0` | `PLANNED_EVENT` | Événement planifié |
| `1` | `HOUSE_FIRE` | Incendie d'habitation |
| `2` | `MEDICAL_ASSISTANCE` | Secours à personne |
| `3` | `ROAD_ACCIDENT` | Accident de la route |
| `4` | `WILDFIRE` | Feu de végétation |
| `5` | `MISCELLANEOUS_OPERATION` | Inondation / opération diverse |

🤝 Ces numéros sont une proposition : la première migration du backend les reprend. L'administrateur peut ajouter des types ; pour un code absent du tableau, l'App Terrain affiche « Type n° X ».

## Capteurs

| Code radio | Mesure | Unité | Valeur affichée |
| --- | --- | --- | --- |
| `1` | Niveau d'eau | % | valeur brute |
| `2` | Carburant | % | valeur brute |
| `3` | Température moteur | °C | valeur brute |
| `4` | Tension batterie | V | valeur brute ÷ 100 |

## Pompier

| Objet | Statuts |
| --- | --- |
| Pompier | `UNAVAILABLE`, `AVAILABLE`, `ALERTED`, `MOBILIZED` |
| Alerte | `SENT`, `ACCEPTED`, `DECLINED`, `EXPIRED` (2 minutes sans réponse), `CANCELLED` |
| Demande de renfort | `PENDING`, `ACCEPTED`, `DECLINED` |
| Mission planifiée | `OPEN`, `FULL`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED` (`DRAFT` n'est pas visible des pompiers) |
| Inscription | `REGISTERED`, `CONFIRMED`, `WITHDRAWN`, `CANCELLED`, `FULFILLED` |

## Évolution

Un nouveau statut peut être ajouté. Un programme qui reçoit une valeur inconnue l'affiche telle quelle, sans planter.
