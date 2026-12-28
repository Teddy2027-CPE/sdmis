# Contribuer au projet

Règles communes à toute l'équipe, humains comme agents IA.

## Règles d'équipe

- **Pas de push direct sur `main` ni sur `develop`** : tout passe par une pull request. Elle demande une approbation, mais **son auteur peut la fusionner lui-même** s'il n'a pas de relecteur disponible. Une relecture reste conseillée quand le changement touche une autre équipe (`contrat/`, migrations de la base).
- **Un changement transverse tient dans une seule pull request** (par exemple migration + backend + service de décision, ou contrat + code).
- **Contrat d'abord** : un changement qui touche une route utilisée par l'équipe Mobile ou le format des trames modifie `contrat/` dans la même pull request, avant le code.
- **Tests avec chaque changement de code** : on ajoute ou adapte les tests, et on lance ceux du dossier modifié avant d'ouvrir la pull request.
- **Chaque texte affiché existe en français et en anglais**, dans la même pull request ; jamais de texte en dur dans le code ([`docs/architecture.md`](docs/architecture.md) §2).
- **Aucun secret en clair dans le dépôt** : mots de passe, secrets Keycloak, clés radio et comptes de service sont chiffrés avec dotenvx (voir « Secrets »). On tient `.env.example` à jour.
- **Documentation en français.** En cas de doute, le SFD (`docs/SFD.md`) et la STG font foi ; une contradiction se signale, elle ne se tranche pas seul.

## Secrets

Les secrets du projet sont chiffrés avec dotenvx dans `infra/.env.development` et `infra/.env.production` (choix C9). **Guide complet, à suivre une fois par poste : [`docs/secrets.md`](docs/secrets.md).**

- Les clés de lecture sont dans `infra/.env.keys`, **jamais dans le dépôt**. Les cinq membres de l'équipe les ont, par le dossier Proton Drive partagé : ni par Discord, ni par mail.
- On active le contrôle avant chaque commit : `git config core.hooksPath .githooks`. La CI fait le même, mais elle arrive **trop tard** : le dépôt est public, un secret poussé en clair est déjà perdu.
- La même commande active un contrôle avant chaque push : mise en forme et style, seulement si du Java est envoyé.
- Un secret qui a fuité se change. Supprimer le message ou le commit ne suffit pas.

## Suivi des tâches

Le travail se suit sur le [Kanban du projet](https://github.com/orgs/Teddy2027-CPE/projects/1), relié à ce dépôt.

- **Une issue par tâche**, faisable en quelques jours, assignée à une personne. On ne commence pas une tâche sans issue : le tableau doit refléter le travail réel.
- **Étiquette** : `web`, `mobile`, `iot` ou `documentation`, selon l'équipe concernée.
- **Milestone** : le jalon visé, `Contrats figés` (30/12), `POC` (04/01), `Démonstration mi-parcours` (07/01), `Fonctions complètes` (12/01) ou `Démonstration finale` (15/01). Calendrier complet dans [`docs/jalons.md`](docs/jalons.md).

| Colonne | Quand |
| --- | --- |
| Backlog | Tâche identifiée, pas encore prête |
| Ready | Tâche claire, peut démarrer |
| In progress | On s'assigne l'issue et on crée sa branche |
| In review | Pull request ouverte |
| Done | Pull request fusionnée, issue fermée |

Une pull request qui termine une issue contient `Closes #12` dans sa description : à la fusion, l'issue se ferme et sa carte passe en Done.

## Branches, fusion et versions

### Les branches

| Branche | Rôle | Part de | Fusionne dans |
| --- | --- | --- | --- |
| `main` | Version stable, montrée en démo et déployée sur le VPS. Chaque commit de `main` porte un tag de version | — | — |
| `develop` | Intégration : le travail terminé s'y accumule entre deux versions. Branche par défaut du dépôt | `main` | `main`, à chaque version |
| `<type>/<sujet-court>` | Une tâche : `feat/declaration-incident`, `fix/ack-perdu`, `docs/sfd-installation` (mêmes types que les commits) | `develop` | `develop` |
| `release/<version>` | Contenu figé d'un rendu (voir « Rester en phase avec les rendus ») | `develop` | `main`, puis `develop` |
| `hotfix/<sujet-court>` | Correction urgente d'une version déjà sur `main` | `main` | `main`, puis `develop` |

Une branche de tâche vit quelques jours au plus ; on la supprime une fois fusionnée.

### Le cycle d'une tâche

1. `git switch develop && git pull`, puis `git switch -c feat/mon-sujet`.
2. Commits sur la branche. Si `develop` a avancé et que la pull request a des conflits, on fusionne `develop` dans la branche (`git merge develop`) ; pas de `rebase` sur une branche déjà poussée.
3. Pull request vers **`develop`**, CI au vert. L'auteur relit son propre diff, puis fusionne.
4. Fusion par **commit de fusion** (bouton « Create a merge commit », jamais « Squash » ni « Rebase ») : tous les commits de la branche arrivent dans `develop` et l'historique montre d'où vient chaque changement. Chaque commit de la branche doit donc suivre la convention ci-dessous.

En local, une fusion se fait toujours avec `git merge --no-ff`, pour garder le commit de fusion même quand Git pourrait avancer la branche directement.

### Sortir une version

1. Pull request de `develop` vers `main`, intitulée `chore: version 0.2.0`. L'équipe est prévenue avant la fusion.
2. Fusion par commit de fusion, comme pour les tâches : `main` et `develop` gardent le même historique.
3. Tag annoté sur `main`, puis *release* GitHub qui résume les changements :
   ```bash
   git switch main && git pull
   git tag -a v0.2.0 -m "Démo du …"
   git push origin v0.2.0
   ```
4. La CI déploie la version taguée sur le VPS.

### Rester en phase avec les rendus

**`main` ne contient que ce qu'on montre au prochain rendu**, même si `develop` est loin devant.

1. Dès que le contenu d'un rendu est complet dans `develop`, on le fige dans une branche `release/0.1.0`. Le travail suivant continue sur `develop` sans attendre.
2. Pour le **prochain** rendu, `release/…` se fusionne tout de suite dans `main`, et `main` reçoit le tag.
3. Pour un rendu **plus lointain**, `release/…` attend : on la fusionne et on la tague après le rendu précédent.
4. Une correction, ou une pièce en retard, va dans la branche `release/…`, puis dans `develop`.

Le VPS suit `main` et n'avance donc jamais trop tôt. Pour revoir une version en local : `git switch --detach v0.1.0`.

### Correction urgente (hotfix)

Pour un bug bloquant sur la version déployée, juste avant une démo par exemple :

1. Branche `hotfix/<sujet>` depuis `main`.
2. Pull request vers `main`, fusion, tag de correctif (`v0.2.1`).
3. Fusion de `main` dans `develop` pour ne pas perdre la correction.

### Numéros de version

`vMAJEUR.MINEUR.CORRECTIF` ([SemVer](https://semver.org/lang/fr/)), en restant sous `1.0.0` jusqu'au rendu final :

| Tag | Quand |
| --- | --- |
| `v0.1.0` | POC, 04/01 |
| `v0.2.0` | Démonstration de mi-parcours, 07/01 et 08/01 |
| `v0.3.0` | Fonctions complètes, 12/01 |
| `v0.2.1` | Correctif d'une version déjà sortie |
| `v1.0.0` | Démonstration finale, 15/01 |

Le dépôt est **public**, ce qui rend la protection des branches disponible avec l'offre gratuite de GitHub. Elle est active sur `main` et `develop` (choix C6), pour que les règles ci-dessus soient un blocage technique et pas seulement un accord d'équipe :

- pull request obligatoire, avec une approbation ; GitHub interdit d'approuver sa propre pull request, les administrateurs du dépôt (toute l'équipe) sont donc dans la liste de contournement, limitée aux pull requests ;
- CI verte obligatoire avant la fusion (à activer avec le premier workflow, dans une règle séparée et sans contournement) ;
- pas de push direct ni de push forcé, pas de suppression de la branche ;
- fusion par commit de fusion seulement (« Squash » et « Rebase » désactivés dans les réglages du dépôt).

## Intégration et déploiement continus (CI/CD)

GitHub Actions, workflows dans `.github/workflows/`. Chaque workflow arrive avec le premier code de son dossier.

| Déclencheur | Ce qui tourne |
| --- | --- |
| Pull request vers `develop` ou `main` | Compilation et tests des **seuls dossiers modifiés** : Maven (`java/`), npm (`frontend/`), Gradle (`mobile/`), Python (`passerelle/`, `tools/`), validation de `contrat/openapi.yaml` |
| Fusion dans `develop` | La même chose, plus la construction des images Docker, sans publication |
| Tag `v*` sur `main` | Construction des images, publication sur ghcr.io avec le numéro de version, déploiement sur le VPS par SSH |

- **Une pull request ne se fusionne que si la CI est verte.**
- **Un seul contrôle résume la CI : `ci-passed`.** Il se lance sur toutes les pull requests et échoue si un job échoue ; un dossier non modifié est ignoré. Un nouveau job s'ajoute dans `.github/workflows/ci.yml`, avec ses dossiers dans `changes` et son nom dans `needs` de `ci-passed`.
- **Le Java se vérifie en parallèle** : style, compilation, et tests répartis en deux groupes selon leur durée mesurée. Une pull request ne lance que les tests des modules touchés et de ceux qui en dépendent ; une fusion les lance tous. Le choix est fait par `tools/plan_java_tests.py`.
- **Le VPS ne change qu'à chaque version** : seul un tag déclenche le déploiement, jamais une fusion.
- **Pas de déploiement à la main** : en cas de problème, on corrige par un hotfix et un nouveau tag.
- Les secrets de la CI (clé SSH de déploiement, accès au VPS) sont dans GitHub Actions Secrets, jamais dans un workflow.

L'offre gratuite donne 2 000 minutes par mois à toute l'organisation : les jobs ne tournent que si leur dossier a changé, les dépendances sont gardées en cache, et on ne compile pas pour iOS (les machines macOS comptent 10 fois plus).

## Messages de commit

Format [Conventional Commits](https://www.conventionalcommits.org/fr/) : type en anglais, description en français.

```
<type>(<portée>): <description>

<corps facultatif>
```

- **Description en forme nominale**, sans majuscule ni point final, 72 caractères au plus : « ajout de la route de déclaration d'incident », pas « ajouter… » ni « ajouté… ».
- **Portée** : le dossier ou le service concerné (`backend`, `decision`, `simulation`, `passerelle`, `common`, `frontend`, `mobile`, `iot`, `infra`, `contrat`, `tools`, `docs`). Facultative si le commit touche plusieurs dossiers.
- **Corps** : facultatif, séparé par une ligne vide ; explique le pourquoi plutôt que le quoi. `Refs #12` pour lier une issue.

| Type | Usage |
| --- | --- |
| `feat` | Nouvelle fonctionnalité |
| `fix` | Correction de bug |
| `docs` | Documentation seule |
| `refactor` | Réorganisation du code, sans changement de comportement |
| `test` | Ajout ou correction de tests |
| `build` | Maven, npm, Gradle, images Docker |
| `ci` | GitHub Actions |
| `chore` | Le reste (dépendances, configuration) |

Exemples :

```
feat(backend): ajout de la route de déclaration d'incident
fix(decision): exclusion des véhicules en maintenance
docs: ajout du SFD et du guide d'installation
```
