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
| oxlint pour l'App QG | Moins d'une seconde, dans un job à part : une erreur de style se voit sans attendre la construction |
| Contrôle avant push (`.githooks/pre-push`) | Le style Java, oxlint et les types de l'App QG sont vérifiés sur le poste, avant la CI |

## Ce qu'on a écarté

| Idée | Pourquoi pas ici | Quand y revenir |
| --- | --- | --- |
| Répartir les tests en groupes selon leur durée | **Essayé et mesuré plus lent** (ci-dessous) | Quand les tests durent plusieurs minutes sans compter le démarrage |
| Choisir les tests un par un selon le code modifié | Les tests d'intégration démarrent toute l'application : presque tous sont concernés, et en oublier un coûte plus cher que le gain | Avec beaucoup plus de tests unitaires |
| Toutes les règles d'oxlint | Certaines interdisent `async` ou `?.`. On garde les erreurs, le code suspect et la performance | Pas prévu |
| `bun check` à la place du compilateur d'Angular | Seul, il ne voit pas les erreurs dans les templates (ci-dessous) | Utilisé en plus du compilateur, avant un push |
| `angular-check` : `bun check` avec les templates | Trop jeune, et `ng build` les vérifie déjà (ci-dessous) | Si `ng build` devient lent et que l'outil a mûri |

### L'essai de répartition

138 tests, mesures du 28/12 sur les machines de GitHub, quand tout se lance :

| Version | Durée totale |
| --- | --- |
| Un seul job Java, style compris | 1 min 42 |
| Deux groupes de tests équilibrés, puis couverture rassemblée | 2 min 10 et 2 min 13 |
| **Version gardée** : style à part, tests ensemble | **1 min 30 et 1 min 39** |

Chaque groupe démarrait sa propre base PostgreSQL et son propre Spring. Ce démarrage est plus long que les tests eux-mêmes, donc le payer deux fois coûte plus que ce que la répartition rapporte. L'essai reste dans l'historique (commit `a2f27f1`).

### L'essai de `bun check`

Application Angular 22 neuve, sur le serveur de développement, le 28/12 :

| | `bun check` | `ngc` (compilateur d'Angular) |
| --- | --- | --- |
| Durée | 0,1 à 0,2 s | 4 à 5 s |
| Erreur de type dans un fichier `.ts` | Vue | Vue |
| Erreur de type dans un template HTML | **Pas vue** | Vue |

`ng build` contrôle déjà les deux. Remplacer le compilateur laisserait donc passer des erreurs.

## Contrôles de l'App QG

| Quand | Contrôles |
| --- | --- |
| Dans la CI (en place) | oxlint, Prettier, `ng build` (types du code et des templates) et les tests |
| Avant un push (en place) | oxlint et `bun check` (types du code, sans les templates), seulement si l'App QG a changé |

### Les templates HTML : ce qui existe

Recherche du 28/12 :

- **[`angular-check`](https://github.com/absolutejs/angular-check)** transforme les templates en TypeScript avec le compilateur d'Angular, puis les fait vérifier par `bun check`. Son auteur annonce 9 s au lieu de 21 s sur un projet de 337 composants. **Nous ne l'avons pas essayé.** Créé en novembre 2026, version 0.1.3, un seul mainteneur.
- **[`contentMappers`](https://bun.com/docs/runtime/check)** permet à `bun check` de lire d'autres fichiers que le TypeScript, comme ceux de Vue ou Svelte. Rien trouvé pour Angular.
- **[Angular prépare un compilateur basé sur TypeScript 7](https://blog.angular.dev/an-update-on-angulars-typescript-7-powered-compiler-9619a35e2b0a)** : à suivre, il pourrait rendre ces outils inutiles.
- **oxlint ne lit pas les templates.** Pour contrôler leur accessibilité, la solution courante est d'ajouter ESLint pour les seuls fichiers HTML, avec `angular-eslint`.
