BEGIN;

-- Ensure schema exists
CREATE SCHEMA IF NOT EXISTS app;

-- Create enum type if not present
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1
    FROM pg_type t
    JOIN pg_namespace n ON n.oid = t.typnamespace
    WHERE t.typname = 'ride_status'
      AND n.nspname = 'app'
  ) THEN
CREATE TYPE app.ride_status AS ENUM (
      'REQUESTED','ACCEPTED','ENROUTE','COMPLETED','CANCELLED'
    );
END IF;
END
$$;

-- Create rides table (no distance_km; AU 4-digit postcodes; enum status)
CREATE TABLE IF NOT EXISTS app.rides (
    ride_id         SERIAL PRIMARY KEY,
    rider_user_id   INTEGER   NOT NULL REFERENCES app.users(user_id) ON DELETE CASCADE,
    driver_user_id  INTEGER            REFERENCES app.users(user_id) ON DELETE SET NULL,
    pickup_postcode CHAR(4)   NOT NULL,
    drop_postcode   CHAR(4)   NOT NULL,
    scheduled_at    TIMESTAMPTZ NOT NULL,
    price_cents     INTEGER   NOT NULL CHECK (price_cents >= 0),
    status          app.ride_status NOT NULL DEFAULT 'REQUESTED',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
    );

-- Helpful indexes
CREATE INDEX IF NOT EXISTS rides_rider_idx
    ON app.rides (rider_user_id, created_at DESC);

CREATE INDEX IF NOT EXISTS rides_driver_idx
    ON app.rides (driver_user_id, status, created_at DESC);

-- Enforce at most one active ride per rider (REQUESTED/ACCEPTED/ENROUTE)
CREATE UNIQUE INDEX IF NOT EXISTS one_active_ride_per_rider
    ON app.rides (rider_user_id)
    WHERE status IN ('REQUESTED','ACCEPTED','ENROUTE');

-- At most one active ride per driver (ACCEPTED/ENROUTE)
CREATE UNIQUE INDEX IF NOT EXISTS one_active_ride_per_driver
    ON app.rides (driver_user_id)
    WHERE driver_user_id IS NOT NULL
    AND status IN ('ACCEPTED','ENROUTE');

-- Wallets: one wallet per user, default 1,000,000,000 cents
CREATE TABLE IF NOT EXISTS app.wallets (
    user_id        INTEGER PRIMARY KEY REFERENCES app.users(user_id) ON DELETE CASCADE,
    balance_cents  INTEGER NOT NULL DEFAULT 1000000000 CHECK (balance_cents >= 0)
);

-- Ensure a wallet row exists for every user created so far
INSERT INTO app.wallets(user_id, balance_cents)
SELECT u.user_id, 0
FROM app.users u
LEFT JOIN app.wallets w ON w.user_id = u.user_id
WHERE w.user_id IS NULL;

COMMIT;
