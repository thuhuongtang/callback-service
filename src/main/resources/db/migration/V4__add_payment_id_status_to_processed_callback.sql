ALTER TABLE processed_callback ADD COLUMN payment_id BINARY(16) NOT NULL,
ADD CONSTRAINT fk_payments FOREIGN KEY (payment_id) REFERENCES payments(id);

ALTER TABLE processed_callback ADD COLUMN status VARCHAR(16) NOT NULL;

ALTER TABLE processed_callback ADD COLUMN created_at  DATETIME(6) NOT NULL;