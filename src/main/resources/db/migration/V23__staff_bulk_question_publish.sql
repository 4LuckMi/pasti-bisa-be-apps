CREATE TABLE staff_bulk_publish_request (
    id UUID PRIMARY KEY,
    actor_id UUID NOT NULL REFERENCES app_user(id),
    idempotency_key VARCHAR(128) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (actor_id, idempotency_key)
);

CREATE TABLE staff_bulk_publish_item (
    request_id UUID NOT NULL REFERENCES staff_bulk_publish_request(id) ON DELETE CASCADE,
    position INTEGER NOT NULL CHECK (position >= 0),
    question_id UUID NOT NULL REFERENCES question(id),
    published_version_id UUID NOT NULL REFERENCES question_version(id),
    PRIMARY KEY (request_id, position),
    UNIQUE (request_id, question_id)
);
