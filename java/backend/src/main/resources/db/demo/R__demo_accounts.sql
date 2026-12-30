-- Mêmes identifiants que dans infra/keycloak (realm-sdmis.json et local/sdmis-users-0.json) : l'API retrouve les comptes grâce à eux.
INSERT INTO user_account (keycloak_sub, username, last_name, first_name)
VALUES ('5d0a1c52-6f0e-4b7e-9d53-0c6b8f1e2a01', 'demo-operator', 'Demo', 'Camille'),
       ('b7c4f0de-2a63-4d18-8e95-31d6a7f0c118', 'pompier', 'Démo', 'Compte')
ON CONFLICT DO NOTHING;
