
-- V10: Add nullable sale_id reference to till_transactions.
-- Used to link a SALE_INCOME entry back to the originating sale record,
-- so the entry can be reversed when the sale is deleted.

ALTER TABLE till_transactions ADD COLUMN IF NOT EXISTS sale_id UUID;
