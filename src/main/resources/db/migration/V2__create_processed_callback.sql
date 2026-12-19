CREATE TABLE processed_callback (
    provider               VARCHAR(64)     NOT NULL,
    event_id          VARCHAR(64)    NOT NULL,
    CONSTRAINT uk_provider_event_id UNIQUE (provider, event_id)
);
