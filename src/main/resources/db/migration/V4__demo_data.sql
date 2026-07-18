
-- V4 — Demo data for all new tables
--
-- Covers: sales_audit, debts, debt_audit, advances, advance_audit,
--         till_transactions, till_transaction_audit, expenses,
--         expense_audit, user_audit
--
-- Login credentials (all same password):
--   superadmin@dalyda.com  →  password  (SUPER_ADMIN)
--   admin@dalyda.com       →  password  (ADMIN)
--   user@dalyda.com        →  password  (USER)


-- ─── Ensure SUPER_ADMIN user has created_at ───────────────────────────────────
UPDATE users SET created_at = NOW() - INTERVAL '60 days'
WHERE email = 'superadmin@dalyda.com' AND created_at IS NULL;

UPDATE users SET created_at = NOW() - INTERVAL '30 days'
WHERE email = 'admin@dalyda.com' AND created_at IS NULL;

UPDATE users SET created_at = NOW() - INTERVAL '20 days'
WHERE email = 'user@dalyda.com' AND created_at IS NULL;

-- ─── Sales Audit ─────────────────────────────────────────────────────────────
-- Audit entries for V2 seed sales
INSERT INTO sales_audit (id, sales_id, action, performed_by, performed_at, details)
VALUES
    ('a0000000-0000-0000-0001-000000000001',
     '20000000-0000-0000-0000-000000000001', 'ADD', 'user@dalyda.com',
     NOW() - INTERVAL '5 days',
     'Sale created: 10 units of Cotton Bale Grade A at $85.00 each, total $850.00'),

    ('a0000000-0000-0000-0001-000000000002',
     '20000000-0000-0000-0000-000000000002', 'ADD', 'user@dalyda.com',
     NOW() - INTERVAL '4 days',
     'Sale created: 5 units of Cotton Bale Grade B at $110.00 each, total $550.00'),

    ('a0000000-0000-0000-0001-000000000003',
     '20000000-0000-0000-0000-000000000003', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '2 days',
     'Sale created: 20 units of Mixed Textile Bag at $45.50 each, total $910.00'),

    ('a0000000-0000-0000-0001-000000000004',
     '20000000-0000-0000-0000-000000000004', 'ADD', 'user@dalyda.com',
     NOW() - INTERVAL '1 day',
     'Sale created: 30 units of Synthetic Fibre Bag at $30.00 each, total $900.00'),

    -- Update audit: someone changed the quantity on sale 3
    ('a0000000-0000-0000-0001-000000000005',
     '20000000-0000-0000-0000-000000000003', 'UPDATE', 'admin@dalyda.com',
     NOW() - INTERVAL '1 day',
     'Quantity adjusted from 20 to 20 (no change). Price confirmed at $45.50.')

ON CONFLICT (id) DO NOTHING;

-- ─── Debts ───────────────────────────────────────────────────────────────────
INSERT INTO debts (id, customer_name, total_amount, amount_paid,
                   remaining_amount, status, due_date,
                   recorded_by, created_at, last_updated_at, last_updated_by)
VALUES
    -- 1. Fully PAID debt
    ('b0000000-0000-0000-0001-000000000001',
     'Jean-Pierre Mutabazi',
     500.00, 500.00, 0.00, 'PAID',
     CURRENT_DATE - 5,
     'admin@dalyda.com', NOW() - INTERVAL '15 days',
     NOW() - INTERVAL '3 days', 'admin@dalyda.com'),

    -- 2. PARTIALLY_PAID debt
    ('b0000000-0000-0000-0001-000000000002',
     'Marie Uwimana',
     1200.00, 400.00, 800.00, 'PARTIALLY_PAID',
     CURRENT_DATE + 14,
     'user@dalyda.com', NOW() - INTERVAL '10 days',
     NOW() - INTERVAL '2 days', 'user@dalyda.com'),

    -- 3. PENDING debt (recent, due next month)
    ('b0000000-0000-0000-0001-000000000003',
     'Emmanuel Nkurunziza',
     750.00, 0.00, 750.00, 'PENDING',
     CURRENT_DATE + 30,
     'admin@dalyda.com', NOW() - INTERVAL '3 days',
     NULL, NULL),

    -- 4. PENDING debt — overdue
    ('b0000000-0000-0000-0001-000000000004',
     'Claudine Ingabire',
     320.00, 0.00, 320.00, 'PENDING',
     CURRENT_DATE - 7,
     'user@dalyda.com', NOW() - INTERVAL '20 days',
     NULL, NULL)

ON CONFLICT (id) DO NOTHING;

-- ─── Debt Audit ──────────────────────────────────────────────────────────────
INSERT INTO debt_audit (id, debt_id, action, performed_by, performed_at, details)
VALUES
    ('c0000000-0000-0000-0001-000000000001',
     'b0000000-0000-0000-0001-000000000001', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '15 days',
     'Debt created for Jean-Pierre Mutabazi. Total: $500.00'),

    ('c0000000-0000-0000-0001-000000000002',
     'b0000000-0000-0000-0001-000000000001', 'UPDATE', 'admin@dalyda.com',
     NOW() - INTERVAL '3 days',
     'Payment of $500.00 recorded. Status changed to PAID. Remaining: $0.00'),

    ('c0000000-0000-0000-0001-000000000003',
     'b0000000-0000-0000-0001-000000000002', 'ADD', 'user@dalyda.com',
     NOW() - INTERVAL '10 days',
     'Debt created for Marie Uwimana. Total: $1200.00'),

    ('c0000000-0000-0000-0001-000000000004',
     'b0000000-0000-0000-0001-000000000002', 'UPDATE', 'user@dalyda.com',
     NOW() - INTERVAL '2 days',
     'Partial payment of $400.00 recorded. Status changed to PARTIALLY_PAID. Remaining: $800.00'),

    ('c0000000-0000-0000-0001-000000000005',
     'b0000000-0000-0000-0001-000000000003', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '3 days',
     'Debt created for Emmanuel Nkurunziza. Total: $750.00'),

    ('c0000000-0000-0000-0001-000000000006',
     'b0000000-0000-0000-0001-000000000004', 'ADD', 'user@dalyda.com',
     NOW() - INTERVAL '20 days',
     'Debt created for Claudine Ingabire. Total: $320.00')

ON CONFLICT (id) DO NOTHING;

-- ─── Advances ────────────────────────────────────────────────────────────────
INSERT INTO advances (id, customer_name, amount,
                      date, recorded_by, created_at, last_updated_at, last_updated_by)
VALUES
    ('d0000000-0000-0000-0001-000000000001',
     'Patrick Habimana',
     200.00,
     CURRENT_DATE - 7,
     'admin@dalyda.com', NOW() - INTERVAL '7 days', NULL, NULL),

    ('d0000000-0000-0000-0001-000000000002',
     'Solange Mukamana',
     500.00,
     CURRENT_DATE - 4,
     'user@dalyda.com', NOW() - INTERVAL '4 days', NULL, NULL),

    ('d0000000-0000-0000-0001-000000000003',
     'Celestin Nzeyimana',
     150.00,
     CURRENT_DATE - 1,
     'admin@dalyda.com', NOW() - INTERVAL '1 day',
     NOW(), 'admin@dalyda.com'),

    ('d0000000-0000-0000-0001-000000000004',
     'Diane Kayitesi',
     350.00,
     CURRENT_DATE,
     'user@dalyda.com', NOW(), NULL, NULL)

ON CONFLICT (id) DO NOTHING;

-- ─── Advance Audit ───────────────────────────────────────────────────────────
INSERT INTO advance_audit (id, advance_id, action, performed_by, performed_at, details)
VALUES
    ('e0000000-0000-0000-0001-000000000001',
     'd0000000-0000-0000-0001-000000000001', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '7 days',
     'Advance created for Patrick Habimana. Amount: $200.00'),

    ('e0000000-0000-0000-0001-000000000002',
     'd0000000-0000-0000-0001-000000000002', 'ADD', 'user@dalyda.com',
     NOW() - INTERVAL '4 days',
     'Advance created for Solange Mukamana. Amount: $500.00'),

    ('e0000000-0000-0000-0001-000000000003',
     'd0000000-0000-0000-0001-000000000003', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '1 day',
     'Advance created for Celestin Nzeyimana. Amount: $150.00'),

    ('e0000000-0000-0000-0001-000000000004',
     'd0000000-0000-0000-0001-000000000003', 'UPDATE', 'admin@dalyda.com',
     NOW(),
     'Description updated to include order details.'),

    ('e0000000-0000-0000-0001-000000000005',
     'd0000000-0000-0000-0001-000000000004', 'ADD', 'user@dalyda.com',
     NOW(),
     'Advance created for Diane Kayitesi. Amount: $350.00')

ON CONFLICT (id) DO NOTHING;

-- ─── Till Transactions ───────────────────────────────────────────────────────
-- Covers: SALE_INCOME (USD + CDF), EXPENSE, TILL_TO_BANK, FRANC_TO_USD_CONVERSION
INSERT INTO till_transactions (id, type, amount, currency, description, recorded_by, transaction_date)
VALUES
    -- Sale income in USD
    ('f0000000-0000-0000-0001-000000000001',
     'SALE_INCOME', 850.00, 'USD',
     'Cotton Bale Grade A sale — 10 units', 'user@dalyda.com',
     NOW() - INTERVAL '5 days'),

    ('f0000000-0000-0000-0001-000000000002',
     'SALE_INCOME', 550.00, 'USD',
     'Cotton Bale Grade B sale — 5 units', 'user@dalyda.com',
     NOW() - INTERVAL '4 days'),

    ('f0000000-0000-0000-0001-000000000003',
     'SALE_INCOME', 910.00, 'USD',
     'Mixed Textile Bag sale — 20 units', 'admin@dalyda.com',
     NOW() - INTERVAL '2 days'),

    -- Sale income in CDF
    ('f0000000-0000-0000-0001-000000000004',
     'SALE_INCOME', 270000.00, 'CDF',
     'Synthetic Fibre Bag sale — 30 units (CDF)', 'user@dalyda.com',
     NOW() - INTERVAL '1 day'),

    -- Expense in USD
    ('f0000000-0000-0000-0001-000000000005',
     'EXPENSE', 120.00, 'USD',
     'Warehouse rent — monthly payment', 'admin@dalyda.com',
     NOW() - INTERVAL '3 days'),

    -- Expense in CDF
    ('f0000000-0000-0000-0001-000000000006',
     'EXPENSE', 45000.00, 'CDF',
     'Transport fees — loading and delivery', 'user@dalyda.com',
     NOW() - INTERVAL '2 days'),

    -- Till to bank
    ('f0000000-0000-0000-0001-000000000007',
     'TILL_TO_BANK', 500.00, 'USD',
     'Weekly transfer to EQUITY Bank account', 'admin@dalyda.com',
     NOW() - INTERVAL '1 day'),

    -- CDF to USD conversion — CDF outflow
    ('f0000000-0000-0000-0001-000000000008',
     'FRANC_TO_USD_CONVERSION', 100000.00, 'CDF',
     'CDF converted to USD at 2800 rate', 'admin@dalyda.com',
     NOW()),

    -- CDF to USD conversion — USD inflow
    ('f0000000-0000-0000-0001-000000000009',
     'FRANC_TO_USD_CONVERSION', 35.71, 'USD',
     'USD received from CDF conversion at 2800 rate', 'admin@dalyda.com',
     NOW())

ON CONFLICT (id) DO NOTHING;

-- ─── Till Transaction Audit ──────────────────────────────────────────────────
INSERT INTO till_transaction_audit (id, transaction_id, action, performed_by, performed_at, details)
VALUES
    ('a6000000-0000-0000-0001-000000000001',
     'f0000000-0000-0000-0001-000000000001', 'ADD', 'user@dalyda.com',
     NOW() - INTERVAL '5 days',
     'SALE_INCOME of $850.00 USD recorded'),

    ('a6000000-0000-0000-0001-000000000002',
     'f0000000-0000-0000-0001-000000000005', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '3 days',
     'EXPENSE of $120.00 USD recorded — Warehouse rent'),

    ('a6000000-0000-0000-0001-000000000003',
     'f0000000-0000-0000-0001-000000000007', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '1 day',
     'TILL_TO_BANK of $500.00 USD transferred to bank'),

    ('a6000000-0000-0000-0001-000000000004',
     'f0000000-0000-0000-0001-000000000008', 'ADD', 'admin@dalyda.com',
     NOW(),
     'FRANC_TO_USD_CONVERSION: 100,000 CDF out'),

    ('a6000000-0000-0000-0001-000000000005',
     'f0000000-0000-0000-0001-000000000009', 'ADD', 'admin@dalyda.com',
     NOW(),
     'FRANC_TO_USD_CONVERSION: $35.71 USD in')

ON CONFLICT (id) DO NOTHING;

-- ─── Expenses ────────────────────────────────────────────────────────────────
INSERT INTO expenses (id, description, amount, currency, recorded_by, expense_date)
VALUES
    ('a7000000-0000-0000-0001-000000000001',
     'Warehouse monthly rent',
     120.00, 'USD', 'admin@dalyda.com',
     NOW() - INTERVAL '3 days'),

    ('a7000000-0000-0000-0001-000000000002',
     'Transport and loading fees',
     45000.00, 'CDF', 'user@dalyda.com',
     NOW() - INTERVAL '2 days'),

    ('a7000000-0000-0000-0001-000000000003',
     'Staff overtime pay',
     80.00, 'USD', 'admin@dalyda.com',
     NOW() - INTERVAL '1 day'),

    ('a7000000-0000-0000-0001-000000000004',
     'Office supplies — pens, paper, printer ink',
     15000.00, 'CDF', 'user@dalyda.com',
     NOW() - INTERVAL '12 hours'),

    ('a7000000-0000-0000-0001-000000000005',
     'Security guard weekly payment',
     50.00, 'USD', 'admin@dalyda.com',
     NOW())

ON CONFLICT (id) DO NOTHING;

-- ─── Expense Audit ───────────────────────────────────────────────────────────
INSERT INTO expense_audit (id, expense_id, action, performed_by, performed_at, details)
VALUES
    ('a8000000-0000-0000-0001-000000000001',
     'a7000000-0000-0000-0001-000000000001', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '3 days',
     'Expense added: Warehouse rent $120.00 USD'),

    ('a8000000-0000-0000-0001-000000000002',
     'a7000000-0000-0000-0001-000000000002', 'ADD', 'user@dalyda.com',
     NOW() - INTERVAL '2 days',
     'Expense added: Transport fees 45,000 CDF'),

    ('a8000000-0000-0000-0001-000000000003',
     'a7000000-0000-0000-0001-000000000003', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '1 day',
     'Expense added: Staff overtime $80.00 USD'),

    ('a8000000-0000-0000-0001-000000000004',
     'a7000000-0000-0000-0001-000000000004', 'ADD', 'user@dalyda.com',
     NOW() - INTERVAL '12 hours',
     'Expense added: Office supplies 15,000 CDF'),

    ('a8000000-0000-0000-0001-000000000005',
     'a7000000-0000-0000-0001-000000000005', 'ADD', 'admin@dalyda.com',
     NOW(),
     'Expense added: Security guard $50.00 USD')

ON CONFLICT (id) DO NOTHING;

-- ─── User Audit ──────────────────────────────────────────────────────────────
INSERT INTO user_audit (id, user_id, action, performed_by, performed_at, details)
VALUES
    -- SUPER_ADMIN creation (hardcoded ID from V3 seed)
    ('a9000000-0000-0000-0001-000000000001',
     '00000000-0000-0000-0000-000000000099',
     'ADD', 'system',
     NOW() - INTERVAL '60 days',
     'SUPER_ADMIN account initialised during system setup'),

    -- Admin creation
    ('a9000000-0000-0000-0001-000000000002',
     '00000000-0000-0000-0000-000000000001',
     'ADD', 'superadmin@dalyda.com',
     NOW() - INTERVAL '30 days',
     'Admin user registered: admin@dalyda.com with role ADMIN'),

    -- User creation
    ('a9000000-0000-0000-0001-000000000003',
     '00000000-0000-0000-0000-000000000002',
     'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '20 days',
     'User registered: user@dalyda.com with role USER'),

    -- Password reset
    ('a9000000-0000-0000-0001-000000000004',
     '00000000-0000-0000-0000-000000000002',
     'UPDATE', 'admin@dalyda.com',
     NOW() - INTERVAL '5 days',
     'Password reset performed for user@dalyda.com by admin')

ON CONFLICT (id) DO NOTHING;
