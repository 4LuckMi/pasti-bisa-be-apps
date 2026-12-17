CREATE TABLE tryout_integrity_event (
    event_id UUID PRIMARY KEY,
    attempt_id UUID NOT NULL REFERENCES attempt(id),
    user_id UUID NOT NULL REFERENCES app_user(id),
    idempotency_key VARCHAR(128) NOT NULL,
    event_type VARCHAR(24) NOT NULL CHECK (event_type IN ('TAB_HIDDEN', 'FULLSCREEN_EXIT')),
    occurred_at TIMESTAMPTZ NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    violation_count INTEGER NOT NULL CHECK (violation_count > 0),
    auto_finalized BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (attempt_id, idempotency_key),
    UNIQUE (attempt_id, violation_count)
);

CREATE INDEX tryout_integrity_event_attempt_received_idx
    ON tryout_integrity_event(attempt_id, received_at DESC);
