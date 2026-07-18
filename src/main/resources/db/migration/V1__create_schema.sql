
-- V1 — Initial schema
-- All tables mirror the JPA entities exactly.
-- Column names follow Hibernate's default snake_case strategy.
-- Enum columns are VARCHAR (EnumType.STRING).


-- users
CREATE TABLE IF NOT EXISTS users (
    id           UUID         PRIMARY KEY,
    firstname    VARCHAR(255),
    lastname     VARCHAR(255),
    email        VARCHAR(255) NOT NULL UNIQUE,
    password     VARCHAR(255),
    phone_number VARCHAR(50),
    role         VARCHAR(20)  NOT NULL
);

-- stock
CREATE TABLE IF NOT EXISTS stock (
    id              UUID           PRIMARY KEY,
    code            VARCHAR(255),
    name            VARCHAR(255),
    quantity        INTEGER,
    container_name  VARCHAR(255),
    weight          VARCHAR(20),
    price           NUMERIC(19, 2),
    recorded_by     VARCHAR(255),
    created_at      TIMESTAMP      NOT NULL,
    last_updated_by VARCHAR(255),
    last_updated_at TIMESTAMP
);

-- sales
CREATE TABLE IF NOT EXISTS sales (
    id             UUID           PRIMARY KEY,
    date           DATE,
    code           VARCHAR(255),
    name           VARCHAR(255),
    quantity       INTEGER,
    price          NUMERIC(19, 2),
    total_price    NUMERIC(19, 2),
    weight         VARCHAR(20),
    container_name VARCHAR(255),
    recorded_by    VARCHAR(255)
);

-- stock_audit  (@Lob String maps to TEXT in PostgreSQL)
CREATE TABLE IF NOT EXISTS stock_audit (
    id           UUID         PRIMARY KEY,
    stock_id     UUID         NOT NULL,
    action       VARCHAR(20)  NOT NULL,
    performed_by VARCHAR(255) NOT NULL,
    performed_at TIMESTAMP    NOT NULL,
    details      TEXT
);

-- revoked_tokens
CREATE TABLE IF NOT EXISTS revoked_tokens (
    id         UUID          PRIMARY KEY,
    token      VARCHAR(1000) NOT NULL UNIQUE,
    user_email VARCHAR(255)  NOT NULL,
    revoked_at TIMESTAMP     NOT NULL,
    expires_at TIMESTAMP     NOT NULL
);

-- indexes for common query patterns
CREATE INDEX IF NOT EXISTS idx_stock_code          ON stock (code);
CREATE INDEX IF NOT EXISTS idx_stock_container     ON stock (container_name);
CREATE INDEX IF NOT EXISTS idx_sales_date          ON sales (date);
CREATE INDEX IF NOT EXISTS idx_stock_audit_stockid ON stock_audit (stock_id);
CREATE INDEX IF NOT EXISTS idx_revoked_token       ON revoked_tokens (token);
CREATE INDEX IF NOT EXISTS idx_revoked_user        ON revoked_tokens (user_email);
