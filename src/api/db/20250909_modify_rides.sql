BEGIN;

-- Create schema if not present (safe if already exists)
CREATE SCHEMA IF NOT EXISTS app;

-- If rides table does NOT exist, create the minimal version and stop.
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.tables
    WHERE table_schema = 'app' AND table_name = 'rides'
  ) THEN
CREATE TABLE app.rides (
                           ride_id         SERIAL PRIMARY KEY,
                           rider_user_id   INTEGER NOT NULL REFERENCES app.users(user_id) ON DELETE CASCADE,
                           driver_user_id  INTEGER     REFERENCES app.users(user_id) ON DELETE SET NULL,
                           pickup_postcode CHAR(4) NOT NULL,
                           drop_postcode   CHAR(4) NOT NULL,
                           scheduled_at    TIMESTAMPTZ NOT NULL,
                           price_cents     INTEGER NOT NULL CHECK (price_cents >= 0),
                           currency        CHAR(3)  NOT NULL DEFAULT 'AUD',
                           status          VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
                           created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
END IF;
END $$;

-- If rides DOES exist, alter it to match the minimal spec.
-- 1) Ensure pickup_postcode & drop_postcode are exactly 4 chars
ALTER TABLE app.rides
ALTER COLUMN pickup_postcode TYPE CHAR(4)
    USING LPAD(SUBSTRING(TRIM(pickup_postcode) FROM 1 FOR 4), 4, '0'),
  ALTER COLUMN drop_postcode   TYPE CHAR(4)
    USING LPAD(SUBSTRING(TRIM(drop_postcode)   FROM 1 FOR 4), 4, '0');

-- 2) Drop distance_km if it exists (idempotent)
DO $$
BEGIN
  IF EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = 'app' AND table_name = 'rides' AND column_name = 'distance_km'
  ) THEN
    EXECUTE 'ALTER TABLE app.rides DROP COLUMN distance_km';
END IF;
END $$;

-- 3) Ensure currency is 3 chars and default AUD
ALTER TABLE app.rides
ALTER COLUMN currency TYPE CHAR(3)
    USING SUBSTRING(TRIM(currency) FROM 1 FOR 3),
  ALTER COLUMN currency SET DEFAULT 'AUD',
  ALTER COLUMN currency SET NOT NULL;

-- 4) Ensure price_cents non-negative check exists (recreate robustly)
DO $$
BEGIN
  IF EXISTS (
    SELECT 1 FROM pg_constraint
    WHERE conname = 'rides_price_cents_nonneg'
  ) THEN
    EXECUTE 'ALTER TABLE app.rides DROP CONSTRAINT rides_price_cents_nonneg';
END IF;
END $$;

ALTER TABLE app.rides
    ADD CONSTRAINT rides_price_cents_nonneg CHECK (price_cents >= 0);

-- 5) Ensure status column exists and default
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema='app' AND table_name='rides' AND column_name='status'
  ) THEN
    EXECUTE 'ALTER TABLE app.rides ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT ''REQUESTED''';
ELSE
    EXECUTE 'ALTER TABLE app.rides ALTER COLUMN status SET DEFAULT ''REQUESTED''';
EXECUTE 'UPDATE app.rides SET status = COALESCE(status, ''REQUESTED'')';
EXECUTE 'ALTER TABLE app.rides ALTER COLUMN status SET NOT NULL';
END IF;
END $$;

-- 6) Ensure created_at exists with default now()
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema='app' AND table_name='rides' AND column_name='created_at'
  ) THEN
    EXECUTE 'ALTER TABLE app.rides ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT now()';
END IF;
END $$;

COMMIT;