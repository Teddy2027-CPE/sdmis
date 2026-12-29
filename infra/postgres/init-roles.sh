#!/bin/bash
# Joué une seule fois, à la création du volume : bases et rôles.
# Les tables et les droits par table viennent des migrations Flyway du backend.
set -euo pipefail

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
  -v app="$SDMIS_APP_PASSWORD" -v decision="$SDMIS_DECISION_PASSWORD" -v keycloak="$KEYCLOAK_DB_PASSWORD" <<'SQL'
CREATE ROLE sdmis_app LOGIN PASSWORD :'app';
CREATE ROLE sdmis_decision LOGIN PASSWORD :'decision';
CREATE ROLE keycloak LOGIN PASSWORD :'keycloak';

CREATE DATABASE sdmis OWNER sdmis_app;
CREATE DATABASE keycloak OWNER keycloak;

REVOKE ALL ON DATABASE sdmis FROM PUBLIC;
REVOKE ALL ON DATABASE keycloak FROM PUBLIC;
REVOKE CONNECT ON DATABASE postgres FROM PUBLIC;
GRANT CONNECT ON DATABASE sdmis TO sdmis_decision;
SQL

# Extensions créées ici : PostGIS demande un superutilisateur, que le backend n'est pas.
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname sdmis <<'SQL'
CREATE EXTENSION IF NOT EXISTS postgis;
CREATE EXTENSION IF NOT EXISTS btree_gist;
SQL
