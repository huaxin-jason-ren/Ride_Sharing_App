-- Sample Data for 8AM Express Application
-- This script populates the database with minimal test data for assessment purposes
-- 
-- Test Users:
-- 1. Rider with sufficient balance (can request rides successfully)
-- 2. Rider with insufficient balance (will fail when requesting rides)
-- 3. Driver (can view and accept rides)

-- Password for all users is "password123" (hashed with BCrypt)

-- Start transaction
BEGIN;

-- 1. Rider with sufficient balance ($10,000.00)
INSERT INTO app.users (user_name, user_email, user_password, user_role) VALUES 
('Sarah Johnson', 'sarah.johnson@email.com', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVEFDi', 'RIDER')
ON CONFLICT (user_email) DO NOTHING;

-- 2. Rider with insufficient balance ($5.00)
INSERT INTO app.users (user_name, user_email, user_password, user_role) VALUES 
('Michael Chen', 'michael.chen@email.com', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVEFDi', 'RIDER')
ON CONFLICT (user_email) DO NOTHING;

-- 3. Driver
INSERT INTO app.users (user_name, user_email, user_password, user_role) VALUES 
('David Rodriguez', 'david.rodriguez@email.com', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVEFDi', 'DRIVER')
ON CONFLICT (user_email) DO NOTHING;

-- Create wallets for users (using the auto-generated user IDs)
-- Only insert if wallet doesn't already exist
-- Sarah Johnson: $10,000.00 (1,000,000 cents) - sufficient balance
INSERT INTO app.wallets (user_id, balance_cents) 
SELECT user_id, 1000000 FROM app.users WHERE user_email = 'sarah.johnson@email.com'
ON CONFLICT (user_id) DO NOTHING;

-- Michael Chen: $5.00 (500 cents) - insufficient balance for most rides
INSERT INTO app.wallets (user_id, balance_cents) 
SELECT user_id, 500 FROM app.users WHERE user_email = 'michael.chen@email.com'
ON CONFLICT (user_id) DO NOTHING;

-- David Rodriguez: $10,000.00 (1,000,000 cents) - driver wallet
INSERT INTO app.wallets (user_id, balance_cents) 
SELECT user_id, 1000000 FROM app.users WHERE user_email = 'david.rodriguez@email.com'
ON CONFLICT (user_id) DO NOTHING;

-- Display summary of created data
SELECT 'Users created:' as info, COUNT(*) as count FROM app.users
UNION ALL
SELECT 'Wallets created:', COUNT(*) FROM app.wallets;

-- Commit transaction
COMMIT;
