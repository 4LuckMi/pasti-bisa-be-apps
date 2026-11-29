CREATE TABLE goal_configuration (
    id UUID PRIMARY KEY,
    membership_tier VARCHAR(24) NOT NULL CHECK (membership_tier IN ('FREE', 'PREMIUM')),
    daily_target_questions INTEGER NOT NULL CHECK (daily_target_questions > 0),
    weekly_target_sessions INTEGER NOT NULL CHECK (weekly_target_sessions > 0),
    version INTEGER NOT NULL CHECK (version > 0),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    effective_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (membership_tier, version)
);

CREATE UNIQUE INDEX goal_configuration_active_tier_idx
    ON goal_configuration(membership_tier) WHERE active;

INSERT INTO goal_configuration(id,membership_tier,daily_target_questions,weekly_target_sessions,version)
VALUES
    (gen_random_uuid(),'FREE',20,5,1),
    (gen_random_uuid(),'PREMIUM',30,7,1);

CREATE TABLE quota_configuration (
    membership_tier VARCHAR(24) PRIMARY KEY CHECK (membership_tier IN ('FREE', 'PREMIUM')),
    daily_tryout_limit INTEGER NOT NULL CHECK (daily_tryout_limit > 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO quota_configuration(membership_tier,daily_tryout_limit) VALUES ('FREE',2),('PREMIUM',5);

ALTER TABLE quota_day DROP CONSTRAINT quota_day_used_count_check;
ALTER TABLE quota_day ADD CONSTRAINT quota_day_used_count_check CHECK (used_count BETWEEN 0 AND 1000);

CREATE TABLE leaderboard_snapshot_run (
    id UUID PRIMARY KEY,
    cohort_id UUID NOT NULL REFERENCES leaderboard_cohort(id) ON DELETE CASCADE,
    comparison_period DATE NOT NULL,
    comparison_at TIMESTAMPTZ NOT NULL,
    ranking_policy_version VARCHAR(80) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (cohort_id, comparison_period)
);

CREATE TABLE leaderboard_snapshot_entry (
    snapshot_run_id UUID NOT NULL REFERENCES leaderboard_snapshot_run(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE RESTRICT,
    rank INTEGER NOT NULL CHECK (rank > 0),
    total_score NUMERIC(12,4) NOT NULL,
    PRIMARY KEY (snapshot_run_id, user_id)
);

CREATE INDEX leaderboard_snapshot_entry_user_idx
    ON leaderboard_snapshot_entry(user_id, snapshot_run_id);

CREATE TABLE points_rule (
    event_type VARCHAR(48) PRIMARY KEY,
    points_delta INTEGER NOT NULL CHECK (points_delta > 0),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO points_rule(event_type,points_delta) VALUES
    ('PRACTICE_COMPLETED',10),
    ('TRYOUT_COMPLETED',25),
    ('ASSESSMENT_COMPLETED',50),
    ('DAILY_GOAL_COMPLETED',15);

CREATE TABLE points_ledger (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE RESTRICT,
    event_type VARCHAR(48) NOT NULL,
    source_id UUID,
    delta INTEGER NOT NULL CHECK (delta <> 0),
    idempotency_key VARCHAR(160) NOT NULL,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, idempotency_key)
);

CREATE INDEX points_ledger_user_occurred_idx ON points_ledger(user_id, occurred_at DESC, id DESC);

CREATE TABLE points_balance (
    user_id UUID PRIMARY KEY REFERENCES app_user(id) ON DELETE RESTRICT,
    balance INTEGER NOT NULL DEFAULT 0 CHECK (balance >= 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE quota_product (
    code VARCHAR(48) PRIMARY KEY,
    mode VARCHAR(24) NOT NULL CHECK (mode IN ('TRYOUT', 'PRACTICE')),
    quota_amount INTEGER NOT NULL CHECK (quota_amount > 0),
    points_cost INTEGER NOT NULL CHECK (points_cost > 0),
    validity_days INTEGER CHECK (validity_days IS NULL OR validity_days > 0),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO quota_product(code,mode,quota_amount,points_cost,validity_days) VALUES
    ('TRYOUT_PLUS_1','TRYOUT',1,100,30),
    ('PRACTICE_PLUS_5','PRACTICE',5,50,30);

CREATE TABLE quota_grant (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE RESTRICT,
    mode VARCHAR(24) NOT NULL CHECK (mode IN ('TRYOUT', 'PRACTICE')),
    granted_count INTEGER NOT NULL CHECK (granted_count > 0),
    used_count INTEGER NOT NULL DEFAULT 0 CHECK (used_count >= 0 AND used_count <= granted_count),
    source_ledger_id UUID NOT NULL UNIQUE REFERENCES points_ledger(id) ON DELETE RESTRICT,
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX quota_grant_available_idx ON quota_grant(user_id, mode, expires_at)
    WHERE used_count < granted_count;

ALTER TABLE purchase_order
    ADD COLUMN checkout_token VARCHAR(255),
    ADD COLUMN checkout_redirect_url VARCHAR(500),
    ADD COLUMN provider_transaction_id VARCHAR(180),
    ADD COLUMN provider_status VARCHAR(48),
    ADD COLUMN last_status_at TIMESTAMPTZ,
    ADD COLUMN revision BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN request_hash CHAR(64);

CREATE UNIQUE INDEX purchase_order_provider_transaction_idx
    ON purchase_order(provider, provider_transaction_id)
    WHERE provider_transaction_id IS NOT NULL;

ALTER TABLE payment_event
    ADD COLUMN transaction_status VARCHAR(48),
    ADD COLUMN status_code VARCHAR(16),
    ADD COLUMN fraud_status VARCHAR(32),
    ADD COLUMN processed_at TIMESTAMPTZ;

CREATE INDEX attempt_goal_daily_idx ON attempt(user_id, started_at, status);
CREATE INDEX answer_goal_received_idx ON answer(received_at, attempt_item_id);
