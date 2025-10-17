SELECT * from app.users;
SELECT * from app.refresh_token;
SELECT * from app.schedules;
SELECT * from app.payment_records;
SELECT * from app.wallets;
SELECT * from app.rides;

---Concurrency test1
--delete all related rides
DELETE FROM app.rides
WHERE rider_user_id IN (45, 64, 65, 66, 96, 43, 40, 44, 41, 42);
-- set all wallet balance cents =0,version=1
UPDATE app.wallets SET balance_cents = 0, version = 1
WHERE user_id IN (
  34, 39, 48, 49, 50, 51, 52, 53, 54, 55,
  56, 57, 58, 85, 59, 60, 88, 61, 62, 91,
  45, 64, 65, 66, 96, 43, 40, 44, 41, 42
);

--after testing
SELECT *
FROM app.rides
WHERE rider_user_id IN (45, 64, 65, 66, 96, 43, 40, 44, 41, 42);





-----concurrency test2
--delete all related rides
DELETE FROM app.rides
WHERE rider_user_id IN (45, 64, 65, 66, 96, 43, 40, 44, 41, 42);
-- set all wallet balance cents =0,version=1
UPDATE app.wallets SET balance_cents = 0, version = 1
WHERE user_id IN (
  34, 39, 48, 49, 50, 51, 52, 53, 54, 55,
  56, 57, 58, 85, 59, 60, 88, 61, 62, 91,
  45, 64, 65, 66, 96, 43, 40, 44, 41, 42
);



---after testing:
SELECT *
FROM app.rides
WHERE rider_user_id IN (45, 64, 65, 66, 96, 43, 40, 44, 41, 42);
---select 10 rider wallet
SELECT *
FROM app.wallets
WHERE user_id IN (45, 64, 65, 66, 96, 43, 40, 44, 41, 42);
---select 10 driver wallet
SELECT *
FROM app.wallets
WHERE user_id IN (34, 39, 48, 49, 50, 51, 52, 53, 54, 55);

