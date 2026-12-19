CREATE TABLE payments (
    id               BINARY(16)     NOT NULL PRIMARY KEY,
    user_id          VARCHAR(64)    NOT NULL,
    amount           DECIMAL(19,4)  NOT NULL,
    currency         VARCHAR(3)        NOT NULL,
    payment_method   VARCHAR(32)    NOT NULL,
    status           VARCHAR(16)    NOT NULL,
    idempotency_key  VARCHAR(64)    NOT NULL,
    request_hash     VARCHAR(64)       NOT NULL,
    created_at       DATETIME(6)   NOT NULL,
    updated_at       DATETIME(6)   NOT NULL,
    CONSTRAINT uk_payments_idempotency_key UNIQUE (idempotency_key)
);
CREATE INDEX idx_payments_user_id ON payments (user_id);