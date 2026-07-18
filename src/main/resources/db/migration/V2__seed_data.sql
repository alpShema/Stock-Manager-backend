
-- V2 — Seed data for development / testing
--
-- Passwords (BCrypt cost 10):
--   admin@dalyda.com  →  password
--   user@dalyda.com   →  password
--
-- Both accounts use the literal password: password
-- Use these credentials when testing login via POST /api/v1/auth/login


-- --------------------------------------------------------
-- Users
-- --------------------------------------------------------
INSERT INTO users (id, firstname, lastname, email, password, phone_number, role)
VALUES
    ('00000000-0000-0000-0000-000000000001',
     'Dalyda',
     'Admin',
     'admin@dalyda.com',
     '$2a$10$PhjaWyZAZCp1fkfwsHesiu2sJ4wmStZB2AiQzsTGnopbokJ2dkzC.',
     '+250780000001',
     'ADMIN'),

    ('00000000-0000-0000-0000-000000000002',
     'Dalyda',
     'User',
     'user@dalyda.com',
     '$2a$10$PhjaWyZAZCp1fkfwsHesiu2sJ4wmStZB2AiQzsTGnopbokJ2dkzC.',
     '+250780000002',
     'USER')
ON CONFLICT (id) DO NOTHING;

-- --------------------------------------------------------
-- Stock items  (spread across containers and weight types)
-- --------------------------------------------------------
INSERT INTO stock (id, code, name, quantity, container_name, weight, price, recorded_by, created_at)
VALUES
    ('10000000-0000-0000-0000-000000000001',
     'STK-001', 'Cotton Bale Grade A',  120, 'Container Alpha',  'KG_45',  85.00,  'admin@dalyda.com', NOW() - INTERVAL '10 days'),

    ('10000000-0000-0000-0000-000000000002',
     'STK-002', 'Cotton Bale Grade B',   80, 'Container Alpha',  'KG_75', 110.00,  'admin@dalyda.com', NOW() - INTERVAL '9 days'),

    ('10000000-0000-0000-0000-000000000003',
     'STK-003', 'Mixed Textile Bag',    200, 'Container Beta',   'BAGS',   45.50,  'user@dalyda.com',  NOW() - INTERVAL '8 days'),

    ('10000000-0000-0000-0000-000000000004',
     'STK-004', 'Wool Bale Premium',     60, 'Container Beta',   'KG_75', 175.00,  'admin@dalyda.com', NOW() - INTERVAL '7 days'),

    ('10000000-0000-0000-0000-000000000005',
     'STK-005', 'Synthetic Fibre Bag',  350, 'Container Gamma',  'BAGS',   30.00,  'user@dalyda.com',  NOW() - INTERVAL '5 days'),

    ('10000000-0000-0000-0000-000000000006',
     'STK-006', 'Linen Bale Standard',   45, 'Container Gamma',  'KG_45',  95.00,  'admin@dalyda.com', NOW() - INTERVAL '3 days')
ON CONFLICT (id) DO NOTHING;

-- --------------------------------------------------------
-- Sales  (within the current week so weekly totals are non-zero)
-- --------------------------------------------------------
INSERT INTO sales (id, date, code, name, quantity, price, total_price, weight, container_name, recorded_by)
VALUES
    ('20000000-0000-0000-0000-000000000001',
     CURRENT_DATE - 5, 'STK-001', 'Cotton Bale Grade A',  10, 85.00,   850.00,  'KG_45', 'Container Alpha', 'user@dalyda.com'),

    ('20000000-0000-0000-0000-000000000002',
     CURRENT_DATE - 4, 'STK-002', 'Cotton Bale Grade B',   5, 110.00,  550.00,  'KG_75', 'Container Alpha', 'user@dalyda.com'),

    ('20000000-0000-0000-0000-000000000003',
     CURRENT_DATE - 2, 'STK-003', 'Mixed Textile Bag',    20, 45.50,   910.00,  'BAGS',  'Container Beta',  'admin@dalyda.com'),

    ('20000000-0000-0000-0000-000000000004',
     CURRENT_DATE - 1, 'STK-005', 'Synthetic Fibre Bag',  30, 30.00,   900.00,  'BAGS',  'Container Gamma', 'user@dalyda.com')
ON CONFLICT (id) DO NOTHING;

-- --------------------------------------------------------
-- Stock audit trail  (ADD entries matching the stock inserts)
-- --------------------------------------------------------
INSERT INTO stock_audit (id, stock_id, action, performed_by, performed_at, details)
VALUES
    ('30000000-0000-0000-0000-000000000001',
     '10000000-0000-0000-0000-000000000001', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '10 days',
     '{"code":"STK-001","name":"Cotton Bale Grade A","quantity":120,"price":85.00}'),

    ('30000000-0000-0000-0000-000000000002',
     '10000000-0000-0000-0000-000000000002', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '9 days',
     '{"code":"STK-002","name":"Cotton Bale Grade B","quantity":80,"price":110.00}'),

    ('30000000-0000-0000-0000-000000000003',
     '10000000-0000-0000-0000-000000000003', 'ADD', 'user@dalyda.com',
     NOW() - INTERVAL '8 days',
     '{"code":"STK-003","name":"Mixed Textile Bag","quantity":200,"price":45.50}'),

    ('30000000-0000-0000-0000-000000000004',
     '10000000-0000-0000-0000-000000000004', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '7 days',
     '{"code":"STK-004","name":"Wool Bale Premium","quantity":60,"price":175.00}'),

    ('30000000-0000-0000-0000-000000000005',
     '10000000-0000-0000-0000-000000000005', 'ADD', 'user@dalyda.com',
     NOW() - INTERVAL '5 days',
     '{"code":"STK-005","name":"Synthetic Fibre Bag","quantity":350,"price":30.00}'),

    ('30000000-0000-0000-0000-000000000006',
     '10000000-0000-0000-0000-000000000006', 'ADD', 'admin@dalyda.com',
     NOW() - INTERVAL '3 days',
     '{"code":"STK-006","name":"Linen Bale Standard","quantity":45,"price":95.00}')
ON CONFLICT (id) DO NOTHING;
