# Utiliser les secrets du projet

Les mots de passe et les clés du projet sont dans le dépôt, **chiffrés** avec [dotenvx](https://dotenvx.com). Ce guide explique comment les lire, en ajouter et les changer.

## 1. Comment ça marche

| Fichier | Contenu | Dans le dépôt ? |
| --- | --- | --- |
| `infra/.env.development` | Variables du poste de développement, secrets chiffrés | Oui |
| `infra/.env.production` | Variables du VPS du projet, secrets chiffrés | Oui |
| `infra/.env.keys` | Les deux clés privées, qui **déchiffrent** | **Jamais** |
| `.env.example` | Liste des variables, secrets laissés vides | Oui |

Chaque fichier chiffré contient aussi sa clé publique (`DOTENV_PUBLIC_KEY_…`). Elle ne sert qu'à **chiffrer** : on peut donc ajouter un secret sans la clé privée, mais pas en lire un.

Les cinq membres de l'équipe ont les deux clés privées, pour que chacun puisse tout tester.

## 2. Installation, une fois par poste

Sous Windows, toutes les commandes de ce guide se lancent dans Git Bash ou WSL.

1. Installer dotenvx :
   ```bash
   npm install -g @dotenvx/dotenvx@2.38.2
   ```
2. Télécharger `.env.keys` depuis le dossier Proton Drive partagé de l'équipe et le poser dans `infra/`. Il ne passe **ni par Discord ni par mail**. Vérifier son nom : certains navigateurs enlèvent le point du début.
3. Activer le contrôle des secrets avant chaque commit, à la racine du projet :
   ```bash
   git config core.hooksPath .githooks
   ```
4. Vérifier que tout marche :
   ```bash
   cd infra
   ./compose.sh dev config -q && echo "Clé valide"
   ```

## 3. Lancer les services

Rien à déchiffrer à la main : `compose.sh` lit les secrets et les donne à Docker Compose.

```bash
cd infra
./compose.sh dev up -d --build    # sur son poste
./compose.sh prod up -d           # sur le VPS
```

## 4. Lire un secret

Depuis `infra/` :

```bash
# Un seul secret
dotenvx get KEYCLOAK_ADMIN_PASSWORD --no-armor --no-native -f .env.development

# Tout le fichier, affiché à l'écran seulement
dotenvx decrypt --stdout --no-armor --no-native -f .env.development
```

Remplacer `.env.development` par `.env.production` pour la production.

> **Ne pas oublier `--stdout`.** Sans cette option, `decrypt` remplace le fichier chiffré par sa version en clair. Si c'est arrivé, avant tout commit : `git restore .env.development`, ou rechiffrer (§5) s'il y avait des modifications à garder.

`--no-armor` et `--no-native` empêchent dotenvx de chercher la clé dans son service en ligne ou dans le système : elle vient toujours de `infra/.env.keys`.

## 5. Ajouter ou changer un secret

Exemple avec un secret nommé `RADIO_KEY`, depuis `infra/`.

1. **Donner la valeur.** Elle est chiffrée tout de suite, et `read -rs` évite de la laisser dans l'historique du terminal (rien ne s'affiche pendant la saisie) :
   ```bash
   read -rs SECRET_VALUE
   dotenvx set RADIO_KEY "$SECRET_VALUE" --no-armor --no-native -f .env.development
   unset SECRET_VALUE
   ```
   Recommencer avec `.env.production`, avec une **autre** valeur.
2. **Pour un nouveau secret seulement :**
   - ajouter `RADIO_KEY=`, vide, dans `.env.example` ;
   - le donner au service qui en a besoin, dans `docker-compose.yml` et `docker-compose.local.yml` :
     ```yaml
     environment:
       RADIO_KEY: ${RADIO_KEY:?à renseigner}
     ```
3. **Contrôler**, puis committer et ouvrir une pull request :
   ```bash
   git add -A
   ./check-secrets.sh
   ```

| Cas particulier | Quoi faire |
| --- | --- |
| Fabriquer un mot de passe | `openssl rand -hex 32` |
| La valeur contient un `$` | dotenvx le prend pour une variable et **déforme la valeur sans prévenir**. Choisir une valeur sans `$`, ou l'encoder en base64 |
| Fichier entier (compte de service Firebase) | `dotenvx set FIREBASE_ACCOUNT_BASE64 "$(base64 < fichier.json \| tr -d '\n')"` avec les mêmes options, à décoder dans le service |
| Variable qui n'est pas secrète | Ajouter `--plain`, et son nom à la liste `plain_text_variables` de `check-secrets.sh` |

### Modifier plusieurs valeurs à la main

On peut aussi écrire les nouvelles valeurs en clair dans le fichier, puis chiffrer **aussitôt**, un fichier à la fois (avec deux fichiers dans la même commande, seul le premier est chiffré) :

```bash
dotenvx encrypt --no-armor --no-native -f .env.development -k '*_PASSWORD' '*SECRET*' 'RADIO_KEY'
./check-secrets.sh
```

Après `-k`, donner le nom de chaque secret ajouté. Les valeurs déjà chiffrées ne changent pas.

## 6. Appliquer un changement en production

Modifier `.env.production` ne change rien sur le serveur. Après la fusion :

1. **Si le secret existait déjà, le changer d'abord là où il sert** : `ALTER ROLE` pour un rôle PostgreSQL, la console pour un client Keycloak ou son administrateur. PostgreSQL et Keycloak ne relisent pas ces valeurs une fois créés.
2. Sur le serveur : `git pull`, puis `./compose.sh prod up -d`.

## 7. En cas de fuite

Le dépôt est **public** : supprimer le message ou le commit ne suffit pas, il faut changer la valeur.

| Ce qui a fuité | Quoi faire |
| --- | --- |
| Un secret | Le changer là où il sert (§6), puis dans le fichier chiffré |
| `.env.keys`, ou un PC perdu qui le contenait | Changer **tous** les secrets de la production et créer une nouvelle clé : l'ancienne ouvre toutes les versions passées du fichier |

Prévenir l'équipe tout de suite, même en cas de doute.

## 8. Problèmes courants

| Message | Cause |
| --- | --- |
| `DECRYPTION_FAILED` | `infra/.env.keys` absent, mal nommé, ou d'une autre version |
| `required variable … is missing a value` | `docker compose` lancé directement au lieu de `./compose.sh` |
| `n'est pas chiffré` au moment du commit | Une valeur en clair : la chiffrer (§5) |
| `dotenvx n'est pas installé` | Étape 1 du §2 |
