
-- V3: Add new tables for Sales Audit, Debt, Advance, Till, Expenses, User Audit
-- Also add SUPER_ADMIN support (Role column already TEXT/VARCHAR)


-- Sales Audit
CREATE TABLE IF NOT EXISTS sales_audit (
    id UUID PRIMARY KEY,
    sales_id UUID NOT NULL,
    action VARCHAR(50) NOT NULL,
    performed_by VARCHAR(255) NOT NULL,
    performed_at TIMESTAMP NOT NULL,
    details TEXT
);

CREATE INDEX IF NOT EXISTS idx_sales_audit_sales_id ON sales_audit(sales_id);
CREATE INDEX IF NOT EXISTS idx_sales_audit_performed_at ON sales_audit(performed_at);

-- Debts
CREATE TABLE IF NOT EXISTS debts (
    id UUID PRIMARY KEY,
    customer_name VARCHAR(255) NOT NULL,
    phone_number VARCHAR(50),
    total_amount DECIMAL(15,2) NOT NULL,
    amount_paid DECIMAL(15,2) NOT NULL DEFAULT 0,
    remaining_amount DECIMAL(15,2) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    description TEXT,
    due_date DATE NOT NULL,
    recorded_by VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    last_updated_at TIMESTAMP,
    last_updated_by VARCHAR(255)
);

CREATE INDEX IF NOT EXISTS idx_debts_customer_name ON debts(customer_name);
CREATE INDEX IF NOT EXISTS idx_debts_status ON debts(status);

-- Debt Audit
CREATE TABLE IF NOT EXISTS debt_audit (
    id UUID PRIMARY KEY,
    debt_id UUID NOT NULL,
    action VARCHAR(50) NOT NULL,
    performed_by VARCHAR(255) NOT NULL,
    performed_at TIMESTAMP NOT NULL,
    details TEXT
);

CREATE INDEX IF NOT EXISTS idx_debt_audit_debt_id ON debt_audit(debt_id);

-- Advances
CREATE TABLE IF NOT EXISTS advances (
    id UUID PRIMARY KEY,
    customer_name VARCHAR(255) NOT NULL,
    phone_number VARCHAR(50),
    amount DECIMAL(15,2) NOT NULL,
    description TEXT,
    date DATE NOT NULL,
    recorded_by VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    last_updated_at TIMESTAMP,
    last_updated_by VARCHAR(255)
);

CREATE INDEX IF NOT EXISTS idx_advances_customer_name ON advances(customer_name);

-- Advance Audit
CREATE TABLE IF NOT EXISTS advance_audit (
    id UUID PRIMARY KEY,
    advance_id UUID NOT NULL,
    action VARCHAR(50) NOT NULL,
    performed_by VARCHAR(255) NOT NULL,
    performed_at TIMESTAMP NOT NULL,
    details TEXT
);

-- Till Transactions
CREATE TABLE IF NOT EXISTS till_transactions (
    id UUID PRIMARY KEY,
    type VARCHAR(50) NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    currency VARCHAR(10) NOT NULL,
    description TEXT,
    recorded_by VARCHAR(255) NOT NULL,
    transaction_date TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_till_transactions_type ON till_transactions(type);
CREATE INDEX IF NOT EXISTS idx_till_transactions_currency ON till_transactions(currency);
CREATE INDEX IF NOT EXISTS idx_till_transactions_date ON till_transactions(transaction_date);

-- Till Transaction Audit
CREATE TABLE IF NOT EXISTS till_transaction_audit (
    id UUID PRIMARY KEY,
    transaction_id UUID NOT NULL,
    action VARCHAR(50) NOT NULL,
    performed_by VARCHAR(255) NOT NULL,
    performed_at TIMESTAMP NOT NULL,
    details TEXT
);

-- Expenses
CREATE TABLE IF NOT EXISTS expenses (
    id UUID PRIMARY KEY,
    description VARCHAR(500) NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    currency VARCHAR(10) NOT NULL,
    recorded_by VARCHAR(255) NOT NULL,
    expense_date TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_expenses_date ON expenses(expense_date);

-- Expense Audit
CREATE TABLE IF NOT EXISTS expense_audit (
    id UUID PRIMARY KEY,
    expense_id UUID NOT NULL,
    action VARCHAR(50) NOT NULL,
    performed_by VARCHAR(255) NOT NULL,
    performed_at TIMESTAMP NOT NULL,
    details TEXT
);

-- User Audit
CREATE TABLE IF NOT EXISTS user_audit (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    action VARCHAR(50) NOT NULL,
    performed_by VARCHAR(255) NOT NULL,
    performed_at TIMESTAMP NOT NULL,
    details TEXT
);

CREATE INDEX IF NOT EXISTS idx_user_audit_user_id ON user_audit(user_id);

-- Add createdAt to users table if not already present
ALTER TABLE users ADD COLUMN IF NOT EXISTS created_at TIMESTAMP;
UPDATE users SET created_at = NOW() WHERE created_at IS NULL;

-- Drop Hibernate's auto-generated role check constraint so SUPER_ADMIN is accepted
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;

-- Seed a SUPER_ADMIN user (safe insert — no unique constraint dependency)
INSERT INTO users (id, firstname, lastname, email, password, phone_number, role, created_at)
SELECT
    '00000000-0000-0000-0000-000000000099',
    'Super', 'Admin', 'superadmin@dalyda.com',
    '$2a$10$PhjaWyZAZCp1fkfwsHesiu2sJ4wmStZB2AiQzsTGnopbokJ2dkzC.',
    '+250000000000', 'SUPER_ADMIN', NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'superadmin@dalyda.com');
