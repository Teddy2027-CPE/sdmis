CREATE TABLE incident_event (
  id             bigint GENERATED ALWAYS AS IDENTITY,
  incident_id    bigint NOT NULL,
  vehicle_id     bigint,
  firefighter_id bigint,
  type           varchar(40) NOT NULL,
  author_id      bigint,
  recorded_at    timestamptz NOT NULL DEFAULT now(),
  details        jsonb NOT NULL DEFAULT '{}',
  CONSTRAINT pk_incident_event PRIMARY KEY (id),
  CONSTRAINT fk_incident_event_incident_id FOREIGN KEY (incident_id) REFERENCES incident (id) ON DELETE RESTRICT,
  CONSTRAINT fk_incident_event_vehicle_id FOREIGN KEY (vehicle_id) REFERENCES vehicle (id) ON DELETE RESTRICT,
  CONSTRAINT fk_incident_event_firefighter_id FOREIGN KEY (firefighter_id) REFERENCES firefighter (user_account_id) ON DELETE RESTRICT,
  CONSTRAINT fk_incident_event_author_id FOREIGN KEY (author_id) REFERENCES user_account (id) ON DELETE RESTRICT
);
CREATE INDEX ix_incident_event_incident_id_recorded_at ON incident_event (incident_id, recorded_at);
CREATE INDEX ix_incident_event_vehicle_id ON incident_event (vehicle_id);
CREATE INDEX ix_incident_event_firefighter_id ON incident_event (firefighter_id);
CREATE INDEX ix_incident_event_author_id ON incident_event (author_id);
