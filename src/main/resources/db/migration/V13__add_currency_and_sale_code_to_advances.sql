-- Add currency and sale code to advances — nullable so existing records are unaffected
ALTER TABLE advances ADD COLUMN IF NOT EXISTS currency VARCHAR(20);
ALTER TABLE advances ADD COLUMN IF NOT EXISTS sale_code VARCHAR(255);
