CREATE TABLE incident (
  id                  bigint GENERATED ALWAYS AS IDENTITY,
  incident_type_id    bigint NOT NULL,
  severity            smallint NOT NULL,
  processed_severity  smallint NOT NULL,
  status              varchar(30) NOT NULL DEFAULT 'REPORTED',
  position            geography(Point, 4326) NOT NULL,
  address             varchar(255),
  description         text,
  occurred_at         timestamptz NOT NULL,
  reported_by         bigint NOT NULL,
  reported_at         timestamptz NOT NULL DEFAULT now(),
  closing_note        text,
  closed_by           bigint,
  closed_at           timestamptz,
  cancellation_reason text,
  version             integer NOT NULL DEFAULT 0,
  created_at          timestamptz NOT NULL DEFAULT now(),
  updated_at          timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT pk_incident PRIMARY KEY (id),
  CONSTRAINT fk_incident_incident_type_id FOREIGN KEY (incident_type_id) REFERENCES incident_type (id) ON DELETE RESTRICT,
  CONSTRAINT fk_incident_reported_by FOREIGN KEY (reported_by) REFERENCES user_account (id) ON DELETE RESTRICT,
  CONSTRAINT fk_incident_closed_by FOREIGN KEY (closed_by) REFERENCES user_account (id) ON DELETE RESTRICT,
  CONSTRAINT ck_incident_severity CHECK (severity BETWEEN 1 AND 3),
  CONSTRAINT ck_incident_processed_severity CHECK (processed_severity BETWEEN 1 AND 3),
  CONSTRAINT ck_incident_status CHECK (status IN ('REPORTED', 'AWAITING_VALIDATION', 'IN_PROGRESS', 'RESOLVED', 'CLOSED', 'CANCELLED')),
  CONSTRAINT ck_incident_cancelled CHECK (status <> 'CANCELLED' OR cancellation_reason IS NOT NULL),
  CONSTRAINT ck_incident_closed CHECK (status <> 'CLOSED' OR (closed_by IS NOT NULL AND closed_at IS NOT NULL))
);
CREATE INDEX ix_incident_position ON incident USING gist (position);
CREATE INDEX ix_incident_open_status ON incident (status) WHERE status NOT IN ('CLOSED', 'CANCELLED');
CREATE INDEX ix_incident_occurred_at ON incident (occurred_at);
CREATE INDEX ix_incident_type_occurred_at ON incident (incident_type_id, occurred_at);
CREATE INDEX ix_incident_reported_by ON incident (reported_by);
CREATE INDEX ix_incident_closed_by ON incident (closed_by);
CREATE TRIGGER trg_incident_updated_at BEFORE UPDATE ON incident
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
