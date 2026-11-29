CREATE TABLE visitor_event (
    id UUID PRIMARY KEY,
    client_event_id UUID NOT NULL UNIQUE,
    visitor_hash CHAR(64) NOT NULL,
    user_id UUID REFERENCES app_user(id),
    order_id UUID REFERENCES purchase_order(id),
    source VARCHAR(80) NOT NULL,
    event_type VARCHAR(32) NOT NULL CHECK (event_type IN ('ACCESS','REGISTRATION','CHECKOUT','EXAM_SESSION')),
    path VARCHAR(500),
    occurred_at TIMESTAMPTZ NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX visitor_event_occurred_idx ON visitor_event(occurred_at DESC, id DESC);
CREATE INDEX visitor_event_source_occurred_idx ON visitor_event(source, occurred_at DESC);
CREATE INDEX visitor_event_type_occurred_idx ON visitor_event(event_type, occurred_at DESC);
CREATE INDEX visitor_event_visitor_occurred_idx ON visitor_event(visitor_hash, occurred_at DESC);
CREATE INDEX visitor_event_order_idx ON visitor_event(order_id) WHERE order_id IS NOT NULL;

COMMENT ON TABLE visitor_event IS 'Pseudonymous product analytics. Raw IP, cookies, tokens, and browser fingerprints must not be stored. Retain for at most 395 days.';
