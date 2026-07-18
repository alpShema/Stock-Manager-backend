
-- V5: Add missing indexes for audit trail lookup queries
-- added in advance_audit, till_transaction_audit, expense_audit


CREATE INDEX IF NOT EXISTS idx_advance_audit_advance_id
    ON advance_audit (advance_id);

CREATE INDEX IF NOT EXISTS idx_till_transaction_audit_transaction_id
    ON till_transaction_audit (transaction_id);

CREATE INDEX IF NOT EXISTS idx_expense_audit_expense_id
    ON expense_audit (expense_id);
