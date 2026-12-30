#!/usr/bin/env bash
# Refuse un secret en clair dans les fichiers suivis par Git. Lancé avant chaque commit et par la CI.
# Lit la version préparée pour le commit (index), pas celle du disque.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

# Seules variables permises en clair. Toute autre doit être chiffrée.
plain_text_variables='COMPOSE_PROFILES|BACKEND_PROFILES|FIREFIGHTER_MOBILIZATION_ENABLED|VERSION|DOMAIN|(CONTROL_ROOM|API|AUTH)_HOST|PORT_[A-Z_]+|KEYCLOAK_PORT_ADMIN|DOCKER_SOCKET|LETSENCRYPT_SERVER|POSTGRES_HOST|KEYCLOAK_ADMIN|LOCAL_CONTROL_ROOM_URL|DOTENV_PUBLIC_KEY_[A-Z]+'
has_errors=0
report() { echo "Secret : $1" >&2; has_errors=1; }

while IFS= read -r file_name; do
  case "${file_name##*/}" in
    .env.example)
      while IFS= read -r variable_name; do report "$file_name : $variable_name doit rester vide"; done \
        < <(git show ":$file_name" | grep -E '^[A-Za-z_0-9]+=.' | grep -vE "^($plain_text_variables)=" | cut -d= -f1) ;;
    .env.development|.env.production)
      while IFS= read -r variable_name; do report "$file_name : $variable_name n'est pas chiffré (dotenvx encrypt)"; done \
        < <(git show ":$file_name" | grep -E '^[[:space:]]*(export[[:space:]]+)?[A-Za-z_0-9]+[[:space:]]*=' \
            | grep -vE "^($plain_text_variables)=" | grep -vE '^[A-Z_0-9]+="?encrypted:[A-Za-z0-9+/=]+"?$' | cut -d= -f1) ;;
    .env|.env.*|*.kdbx) report "$file_name ne doit pas être dans le dépôt" ;;
  esac
done < <(git ls-files)

while IFS= read -r file_name; do report "$file_name contient une clé privée dotenvx"; done \
  < <(git grep --cached -lE 'DOTENV_PRIVATE_KEY[A-Z_]*="?[0-9a-f]{64}' || true)

[ "$has_errors" -eq 0 ] && echo "Aucun secret en clair."
exit "$has_errors"
