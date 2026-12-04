ALTER TABLE accounts  ALTER COLUMN currency TYPE VARCHAR(3) USING currency::varchar;
ALTER TABLE transfers ALTER COLUMN currency TYPE VARCHAR(3) USING currency::varchar;