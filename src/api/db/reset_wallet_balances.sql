-- Reset Wallet Balances Script
-- This script resets all wallet balances to 0 for testing purposes
-- 
-- WARNING: This will reset ALL wallet balances in the database!
-- Use this script when you want to start fresh with zero balances

BEGIN;

-- Reset all wallet balances to 0
UPDATE app.wallets 
SET balance_cents = 0, version = version + 1;

-- Display summary of reset operation
SELECT 
    'Wallets reset to 0:' as info, 
    COUNT(*) as count 
FROM app.wallets 
WHERE balance_cents = 0;

-- Show current wallet balances
SELECT 
    u.user_email,
    u.user_role,
    w.balance_cents,
    w.version
FROM app.users u
JOIN app.wallets w ON u.user_id = w.user_id
ORDER BY u.user_role, u.user_email;

COMMIT;
