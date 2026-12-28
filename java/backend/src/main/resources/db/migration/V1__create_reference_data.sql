CREATE FUNCTION set_updated_at() RETURNS trigger AS $$
BEGIN
  NEW.updated_at = now();
  RETURN NEW;
END $$ LANGUAGE plpgsql;

CREATE FUNCTION is_translated_label(label jsonb) RETURNS boolean AS $$
  SELECT coalesce(length(label ->> 'fr'), 0) BETWEEN 1 AND 100
     AND coalesce(length(label ->> 'en'), 0) BETWEEN 1 AND 100
$$ LANGUAGE sql IMMUTABLE;

CREATE TABLE station (
  id         bigint GENERATED ALWAYS AS IDENTITY,
  name       varchar(100) NOT NULL,
  address    varchar(255) NOT NULL,
  position   geography(Point, 4326) NOT NULL,
  active     boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT pk_station PRIMARY KEY (id),
  CONSTRAINT uq_station_name UNIQUE (name)
);
CREATE INDEX ix_station_position ON station USING gist (position);
CREATE TRIGGER trg_station_updated_at BEFORE UPDATE ON station
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE vehicle_type (
  id         bigint GENERATED ALWAYS AS IDENTITY,
  code       varchar(10) NOT NULL,
  label      jsonb NOT NULL,
  min_crew   smallint NOT NULL,
  active     boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT pk_vehicle_type PRIMARY KEY (id),
  CONSTRAINT uq_vehicle_type_code UNIQUE (code),
  CONSTRAINT ck_vehicle_type_label CHECK (is_translated_label(label)),
  CONSTRAINT ck_vehicle_type_min_crew CHECK (min_crew >= 1)
);
CREATE TRIGGER trg_vehicle_type_updated_at BEFORE UPDATE ON vehicle_type
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE incident_type (
  id                     bigint GENERATED ALWAYS AS IDENTITY,
  code                   varchar(30) NOT NULL,
  radio_code             smallint NOT NULL,
  label                  jsonb NOT NULL,
  icon                   varchar(50) NOT NULL,
  estimated_duration_min smallint,
  system_managed         boolean NOT NULL DEFAULT false,
  active                 boolean NOT NULL DEFAULT true,
  created_at             timestamptz NOT NULL DEFAULT now(),
  updated_at             timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT pk_incident_type PRIMARY KEY (id),
  CONSTRAINT uq_incident_type_code UNIQUE (code),
  CONSTRAINT uq_incident_type_radio_code UNIQUE (radio_code),
  CONSTRAINT ck_incident_type_label CHECK (is_translated_label(label)),
  CONSTRAINT ck_incident_type_radio_code CHECK (radio_code BETWEEN 0 AND 255),
  CONSTRAINT ck_incident_type_estimated_duration CHECK (estimated_duration_min > 0),
  CONSTRAINT ck_incident_type_duration CHECK (system_managed OR estimated_duration_min IS NOT NULL)
);
CREATE TRIGGER trg_incident_type_updated_at BEFORE UPDATE ON incident_type
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE required_resource (
  incident_type_id bigint NOT NULL,
  severity         smallint NOT NULL,
  vehicle_type_id  bigint NOT NULL,
  quantity         smallint NOT NULL,
  CONSTRAINT pk_required_resource PRIMARY KEY (incident_type_id, severity, vehicle_type_id),
  CONSTRAINT fk_required_resource_incident_type_id FOREIGN KEY (incident_type_id) REFERENCES incident_type (id) ON DELETE RESTRICT,
  CONSTRAINT fk_required_resource_vehicle_type_id FOREIGN KEY (vehicle_type_id) REFERENCES vehicle_type (id) ON DELETE RESTRICT,
  CONSTRAINT ck_required_resource_severity CHECK (severity BETWEEN 1 AND 3),
  CONSTRAINT ck_required_resource_quantity CHECK (quantity >= 1)
);
CREATE INDEX ix_required_resource_vehicle_type_id ON required_resource (vehicle_type_id);

CREATE TABLE sensor_code (
  code     smallint NOT NULL,
  label    jsonb NOT NULL,
  unit     varchar(20) NOT NULL DEFAULT '',
  factor   numeric(10, 4) NOT NULL DEFAULT 1,
  declared boolean NOT NULL DEFAULT true,
  CONSTRAINT pk_sensor_code PRIMARY KEY (code),
  CONSTRAINT ck_sensor_code_label CHECK (is_translated_label(label)),
  CONSTRAINT ck_sensor_code_code CHECK (code BETWEEN 0 AND 255)
);

INSERT INTO vehicle_type (code, label, min_crew) VALUES
  ('FPT', '{"fr": "Fourgon pompe-tonne", "en": "Fire engine"}', 4),
  ('EPA', '{"fr": "Échelle pivotante automatique", "en": "Turntable ladder"}', 2),
  ('VSAV', '{"fr": "Véhicule de secours et d''assistance aux victimes", "en": "Emergency ambulance"}', 3),
  ('VSR', '{"fr": "Véhicule de secours routier", "en": "Road rescue vehicle"}', 3),
  ('CCF', '{"fr": "Camion-citerne feux de forêt", "en": "Wildland fire engine"}', 4),
  ('VTU', '{"fr": "Véhicule tous usages", "en": "Multi-purpose vehicle"}', 2);

INSERT INTO incident_type (code, radio_code, label, icon, estimated_duration_min, system_managed) VALUES
  ('PLANNED_EVENT', 0, '{"fr": "Événement planifié", "en": "Planned event"}', 'planned-event', NULL, true),
  ('HOUSE_FIRE', 1, '{"fr": "Incendie d''habitation", "en": "House fire"}', 'house-fire', 120, false),
  ('MEDICAL_ASSISTANCE', 2, '{"fr": "Secours à personne", "en": "Medical assistance"}', 'medical-assistance', 60, false),
  ('ROAD_ACCIDENT', 3, '{"fr": "Accident de la route", "en": "Road accident"}', 'road-accident', 90, false),
  ('WILDFIRE', 4, '{"fr": "Feu de végétation", "en": "Wildfire"}', 'wildfire', 180, false),
  ('MISCELLANEOUS_OPERATION', 5, '{"fr": "Inondation / opération diverse", "en": "Flood / miscellaneous operation"}', 'miscellaneous-operation', 60, false);

INSERT INTO required_resource (incident_type_id, severity, vehicle_type_id, quantity)
SELECT incident_type.id, requirement.severity, vehicle_type.id, requirement.quantity
  FROM (VALUES
    ('HOUSE_FIRE', 1, 'FPT', 1),
    ('HOUSE_FIRE', 2, 'FPT', 1),
    ('HOUSE_FIRE', 2, 'EPA', 1),
    ('HOUSE_FIRE', 3, 'FPT', 2),
    ('HOUSE_FIRE', 3, 'EPA', 1),
    ('HOUSE_FIRE', 3, 'VSAV', 1),
    ('MEDICAL_ASSISTANCE', 1, 'VSAV', 1),
    ('MEDICAL_ASSISTANCE', 2, 'VSAV', 1),
    ('MEDICAL_ASSISTANCE', 3, 'VSAV', 2),
    ('ROAD_ACCIDENT', 1, 'VSAV', 1),
    ('ROAD_ACCIDENT', 2, 'VSAV', 1),
    ('ROAD_ACCIDENT', 2, 'VSR', 1),
    ('ROAD_ACCIDENT', 3, 'VSAV', 2),
    ('ROAD_ACCIDENT', 3, 'VSR', 1),
    ('ROAD_ACCIDENT', 3, 'FPT', 1),
    ('WILDFIRE', 1, 'CCF', 1),
    ('WILDFIRE', 2, 'CCF', 2),
    ('WILDFIRE', 3, 'CCF', 3),
    ('WILDFIRE', 3, 'FPT', 1),
    ('MISCELLANEOUS_OPERATION', 1, 'VTU', 1),
    ('MISCELLANEOUS_OPERATION', 2, 'VTU', 2),
    ('MISCELLANEOUS_OPERATION', 3, 'VTU', 2),
    ('MISCELLANEOUS_OPERATION', 3, 'FPT', 1)
  ) AS requirement (incident_type_code, severity, vehicle_type_code, quantity)
  JOIN incident_type ON incident_type.code = requirement.incident_type_code
  JOIN vehicle_type ON vehicle_type.code = requirement.vehicle_type_code;

INSERT INTO sensor_code (code, label, unit, factor) VALUES
  (1, '{"fr": "Niveau d''eau", "en": "Water level"}', '%', 1),
  (2, '{"fr": "Carburant", "en": "Fuel"}', '%', 1),
  (3, '{"fr": "Température moteur", "en": "Engine temperature"}', '°C', 1),
  (4, '{"fr": "Tension batterie", "en": "Battery voltage"}', 'V', 0.01);
