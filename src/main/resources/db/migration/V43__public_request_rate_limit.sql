CREATE TABLE request_rate_limit (
    scope VARCHAR(64) NOT NULL,
    subject_hash CHAR(64) NOT NULL,
    window_start TIMESTAMPTZ NOT NULL,
    hit_count INTEGER NOT NULL CHECK (hit_count > 0),
    expires_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (scope, subject_hash, window_start)
);

CREATE INDEX request_rate_limit_expiry_idx ON request_rate_limit(expires_at);
