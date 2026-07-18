-- Add item name and currency to debts — nullable so existing records are unaffected
ALTER TABLE debts ADD COLUMN IF NOT EXISTS item_name VARCHAR(255);
ALTER TABLE debts ADD COLUMN IF NOT EXISTS currency VARCHAR(20);
