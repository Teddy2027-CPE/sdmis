CREATE TABLE user_account (
  id           bigint GENERATED ALWAYS AS IDENTITY,
  keycloak_sub varchar(255) NOT NULL,
  username     varchar(100) NOT NULL,
  last_name    varchar(100) NOT NULL,
  first_name   varchar(100) NOT NULL,
  account_type varchar(30) NOT NULL DEFAULT 'HUMAN',
  active       boolean NOT NULL DEFAULT true,
  created_at   timestamptz NOT NULL DEFAULT now(),
  updated_at   timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT pk_user_account PRIMARY KEY (id),
  CONSTRAINT uq_user_account_keycloak_sub UNIQUE (keycloak_sub),
  CONSTRAINT uq_user_account_username UNIQUE (username),
  CONSTRAINT ck_user_account_account_type CHECK (account_type IN ('HUMAN', 'SIMULATED_OPERATOR', 'SIMULATED_FIREFIGHTER'))
);
CREATE TRIGGER trg_user_account_updated_at BEFORE UPDATE ON user_account
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE firefighter (
  user_account_id   bigint NOT NULL,
  station_id        bigint NOT NULL,
  status            varchar(30) NOT NULL DEFAULT 'UNAVAILABLE',
  status_changed_at timestamptz NOT NULL DEFAULT now(),
  active            boolean NOT NULL DEFAULT true,
  version           integer NOT NULL DEFAULT 0,
  created_at        timestamptz NOT NULL DEFAULT now(),
  updated_at        timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT pk_firefighter PRIMARY KEY (user_account_id),
  CONSTRAINT fk_firefighter_user_account_id FOREIGN KEY (user_account_id) REFERENCES user_account (id) ON DELETE RESTRICT,
  CONSTRAINT fk_firefighter_station_id FOREIGN KEY (station_id) REFERENCES station (id) ON DELETE RESTRICT,
  CONSTRAINT ck_firefighter_status CHECK (status IN ('UNAVAILABLE', 'AVAILABLE', 'ALERTED', 'MOBILIZED'))
);
CREATE INDEX ix_firefighter_station_id ON firefighter (station_id);
CREATE INDEX ix_firefighter_station_status ON firefighter (station_id, status) WHERE active;
CREATE TRIGGER trg_firefighter_updated_at BEFORE UPDATE ON firefighter
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE fcm_token (
  id              bigint GENERATED ALWAYS AS IDENTITY,
  user_account_id bigint NOT NULL,
  token           varchar(512) NOT NULL,
  platform        varchar(10) NOT NULL,
  updated_at      timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT pk_fcm_token PRIMARY KEY (id),
  CONSTRAINT uq_fcm_token_token UNIQUE (token),
  CONSTRAINT fk_fcm_token_user_account_id FOREIGN KEY (user_account_id) REFERENCES user_account (id) ON DELETE RESTRICT,
  CONSTRAINT ck_fcm_token_platform CHECK (platform IN ('ANDROID', 'IOS'))
);
CREATE INDEX ix_fcm_token_user_account_id ON fcm_token (user_account_id);
CREATE TRIGGER trg_fcm_token_updated_at BEFORE UPDATE ON fcm_token
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
