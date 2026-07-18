
-- V9: Remove phone_number column from debts and advances tables.
-- The column was made nullable in V7 and is no longer mapped by any entity.

ALTER TABLE debts DROP COLUMN IF EXISTS phone_number;
ALTER TABLE advances DROP COLUMN IF EXISTS phone_number;
