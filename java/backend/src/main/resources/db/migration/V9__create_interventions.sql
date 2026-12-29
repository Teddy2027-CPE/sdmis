CREATE TABLE intervention (
  id                         bigint GENERATED ALWAYS AS IDENTITY,
  incident_id                bigint NOT NULL,
  radio_number               integer,
  status                     varchar(30) NOT NULL,
  mode                       varchar(20) NOT NULL,
  reason                     varchar(20) NOT NULL,
  proposed_firefighter_count smallint,
  missing_resources          jsonb,
  validated_by               bigint,
  validated_at               timestamptz,
  completed_at               timestamptz,
  cancelled_at               timestamptz,
  version                    integer NOT NULL DEFAULT 0,
  created_at                 timestamptz NOT NULL DEFAULT now(),
  updated_at                 timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT pk_intervention PRIMARY KEY (id),
  CONSTRAINT uq_intervention_id_incident_id UNIQUE (id, incident_id),
  CONSTRAINT fk_intervention_incident_id FOREIGN KEY (incident_id) REFERENCES incident (id) ON DELETE RESTRICT,
  CONSTRAINT fk_intervention_validated_by FOREIGN KEY (validated_by) REFERENCES user_account (id) ON DELETE RESTRICT,
  CONSTRAINT ck_intervention_status CHECK (status IN ('PROPOSED', 'DISPATCHED', 'IN_PROGRESS', 'ON_SITE', 'COMPLETED', 'REJECTED', 'CANCELLED')),
  CONSTRAINT ck_intervention_mode CHECK (mode IN ('AUTO', 'MANUAL')),
  CONSTRAINT ck_intervention_reason CHECK (reason IN ('INITIAL', 'REINFORCEMENT', 'ESCALATION', 'PLANNED_MISSION')),
  CONSTRAINT ck_intervention_radio_number_range CHECK (radio_number BETWEEN 1 AND 65535),
  CONSTRAINT ck_intervention_validated CHECK (status IN ('PROPOSED', 'REJECTED', 'CANCELLED') OR (validated_by IS NOT NULL AND validated_at IS NOT NULL)),
  CONSTRAINT ck_intervention_radio_number CHECK (status IN ('PROPOSED', 'REJECTED', 'CANCELLED') OR radio_number IS NOT NULL)
);
CREATE INDEX ix_intervention_incident_id ON intervention (incident_id);
CREATE INDEX ix_intervention_validated_by ON intervention (validated_by);
CREATE UNIQUE INDEX ux_intervention_proposed_incident ON intervention (incident_id) WHERE status = 'PROPOSED';
CREATE UNIQUE INDEX ux_intervention_active_radio_number ON intervention (radio_number)
  WHERE status IN ('DISPATCHED', 'IN_PROGRESS', 'ON_SITE');
CREATE TRIGGER trg_intervention_updated_at BEFORE UPDATE ON intervention
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE vehicle_assignment (
  id                            bigint GENERATED ALWAYS AS IDENTITY,
  intervention_id               bigint NOT NULL,
  vehicle_id                    bigint NOT NULL,
  station_id                    bigint NOT NULL,
  status                        varchar(30) NOT NULL,
  radio_number                  integer,
  distance_m                    integer,
  travel_time_s                 integer,
  proposal_rank                 smallint,
  compatibility_override        boolean NOT NULL DEFAULT false,
  mission_order_acknowledged_at timestamptz,
  alert_round                   smallint NOT NULL DEFAULT 0,
  crew_complete_at              timestamptz,
  departed_at                   timestamptz,
  arrived_at                    timestamptz,
  work_completed_at             timestamptz,
  returned_at                   timestamptz,
  last_status_frame_at          timestamptz,
  created_at                    timestamptz NOT NULL DEFAULT now(),
  updated_at                    timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT pk_vehicle_assignment PRIMARY KEY (id),
  CONSTRAINT uq_vehicle_assignment_id_intervention_id UNIQUE (id, intervention_id),
  CONSTRAINT uq_vehicle_assignment_intervention_id_vehicle_id UNIQUE (intervention_id, vehicle_id),
  CONSTRAINT fk_vehicle_assignment_intervention_id FOREIGN KEY (intervention_id) REFERENCES intervention (id) ON DELETE RESTRICT,
  CONSTRAINT fk_vehicle_assignment_vehicle_id FOREIGN KEY (vehicle_id) REFERENCES vehicle (id) ON DELETE RESTRICT,
  CONSTRAINT fk_vehicle_assignment_station_id FOREIGN KEY (station_id) REFERENCES station (id) ON DELETE RESTRICT,
  CONSTRAINT ck_vehicle_assignment_status CHECK (status IN ('PROPOSED', 'REMOVED', 'DISPATCHED', 'EN_ROUTE', 'ON_SITE', 'RETURNING', 'COMPLETED', 'CANCELLED', 'INTERRUPTED')),
  CONSTRAINT ck_vehicle_assignment_radio_number CHECK (status IN ('PROPOSED', 'REMOVED') OR radio_number IS NOT NULL)
);
CREATE INDEX ix_vehicle_assignment_vehicle_id ON vehicle_assignment (vehicle_id);
CREATE INDEX ix_vehicle_assignment_station_id ON vehicle_assignment (station_id);
CREATE UNIQUE INDEX ux_vehicle_assignment_active ON vehicle_assignment (vehicle_id)
  WHERE status IN ('DISPATCHED', 'EN_ROUTE', 'ON_SITE', 'RETURNING');
CREATE TRIGGER trg_vehicle_assignment_updated_at BEFORE UPDATE ON vehicle_assignment
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

ALTER TABLE incident_event
  ADD COLUMN intervention_id bigint,
  ADD CONSTRAINT fk_incident_event_intervention_id FOREIGN KEY (intervention_id, incident_id)
    REFERENCES intervention (id, incident_id) ON DELETE RESTRICT;
CREATE INDEX ix_incident_event_intervention_id ON incident_event (intervention_id, incident_id);

GRANT SELECT ON intervention, vehicle_assignment TO sdmis_decision;
GRANT INSERT (incident_id, status, mode, reason, proposed_firefighter_count, missing_resources)
  ON intervention TO sdmis_decision;
GRANT INSERT (intervention_id, vehicle_id, station_id, status, distance_m, travel_time_s, proposal_rank)
  ON vehicle_assignment TO sdmis_decision;
