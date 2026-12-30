CREATE TABLE idempotency_key (
  user_account_id     bigint NOT NULL,
  key                 uuid NOT NULL,
  request_fingerprint bytea NOT NULL,
  method_route        varchar(200) NOT NULL,
  http_status         smallint,
  response_body       jsonb,
  created_at          timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT pk_idempotency_key PRIMARY KEY (user_account_id, key),
  CONSTRAINT fk_idempotency_key_user_account_id FOREIGN KEY (user_account_id) REFERENCES user_account (id) ON DELETE RESTRICT
);
CREATE INDEX ix_idempotency_key_created_at ON idempotency_key (created_at);
