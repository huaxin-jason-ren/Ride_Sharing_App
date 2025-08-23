BEGIN;

CREATE TABLE IF NOT EXISTS app.schedules (
  driver_id       INTEGER PRIMARY KEY,
  timeslots_json  JSONB NOT NULL
);

COMMIT;