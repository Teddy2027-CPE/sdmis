CREATE TABLE push_notification (
  id              bigint GENERATED ALWAYS AS IDENTITY,
  user_account_id bigint NOT NULL,
  type            varchar(30) NOT NULL,
  subject_id      bigint NOT NULL,
  sent_at         timestamptz NOT NULL DEFAULT now(),
  token_count     smallint NOT NULL,
  result          varchar(100),
  CONSTRAINT pk_push_notification PRIMARY KEY (id),
  CONSTRAINT fk_push_notification_user_account_id FOREIGN KEY (user_account_id) REFERENCES user_account (id) ON DELETE RESTRICT,
  CONSTRAINT ck_push_notification_type CHECK (type IN ('ALERT', 'MISSION_OPENED', 'MISSION_CONFIRMED', 'MISSION_UPDATED', 'MISSION_CANCELLED', 'REINFORCEMENT_RESPONSE'))
);
CREATE INDEX ix_push_notification_user_account_id ON push_notification (user_account_id);
CREATE INDEX ix_push_notification_sent_at ON push_notification (sent_at);
