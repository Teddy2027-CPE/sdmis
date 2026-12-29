#!/usr/bin/env bash
# Lance Docker Compose avec les secrets déchiffrés par dotenvx.
#   ./compose.sh dev up -d --build     poste de développement
#   ./compose.sh prod up -d            serveur du projet
# Clés de lecture : infra/.env.keys, hors dépôt (docs/secrets.md).
set -euo pipefail
cd "$(dirname "$0")"

case "${1:-}" in
  dev)  environment_file=.env.development; compose_file=docker-compose.local.yml ;;
  prod) environment_file=.env.production; compose_file=docker-compose.yml ;;
  *) echo "Usage : ./compose.sh dev|prod <commande docker compose>" >&2; exit 2 ;;
esac
shift

if ! command -v dotenvx >/dev/null; then
  echo "dotenvx n'est pas installé : voir infra/README.md" >&2; exit 1
fi

# --strict : sans lui, dotenvx lance la commande même sans la clé, avec le texte chiffré comme mot de passe.
# --no-armor et --no-native : la clé vient de .env.keys, jamais d'un service en ligne ni du système.
exec dotenvx run --quiet --strict --no-armor --no-native -f "$environment_file" -- docker compose -f "$compose_file" "$@"
