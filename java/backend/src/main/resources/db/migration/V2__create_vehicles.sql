CREATE TABLE vehicle (
  id              bigint GENERATED ALWAYS AS IDENTITY,
  radio_id        integer NOT NULL,
  license_plate   varchar(20) NOT NULL,
  vehicle_type_id bigint NOT NULL,
  station_id      bigint NOT NULL,
  status          varchar(30) NOT NULL DEFAULT 'AVAILABLE',
  in_service      boolean NOT NULL DEFAULT true,
  simulated       boolean NOT NULL DEFAULT false,
  active          boolean NOT NULL DEFAULT true,
  version         integer NOT NULL DEFAULT 0,
  created_at      timestamptz NOT NULL DEFAULT now(),
  updated_at      timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT pk_vehicle PRIMARY KEY (id),
  CONSTRAINT uq_vehicle_radio_id UNIQUE (radio_id),
  CONSTRAINT uq_vehicle_license_plate UNIQUE (license_plate),
  CONSTRAINT fk_vehicle_vehicle_type_id FOREIGN KEY (vehicle_type_id) REFERENCES vehicle_type (id) ON DELETE RESTRICT,
  CONSTRAINT fk_vehicle_station_id FOREIGN KEY (station_id) REFERENCES station (id) ON DELETE RESTRICT,
  CONSTRAINT ck_vehicle_radio_id CHECK (radio_id BETWEEN 1 AND 65534),
  CONSTRAINT ck_vehicle_status CHECK (status IN ('AVAILABLE', 'DISPATCHED', 'EN_ROUTE', 'ON_SITE', 'RETURNING', 'UNAVAILABLE'))
);
CREATE INDEX ix_vehicle_vehicle_type_id ON vehicle (vehicle_type_id);
CREATE INDEX ix_vehicle_station_id ON vehicle (station_id);
CREATE TRIGGER trg_vehicle_updated_at BEFORE UPDATE ON vehicle
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE vehicle_radio_state (
  vehicle_id             bigint NOT NULL,
  last_position          geography(Point, 4326),
  last_position_at       timestamptz,
  last_speed_kmh         smallint,
  last_heading_deg       smallint,
  next_downlink_sequence bigint NOT NULL DEFAULT 0,
  CONSTRAINT pk_vehicle_radio_state PRIMARY KEY (vehicle_id),
  CONSTRAINT fk_vehicle_radio_state_vehicle_id FOREIGN KEY (vehicle_id) REFERENCES vehicle (id) ON DELETE RESTRICT,
  CONSTRAINT ck_vehicle_radio_state_last_heading_deg CHECK (last_heading_deg BETWEEN 0 AND 359)
);
CREATE INDEX ix_vehicle_radio_state_position ON vehicle_radio_state USING gist (last_position);
