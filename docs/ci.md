# Vitesse de la CI

Ce que fait la CI et ses règles : [`CONTRIBUTING.md`](../CONTRIBUTING.md). Ici : comment elle reste rapide, et ce qu'on a choisi de ne pas faire.

**Principe : on mesure avant d'optimiser.** Objectif : moins de 5 minutes par pull request. Au-delà, on revient à ce tableau.

## Ce qui est en place

| Optimisation | Effet |
| --- | --- |
| Jobs en parallèle | Une erreur de style se voit en moins de 30 s, sans attendre les tests |
| Dossiers modifiés seulement | Une pull request de documentation ne lance aucun test |
| Modules Java touchés seulement | Un changement dans `backend` ne lancera pas les tests de `decision` ni de `simulation`. Un changement dans `common` ou dans les migrations lance tout, une fusion aussi |
| Cache Maven | Les dépendances ne sont pas téléchargées à chaque fois |
| Clones partiels | Un job ne télécharge que les dossiers et les commits utiles |
| Passage précédent annulé | Un nouveau push arrête la CI devenue inutile |
| Contrôle avant push (`.githooks/pre-push`) | Le style Java est vérifié sur le poste, avant la CI |

## Ce qu'on a écarté

| Idée | Pourquoi pas ici | Quand y revenir |
| --- | --- | --- |
| Répartir les tests en groupes selon leur durée | **Essayé et mesuré plus lent** (ci-dessous) | Quand les tests durent plusieurs minutes sans compter le démarrage |
| Choisir les tests un par un selon le code modifié | Les tests d'intégration démarrent toute l'application : presque tous sont concernés, et en oublier un coûte plus cher que le gain | Avec beaucoup plus de tests unitaires |
| oxlint à la place d'ESLint | L'App QG n'a pas encore de code, et ESLint a des règles pour les templates Angular | Si ESLint devient lent |
| Autre vérificateur de types que celui d'Angular | Le compilateur d'Angular contrôle aussi les templates | Pas prévu |

### L'essai de répartition

138 tests, mesures du 28/12 sur les machines de GitHub, quand tout se lance :

| Version | Durée totale |
| --- | --- |
| Un seul job Java, style compris | 1 min 42 |
| Deux groupes de tests équilibrés, puis couverture rassemblée | 2 min 10 et 2 min 13 |
| **Version gardée** : style à part, tests ensemble | **1 min 30 et 1 min 39** |

Chaque groupe démarrait sa propre base PostgreSQL et son propre Spring. Ce démarrage est plus long que les tests eux-mêmes, donc le payer deux fois coûte plus que ce que la répartition rapporte. L'essai reste dans l'historique (commit `a2f27f1`).
