-- Drop currency check constraints that only allowed 'USD' and 'CDF'
ALTER TABLE till_transactions DROP CONSTRAINT IF EXISTS till_transactions_currency_check;
ALTER TABLE expenses DROP CONSTRAINT IF EXISTS expenses_currency_check;

-- Rename CDF → FRANCS in all rows
UPDATE till_transactions SET currency = 'FRANCS' WHERE currency = 'CDF';
UPDATE expenses SET currency = 'FRANCS' WHERE currency = 'CDF';

-- Recreate currency check constraints with the new FRANCS value
ALTER TABLE till_transactions ADD CONSTRAINT till_transactions_currency_check
    CHECK (currency IN ('USD', 'FRANCS'));
ALTER TABLE expenses ADD CONSTRAINT expenses_currency_check
    CHECK (currency IN ('USD', 'FRANCS'));

-- Drop and recreate the type check constraint to include USD_TO_FRANC_CONVERSION
ALTER TABLE till_transactions DROP CONSTRAINT IF EXISTS till_transactions_type_check;
ALTER TABLE till_transactions ADD CONSTRAINT till_transactions_type_check
    CHECK (type IN ('SALE_INCOME', 'EXPENSE', 'TILL_TO_BANK', 'FRANC_TO_USD_CONVERSION', 'USD_TO_FRANC_CONVERSION'));
