CREATE TABLE vehicle_position (
  vehicle_id          bigint NOT NULL,
  recorded_at         timestamptz NOT NULL,
  received_at         timestamptz NOT NULL DEFAULT now(),
  position            geography(Point, 4326) NOT NULL,
  speed_kmh           smallint,
  heading_deg         smallint,
  during_intervention boolean NOT NULL,
  CONSTRAINT pk_vehicle_position PRIMARY KEY (vehicle_id, recorded_at),
  CONSTRAINT fk_vehicle_position_vehicle_id FOREIGN KEY (vehicle_id) REFERENCES vehicle (id) ON DELETE RESTRICT,
  CONSTRAINT ck_vehicle_position_speed_kmh CHECK (speed_kmh BETWEEN 0 AND 255),
  CONSTRAINT ck_vehicle_position_heading_deg CHECK (heading_deg BETWEEN 0 AND 359)
);
CREATE INDEX ix_vehicle_position_purge ON vehicle_position (recorded_at) WHERE NOT during_intervention;

CREATE TABLE sensor_measurement (
  vehicle_id  bigint NOT NULL,
  sensor_code smallint NOT NULL,
  recorded_at timestamptz NOT NULL,
  raw_value   smallint NOT NULL,
  CONSTRAINT pk_sensor_measurement PRIMARY KEY (vehicle_id, sensor_code, recorded_at),
  CONSTRAINT fk_sensor_measurement_vehicle_id FOREIGN KEY (vehicle_id) REFERENCES vehicle (id) ON DELETE RESTRICT,
  CONSTRAINT fk_sensor_measurement_sensor_code FOREIGN KEY (sensor_code) REFERENCES sensor_code (code) ON DELETE RESTRICT
);
CREATE INDEX ix_sensor_measurement_sensor_code ON sensor_measurement (sensor_code);
CREATE INDEX ix_sensor_measurement_recorded_at ON sensor_measurement (recorded_at);

CREATE TABLE current_sensor_value (
  vehicle_id  bigint NOT NULL,
  sensor_code smallint NOT NULL,
  raw_value   smallint NOT NULL,
  recorded_at timestamptz NOT NULL,
  CONSTRAINT pk_current_sensor_value PRIMARY KEY (vehicle_id, sensor_code),
  CONSTRAINT fk_current_sensor_value_vehicle_id FOREIGN KEY (vehicle_id) REFERENCES vehicle (id) ON DELETE RESTRICT,
  CONSTRAINT fk_current_sensor_value_sensor_code FOREIGN KEY (sensor_code) REFERENCES sensor_code (code) ON DELETE RESTRICT
);
CREATE INDEX ix_current_sensor_value_sensor_code ON current_sensor_value (sensor_code);

CREATE TABLE received_frame (
  id                  bigint GENERATED ALWAYS AS IDENTITY,
  vehicle_id          bigint NOT NULL,
  sequence_number     bigint NOT NULL,
  fingerprint         bytea NOT NULL,
  frame_type          smallint NOT NULL,
  gateway_received_at timestamptz NOT NULL,
  received_at         timestamptz NOT NULL DEFAULT now(),
  frame               bytea,
  CONSTRAINT pk_received_frame PRIMARY KEY (id),
  CONSTRAINT fk_received_frame_vehicle_id FOREIGN KEY (vehicle_id) REFERENCES vehicle (id) ON DELETE RESTRICT
);
CREATE UNIQUE INDEX ux_received_frame ON received_frame (vehicle_id, sequence_number, fingerprint);
CREATE INDEX ix_received_frame_received_at ON received_frame (received_at);
