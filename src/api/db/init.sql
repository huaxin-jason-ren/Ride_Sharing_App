BEGIN;

-- schema creation from previous step

CREATE TABLE IF NOT EXISTS app.test (
 test_value varchar(255)
);
COMMIT;