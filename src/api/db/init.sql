
BEGIN;

CREATE SCHEMA IF NOT EXISTS app;

CREATE TABLE IF NOT EXISTS app.users(
    user_id     SERIAL PRIMARY KEY,   -- auto increment identity
    user_name        VARCHAR(100) NOT NULL,
    user_email       VARCHAR(255) UNIQUE NOT NULL,
    user_password    VARCHAR(255) NOT NULL,
    user_role        VARCHAR(10) NOT NULL 
					CHECK (user_role IN ('RIDER','DRIVER'))
);

CREATE TABLE IF NOT EXISTS app.schedules (
  driver_id       INTEGER PRIMARY KEY REFERENCES app.users(user_id)
                   ON DELETE CASCADE, 
  timeslots_json  JSONB NOT NULL
);

CREATE TABLE app.refresh_token (
   id uuid NOT NULL UNIQUE,
   token_id VARCHAR(36) NOT NULL,
   email VARCHAR(255) NOT NULL,
   PRIMARY KEY (id)
);

CREATE INDEX refresh_token_username
    ON app.refresh_token (email);


COMMIT;