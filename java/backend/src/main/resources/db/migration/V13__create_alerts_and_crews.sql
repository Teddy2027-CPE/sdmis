CREATE TABLE alert (
  id                    bigint GENERATED ALWAYS AS IDENTITY,
  intervention_id       bigint NOT NULL,
  vehicle_assignment_id bigint NOT NULL,
  firefighter_id        bigint NOT NULL,
  status                varchar(20) NOT NULL DEFAULT 'SENT',
  rank                  smallint NOT NULL,
  alert_round           smallint NOT NULL DEFAULT 0,
  sent_at               timestamptz NOT NULL DEFAULT now(),
  expires_at            timestamptz NOT NULL,
  responded_at          timestamptz,
  created_at            timestamptz NOT NULL DEFAULT now(),
  updated_at            timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT pk_alert PRIMARY KEY (id),
  CONSTRAINT uq_alert_assignment_firefighter UNIQUE (vehicle_assignment_id, firefighter_id, alert_round),
  CONSTRAINT fk_alert_vehicle_assignment_id FOREIGN KEY (vehicle_assignment_id, intervention_id)
    REFERENCES vehicle_assignment (id, intervention_id) ON DELETE RESTRICT,
  CONSTRAINT fk_alert_firefighter_id FOREIGN KEY (firefighter_id) REFERENCES firefighter (user_account_id) ON DELETE RESTRICT,
  CONSTRAINT ck_alert_status CHECK (status IN ('SENT', 'ACCEPTED', 'DECLINED', 'EXPIRED', 'CANCELLED'))
);
CREATE INDEX ix_alert_vehicle_assignment_id ON alert (vehicle_assignment_id, intervention_id);
CREATE INDEX ix_alert_firefighter_id ON alert (firefighter_id, sent_at DESC);
CREATE INDEX ix_alert_intervention_id ON alert (intervention_id);
CREATE UNIQUE INDEX ux_alert_pending ON alert (firefighter_id) WHERE status = 'SENT';
CREATE INDEX ix_alert_expiration ON alert (expires_at) WHERE status = 'SENT';
CREATE TRIGGER trg_alert_updated_at BEFORE UPDATE ON alert
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE crew_member (
  id                    bigint GENERATED ALWAYS AS IDENTITY,
  intervention_id       bigint NOT NULL,
  firefighter_id        bigint NOT NULL,
  vehicle_assignment_id bigint,
  station_id            bigint NOT NULL,
  origin                varchar(20) NOT NULL,
  alert_id              bigint,
  was_available         boolean NOT NULL,
  mobilized_at          timestamptz NOT NULL DEFAULT now(),
  released_at           timestamptz,
  created_at            timestamptz NOT NULL DEFAULT now(),
  updated_at            timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT pk_crew_member PRIMARY KEY (id),
  CONSTRAINT uq_crew_member_assignment_firefighter UNIQUE (vehicle_assignment_id, firefighter_id),
  CONSTRAINT uq_crew_member_alert_id UNIQUE (alert_id),
  CONSTRAINT fk_crew_member_intervention_id FOREIGN KEY (intervention_id) REFERENCES intervention (id) ON DELETE RESTRICT,
  CONSTRAINT fk_crew_member_firefighter_id FOREIGN KEY (firefighter_id) REFERENCES firefighter (user_account_id) ON DELETE RESTRICT,
  CONSTRAINT fk_crew_member_vehicle_assignment_id FOREIGN KEY (vehicle_assignment_id, intervention_id)
    REFERENCES vehicle_assignment (id, intervention_id) ON DELETE RESTRICT,
  CONSTRAINT fk_crew_member_station_id FOREIGN KEY (station_id) REFERENCES station (id) ON DELETE RESTRICT,
  CONSTRAINT fk_crew_member_alert_id FOREIGN KEY (alert_id) REFERENCES alert (id) ON DELETE RESTRICT,
  CONSTRAINT ck_crew_member_origin CHECK (origin IN ('ALERT', 'PLANNED_MISSION', 'MANUAL')),
  CONSTRAINT ck_crew_member_alert CHECK (origin <> 'ALERT' OR (alert_id IS NOT NULL AND vehicle_assignment_id IS NOT NULL))
);
CREATE INDEX ix_crew_member_intervention_id ON crew_member (intervention_id);
CREATE INDEX ix_crew_member_firefighter_id ON crew_member (firefighter_id);
CREATE INDEX ix_crew_member_vehicle_assignment_id ON crew_member (vehicle_assignment_id, intervention_id);
CREATE INDEX ix_crew_member_station_id ON crew_member (station_id);
CREATE UNIQUE INDEX ux_crew_member_active ON crew_member (firefighter_id) WHERE released_at IS NULL;
CREATE TRIGGER trg_crew_member_updated_at BEFORE UPDATE ON crew_member
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
