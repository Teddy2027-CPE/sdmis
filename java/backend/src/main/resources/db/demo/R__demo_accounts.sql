-- Même identifiant que dans infra/keycloak/local/sdmis-users-0.json : l'API retrouve le compte grâce à lui.
INSERT INTO user_account (keycloak_sub, username, last_name, first_name)
VALUES ('5d0a1c52-6f0e-4b7e-9d53-0c6b8f1e2a01', 'demo-operator', 'Demo', 'Camille')
ON CONFLICT DO NOTHING;
