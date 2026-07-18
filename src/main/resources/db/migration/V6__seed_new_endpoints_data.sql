
-- V6 — Seed data for newly added endpoints

-- Add stock items across all valid weight values so the /weights endpoint
-- returns all three options: KG_45, KG_75, BAGS.
INSERT INTO stock (id, code, name, quantity, container_name, weight, price, recorded_by, created_at)
VALUES
    ('10000000-0000-0000-0000-000000000007',
     'STK-007', 'Heavy Cotton Roll',     25, 'Container Delta', 'KG_75',  210.00,
     'admin@dalyda.com', NOW() - INTERVAL '2 days'),

    ('10000000-0000-0000-0000-000000000008',
     'STK-008', 'Light Polyester Sheet', 90, 'Container Delta', 'BAGS',   55.00,
     'admin@dalyda.com', NOW() - INTERVAL '1 day'),

    ('10000000-0000-0000-0000-000000000009',
     'STK-009', 'Jute Sack Standard',   110, 'Container Alpha', 'KG_45',   40.00,
     'user@dalyda.com',  NOW())

ON CONFLICT (id) DO NOTHING;

-- Stock audit entries for the new items above
INSERT INTO stock_audit (id, stock_id, action, performed_by, performed_at, details)
VALUES
    ('30000000-0000-0000-0000-000000000007',
     '10000000-0000-0000-0000-000000000007', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '2 days',
     '{"code":"STK-007","name":"Heavy Cotton Roll","quantity":25,"weight":"KG_75","price":210.00}'),

    ('30000000-0000-0000-0000-000000000008',
     '10000000-0000-0000-0000-000000000008', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '1 day',
     '{"code":"STK-008","name":"Light Polyester Sheet","quantity":90,"weight":"BAGS","price":55.00}'),

    ('30000000-0000-0000-0000-000000000009',
     '10000000-0000-0000-0000-000000000009', 'ADD', 'user@dalyda.com',
     NOW(),
     '{"code":"STK-009","name":"Jute Sack Standard","quantity":110,"price":40.00}')

ON CONFLICT (id) DO NOTHING;


-- Two items share code DUP-001 so that GET /stock/lookup/DUP-001 returns:
--   { "message": "There is more than one product with the same code" }
INSERT INTO stock (id, code, name, quantity, container_name, weight, price, recorded_by, created_at)
VALUES
    ('10000000-0000-0000-0000-000000000010',
     'DUP-001', 'Duplicate Item Alpha',  10, 'Container Beta', 'KG_45',  50.00,
     'admin@dalyda.com', NOW() - INTERVAL '3 days'),

    ('10000000-0000-0000-0000-000000000011',
     'DUP-001', 'Duplicate Item Beta',   15, 'Container Beta', 'KG_45',  60.00,
     'admin@dalyda.com', NOW() - INTERVAL '3 days')

ON CONFLICT (id) DO NOTHING;

-- Stock audit for the duplicate items
INSERT INTO stock_audit (id, stock_id, action, performed_by, performed_at, details)
VALUES
    ('30000000-0000-0000-0000-000000000010',
     '10000000-0000-0000-0000-000000000010', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '3 days',
     '{"code":"DUP-001","name":"Duplicate Item Alpha","quantity":10,"price":50.00}'),

    ('30000000-0000-0000-0000-000000000011',
     '10000000-0000-0000-0000-000000000011', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '3 days',
     '{"code":"DUP-001","name":"Duplicate Item Beta","quantity":15,"price":60.00}')

ON CONFLICT (id) DO NOTHING;


-- Additional advances so the summary list has enough entries to be useful.
INSERT INTO advances (id, customer_name, phone_number, amount, description,
                      date, recorded_by, created_at, last_updated_at, last_updated_by)
VALUES
    ('d0000000-0000-0000-0001-000000000005',
     'Francoise Nizeyimana', '+250789500005',
     400.00,
     'Advance for 5 cotton bales — to be collected on delivery',
     CURRENT_DATE - 2,
     'admin@dalyda.com', NOW() - INTERVAL '2 days', NULL, NULL),

    ('d0000000-0000-0000-0001-000000000006',
     'Innocent Hakizimana',  '+250789600006',
     125.00,
     'Partial advance on linen bale order',
     CURRENT_DATE - 1,
     'user@dalyda.com', NOW() - INTERVAL '1 day', NULL, NULL),

    ('d0000000-0000-0000-0001-000000000007',
     'Beatrice Nyiraneza',   '+250789700007',
     600.00,
     'Full advance for bulk synthetic fibre order',
     CURRENT_DATE,
     'admin@dalyda.com', NOW(), NULL, NULL)

ON CONFLICT (id) DO NOTHING;

-- Advance audit for the new advances
INSERT INTO advance_audit (id, advance_id, action, performed_by, performed_at, details)
VALUES
    ('e0000000-0000-0000-0001-000000000006',
     'd0000000-0000-0000-0001-000000000005', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '2 days',
     'Advance created for Francoise Nizeyimana. Amount: $400.00'),

    ('e0000000-0000-0000-0001-000000000007',
     'd0000000-0000-0000-0001-000000000006', 'ADD', 'user@dalyda.com',
     NOW() - INTERVAL '1 day',
     'Advance created for Innocent Hakizimana. Amount: $125.00'),

    ('e0000000-0000-0000-0001-000000000008',
     'd0000000-0000-0000-0001-000000000007', 'ADD', 'admin@dalyda.com',
     NOW(),
     'Advance created for Beatrice Nyiraneza. Amount: $600.00')

ON CONFLICT (id) DO NOTHING;


-- Extra audit entries for sale 20000000-...-0001 and 20000000-...-0002
-- to show a richer history (ADD then UPDATE).
INSERT INTO sales_audit (id, sales_id, action, performed_by, performed_at, details)
VALUES
    ('a0000000-0000-0000-0001-000000000006',
     '20000000-0000-0000-0000-000000000001', 'UPDATE', 'superadmin@dalyda.com',
     NOW() - INTERVAL '4 days',
     'Quantity corrected from 10 to 10 — no change. Price verified at $85.00.'),

    ('a0000000-0000-0000-0001-000000000007',
     '20000000-0000-0000-0000-000000000002', 'UPDATE', 'admin@dalyda.com',
     NOW() - INTERVAL '3 days',
     'Date adjusted. Quantity remains 5 units at $110.00 each.')

ON CONFLICT (id) DO NOTHING;


-- Extra audit entries for debt b0000000-...-0002 (PARTIALLY_PAID)
-- to show multiple payment events.
INSERT INTO debt_audit (id, debt_id, action, performed_by, performed_at, details)
VALUES
    ('c0000000-0000-0000-0001-000000000007',
     'b0000000-0000-0000-0001-000000000002', 'UPDATE', 'admin@dalyda.com',
     NOW() - INTERVAL '1 day',
     'Second payment attempted. No change to amount — customer requested delay.'),

    ('c0000000-0000-0000-0001-000000000008',
     'b0000000-0000-0000-0001-000000000003', 'UPDATE', 'admin@dalyda.com',
     NOW() - INTERVAL '12 hours',
     'Due date extended by 2 weeks following customer request.')

ON CONFLICT (id) DO NOTHING;


-- Extra audit entries so the till transaction audit trail has more history.
INSERT INTO till_transaction_audit (id, transaction_id, action, performed_by, performed_at, details)
VALUES
    ('a6000000-0000-0000-0001-000000000006',
     'f0000000-0000-0000-0001-000000000002', 'ADD', 'user@dalyda.com',
     NOW() - INTERVAL '4 days',
     'SALE_INCOME of $550.00 USD recorded — Cotton Bale Grade B'),

    ('a6000000-0000-0000-0001-000000000007',
     'f0000000-0000-0000-0001-000000000003', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '2 days',
     'SALE_INCOME of $910.00 USD recorded — Mixed Textile Bag'),

    ('a6000000-0000-0000-0001-000000000008',
     'f0000000-0000-0000-0001-000000000006', 'ADD', 'user@dalyda.com',
     NOW() - INTERVAL '2 days',
     'EXPENSE of 45,000 CDF recorded — Transport and loading fees')

ON CONFLICT (id) DO NOTHING;


-- Extra audit entries for expenses to show update history.
INSERT INTO expense_audit (id, expense_id, action, performed_by, performed_at, details)
VALUES
    ('a8000000-0000-0000-0001-000000000006',
     'a7000000-0000-0000-0001-000000000001', 'UPDATE', 'admin@dalyda.com',
     NOW() - INTERVAL '2 days',
     'Expense description clarified: confirmed as monthly warehouse rent'),

    ('a8000000-0000-0000-0001-000000000007',
     'a7000000-0000-0000-0001-000000000003', 'UPDATE', 'admin@dalyda.com',
     NOW() - INTERVAL '12 hours',
     'Amount verified and approved by admin')

ON CONFLICT (id) DO NOTHING;


-- Additional user audit events for user 00000000-...-0002 (user@dalyda.com)
-- to give the audit trail a realistic history of events.
INSERT INTO user_audit (id, user_id, action, performed_by, performed_at, details)
VALUES
    ('a9000000-0000-0000-0001-000000000005',
     '00000000-0000-0000-0000-000000000002',
     'UPDATE', 'superadmin@dalyda.com',
     NOW() - INTERVAL '10 days',
     'Phone number updated for user@dalyda.com'),

    ('a9000000-0000-0000-0001-000000000006',
     '00000000-0000-0000-0000-000000000001',
     'UPDATE', 'superadmin@dalyda.com',
     NOW() - INTERVAL '7 days',
     'Role confirmed as ADMIN — no change applied'),

    ('a9000000-0000-0000-0001-000000000007',
     '00000000-0000-0000-0000-000000000002',
     'UPDATE', 'superadmin@dalyda.com',
     NOW() - INTERVAL '2 days',
     'Password reset performed by SUPER_ADMIN. Temporary password sent to user@dalyda.com')

ON CONFLICT (id) DO NOTHING;
