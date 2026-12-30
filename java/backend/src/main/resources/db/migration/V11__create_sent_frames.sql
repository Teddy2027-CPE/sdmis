CREATE TABLE sent_frame (
  id              bigint GENERATED ALWAYS AS IDENTITY,
  vehicle_id      bigint NOT NULL,
  frame_type      smallint NOT NULL,
  sequence_number bigint NOT NULL,
  intervention_id bigint,
  frame           bytea NOT NULL,
  status          varchar(20) NOT NULL DEFAULT 'PENDING',
  emission_count  smallint NOT NULL DEFAULT 0,
  sent_at         timestamptz,
  deadline_at     timestamptz,
  acknowledged_at timestamptz,
  CONSTRAINT pk_sent_frame PRIMARY KEY (id),
  CONSTRAINT fk_sent_frame_vehicle_id FOREIGN KEY (vehicle_id) REFERENCES vehicle (id) ON DELETE RESTRICT,
  CONSTRAINT fk_sent_frame_intervention_id FOREIGN KEY (intervention_id) REFERENCES intervention (id) ON DELETE RESTRICT,
  CONSTRAINT ck_sent_frame_status CHECK (status IN ('PENDING', 'SENT', 'ACKNOWLEDGED', 'FAILED'))
);
CREATE UNIQUE INDEX ux_sent_frame_pending ON sent_frame (vehicle_id, sequence_number)
  WHERE status IN ('PENDING', 'SENT');
CREATE INDEX ix_sent_frame_vehicle_id ON sent_frame (vehicle_id, id);
CREATE INDEX ix_sent_frame_intervention_id ON sent_frame (intervention_id);
