BEGIN;

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_type
    WHERE typname = 'ride_status'
      AND typnamespace = 'app'::regnamespace
  ) THEN
CREATE TYPE app.ride_status AS ENUM (
      'REQUESTED','ACCEPTED','ENROUTE','COMPLETED','CANCELLED'
    );
END IF;
END$$;

CREATE TABLE IF NOT EXISTS app.rides (
                                         ride_id           SERIAL PRIMARY KEY,
                                         rider_user_id     INTEGER NOT NULL REFERENCES app.users(user_id) ON DELETE CASCADE,
    driver_user_id    INTEGER     REFERENCES app.users(user_id) ON DELETE SET NULL,
    pickup_postcode   VARCHAR(10) NOT NULL,
    drop_postcode     VARCHAR(10) NOT NULL,
    scheduled_at      TIMESTAMPTZ NOT NULL,
    price_cents       INTEGER NOT NULL CHECK (price_cents >= 0),
    currency          VARCHAR(3)  NOT NULL DEFAULT 'AUD',
    distance_km       NUMERIC(6,2) NOT NULL CHECK (distance_km >= 0),
    status            app.ride_status NOT NULL DEFAULT 'REQUESTED',
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
    );

CREATE INDEX IF NOT EXISTS rides_rider_idx
    ON app.rides (rider_user_id, created_at DESC);

CREATE INDEX IF NOT EXISTS rides_driver_idx
    ON app.rides (driver_user_id, status, created_at DESC);

COMMIT;