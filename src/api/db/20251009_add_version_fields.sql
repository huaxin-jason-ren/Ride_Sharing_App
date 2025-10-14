BEGIN;

-- Add version field to app.users table
ALTER TABLE app.users 
ADD COLUMN IF NOT EXISTS version INTEGER NOT NULL DEFAULT 1;

-- Add version field to app.rides table
ALTER TABLE app.rides 
ADD COLUMN IF NOT EXISTS version INTEGER NOT NULL DEFAULT 1;

-- Add version field to app.schedules table
ALTER TABLE app.schedules 
ADD COLUMN IF NOT EXISTS version INTEGER NOT NULL DEFAULT 1;

-- Add version field to app.wallets table
ALTER TABLE app.wallets 
ADD COLUMN IF NOT EXISTS version INTEGER NOT NULL DEFAULT 1;

COMMIT;
