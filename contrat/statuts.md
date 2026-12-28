# Codes et statuts

Valeurs échangées entre les services. Source : `docs/schema-base-de-donnees.md` §3 et SFD §10.2. L'API utilise les **noms** en majuscules, la radio les **nombres**.

## Véhicule

| Code radio | Bouton de l'App Terrain | Statut du véhicule dans l'API |
| --- | --- | --- |
| | (affecté à une intervention) | `ENGAGE` |
| `1` | Départ | `EN_ROUTE` |
| `2` | Sur place | `SUR_PLACE` |
| `3` | Fin d'intervention | `RETOUR` |
| `4` | Disponible en caserne | `DISPONIBLE` |
| `5` | Indisponible (panne) | `INDISPONIBLE` |

## Incident et intervention

| Objet | Statuts |
| --- | --- |
| Incident | `SIGNALE`, `EN_ATTENTE_VALIDATION`, `EN_COURS_TRAITEMENT`, `RESOLU`, `CLOS`, `ANNULE` |
| Intervention | `PROPOSEE`, `ENGAGEE`, `EN_COURS`, `SUR_PLACE`, `TERMINEE`, `REJETEE`, `ANNULEE` |

L'App Pompier ne voit jamais une intervention `PROPOSEE` ni `REJETEE` : aucun pompier n'y est mobilisé.

**Gravité** : `1` faible, `2` moyenne, `3` forte.

## Type d'incident

Un octet dans l'ORDRE DE MISSION. L'App Terrain n'a que la radio : elle doit embarquer ce tableau.

| Code radio | Code dans l'API | Libellé |
| --- | --- | --- |
| `0` | `EVENEMENT_PLANIFIE` | Événement planifié |
| `1` | `INCENDIE_HABITATION` | Incendie d'habitation |
| `2` | `SECOURS_PERSONNE` | Secours à personne |
| `3` | `ACCIDENT_ROUTE` | Accident de la route |
| `4` | `FEU_VEGETATION` | Feu de végétation |
| `5` | `OPERATION_DIVERSE` | Inondation / opération diverse |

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
| Pompier | `INDISPONIBLE`, `DISPONIBLE`, `ALERTE`, `MOBILISE` |
| Alerte | `ENVOYEE`, `ACCEPTEE`, `REFUSEE`, `EXPIREE` (2 minutes sans réponse), `ANNULEE` |
| Demande de renfort | `EN_ATTENTE`, `ACCEPTEE`, `REFUSEE` |
| Mission planifiée | `OUVERTE`, `COMPLETE`, `EN_COURS`, `TERMINEE`, `ANNULEE` (`BROUILLON` n'est pas visible des pompiers) |
| Inscription | `INSCRIT`, `VALIDEE`, `DESINSCRIT`, `ANNULEE`, `HONOREE` |

## Évolution

Un nouveau statut peut être ajouté. Un programme qui reçoit une valeur inconnue l'affiche telle quelle, sans planter.
