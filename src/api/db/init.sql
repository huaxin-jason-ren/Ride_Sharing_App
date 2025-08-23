BEGIN;

CREATE TABLE IF NOT EXISTS app.schedules (
  driver_id     INTEGER PRIMARY KEY,
  timeslots_json TEXT NOT NULL
);

COMMIT;