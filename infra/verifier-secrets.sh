#!/usr/bin/env bash
# Refuse un secret en clair dans les fichiers suivis par Git. Lancé avant chaque commit et par la CI.
# Lit la version préparée pour le commit (index), pas celle du disque.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

# Seules variables permises en clair. Toute autre doit être chiffrée.
en_clair='COMPOSE_PROFILES|VERSION|DOMAINE|ADRESSE_(QG|API|AUTH)|PORT_[A-Z_]+|KEYCLOAK_PORT_ADMIN|DOCKER_SOCKET|LETSENCRYPT_SERVEUR|POSTGRES_HOTE|KEYCLOAK_ADMIN|URL_LOCALE_APP_QG|DOTENV_PUBLIC_KEY_[A-Z]+'
erreurs=0
signaler() { echo "Secret : $1" >&2; erreurs=1; }

while IFS= read -r fichier; do
  case "${fichier##*/}" in
    .env.example)
      while IFS= read -r nom; do signaler "$fichier : $nom doit rester vide"; done \
        < <(git show ":$fichier" | grep -E '^[A-Za-z_0-9]+=.' | grep -vE "^($en_clair)=" | cut -d= -f1) ;;
    .env.development|.env.production)
      while IFS= read -r nom; do signaler "$fichier : $nom n'est pas chiffré (dotenvx encrypt)"; done \
        < <(git show ":$fichier" | grep -E '^[[:space:]]*(export[[:space:]]+)?[A-Za-z_0-9]+[[:space:]]*=' \
            | grep -vE "^($en_clair)=" | grep -vE '^[A-Z_0-9]+="?encrypted:[A-Za-z0-9+/=]+"?$' | cut -d= -f1) ;;
    .env|.env.*|*.kdbx) signaler "$fichier ne doit pas être dans le dépôt" ;;
  esac
done < <(git ls-files)

while IFS= read -r fichier; do signaler "$fichier contient une clé privée dotenvx"; done \
  < <(git grep --cached -lE 'DOTENV_PRIVATE_KEY[A-Z_]*="?[0-9a-f]{64}' || true)

[ "$erreurs" -eq 0 ] && echo "Aucun secret en clair."
exit "$erreurs"
