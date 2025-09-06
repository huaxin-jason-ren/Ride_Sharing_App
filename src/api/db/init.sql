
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
  user_id       INTEGER PRIMARY KEY REFERENCES app.users(user_id)
                   ON DELETE CASCADE, --change to user_id
  timeslots_json  JSONB NOT NULL
);



COMMIT;