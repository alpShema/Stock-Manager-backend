-- Weight is free text; drop the check constraint that restricted it to a fixed set of values
ALTER TABLE stock DROP CONSTRAINT IF EXISTS stock_weight_check;
