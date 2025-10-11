BEGIN;

-- Create payment_records table
CREATE TABLE IF NOT EXISTS app.payment_records (
    payment_record_id SERIAL PRIMARY KEY,
    ride_id           INTEGER NOT NULL REFERENCES app.rides(ride_id) ON DELETE CASCADE,
    payment_timestamp TIMESTAMPTZ NOT NULL DEFAULT now(),
    amount_cents      INTEGER NOT NULL CHECK (amount_cents >= 0),
    version           INTEGER NOT NULL DEFAULT 1
);

-- Add version column to payment_records table (if not already added)
ALTER TABLE app.payment_records ADD COLUMN IF NOT EXISTS version INTEGER NOT NULL DEFAULT 1;

-- Create index for efficient queries by ride_id
CREATE INDEX IF NOT EXISTS payment_records_ride_idx
    ON app.payment_records (ride_id, payment_timestamp DESC);

COMMIT;
