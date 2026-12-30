-- Mêmes identifiants que dans infra/keycloak/local/sdmis-users-0.json. Ce nom de fichier le fait passer après les casernes.
CREATE TEMPORARY TABLE demo_firefighter (keycloak_sub, username, last_name, first_name, station_name) ON COMMIT DROP AS VALUES
    ('5d0a1c52-6f0e-4b7e-9d53-0c6b8f1e2b01', 'demo-firefighter-1', 'Martin', 'Camille', 'Lyon-Corneille'),
    ('5d0a1c52-6f0e-4b7e-9d53-0c6b8f1e2b02', 'demo-firefighter-2', 'Bernard', 'Sacha', 'Lyon-Corneille'),
    ('5d0a1c52-6f0e-4b7e-9d53-0c6b8f1e2b03', 'demo-firefighter-3', 'Dubois', 'Alix', 'Lyon-Corneille'),
    ('5d0a1c52-6f0e-4b7e-9d53-0c6b8f1e2b04', 'demo-firefighter-4', 'Moreau', 'Noa', 'Lyon-Corneille'),
    ('5d0a1c52-6f0e-4b7e-9d53-0c6b8f1e2b05', 'demo-firefighter-5', 'Laurent', 'Lou', 'Lyon-Gerland'),
    ('5d0a1c52-6f0e-4b7e-9d53-0c6b8f1e2b06', 'demo-firefighter-6', 'Simon', 'Charlie', 'Lyon-Gerland');

INSERT INTO user_account (keycloak_sub, username, last_name, first_name)
SELECT keycloak_sub, username, last_name, first_name FROM demo_firefighter
ON CONFLICT DO NOTHING;

INSERT INTO firefighter (user_account_id, station_id, status)
SELECT user_account.id, station.id, 'AVAILABLE'
  FROM demo_firefighter
  JOIN user_account ON user_account.keycloak_sub = demo_firefighter.keycloak_sub
  JOIN station ON station.name = demo_firefighter.station_name
ON CONFLICT DO NOTHING;
