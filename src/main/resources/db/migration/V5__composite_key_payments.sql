alter table payments
    add constraint uk_user_id_idempotency_key unique (user_id, idempotency_key),
    drop index uk_payments_idempotency_key,
    drop index idx_payments_user_id;