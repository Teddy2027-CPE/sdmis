#!/bin/bash
# À lancer une fois, après le premier démarrage :
#   docker compose exec keycloak /opt/keycloak/bin/preparer-console.sh
# Le realm master n'est pas exposé sur Internet : sa page de connexion doit passer par le tunnel SSH, comme la console.
set -euo pipefail

configuration=$(mktemp)
trap 'rm -f "$configuration"' EXIT
kcadm() { /opt/keycloak/bin/kcadm.sh "$@" --config "$configuration"; }

KC_CLI_PASSWORD="$KC_BOOTSTRAP_ADMIN_PASSWORD" kcadm config credentials \
  --server http://localhost:8080 --realm master --user "$KC_BOOTSTRAP_ADMIN_USERNAME"
kcadm update realms/master -s "attributes.frontendUrl=$KC_HOSTNAME_ADMIN" -s bruteForceProtected=true
echo "Console prête : $KC_HOSTNAME_ADMIN/admin/"
