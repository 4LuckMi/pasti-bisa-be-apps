ALTER TABLE leaderboard_cohort ADD COLUMN cohort_type VARCHAR(24) NOT NULL DEFAULT 'EVENT'
    CHECK (cohort_type IN ('EVENT', 'WEEKLY_PERFORMANCE'));
ALTER TABLE leaderboard_cohort ADD COLUMN code VARCHAR(80);
ALTER TABLE leaderboard_cohort ADD COLUMN title VARCHAR(180);
ALTER TABLE leaderboard_cohort ADD COLUMN registration_start TIMESTAMPTZ;
ALTER TABLE leaderboard_cohort ADD COLUMN registration_end TIMESTAMPTZ;
ALTER TABLE leaderboard_cohort ADD COLUMN attempt_start TIMESTAMPTZ;
ALTER TABLE leaderboard_cohort ADD COLUMN attempt_end TIMESTAMPTZ;
ALTER TABLE leaderboard_cohort ADD COLUMN publication_at TIMESTAMPTZ;
ALTER TABLE leaderboard_cohort ADD COLUMN event_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT'
    CHECK (event_status IN ('DRAFT', 'OPEN', 'CLOSED', 'REVIEWING', 'PUBLISHED', 'ARCHIVED'));
ALTER TABLE leaderboard_cohort ADD COLUMN maximum_attempts INTEGER NOT NULL DEFAULT 1
    CHECK (maximum_attempts = 1);
ALTER TABLE leaderboard_cohort ADD COLUMN ranking_policy_version VARCHAR(80) NOT NULL DEFAULT 'EVENT_RANK_V1';
ALTER TABLE leaderboard_cohort ADD CONSTRAINT leaderboard_event_windows_check CHECK (
    cohort_type <> 'EVENT' OR registration_start IS NULL OR registration_end IS NULL OR attempt_start IS NULL
    OR attempt_end IS NULL OR publication_at IS NULL
    OR (registration_start < registration_end AND registration_end <= attempt_end
        AND attempt_start < attempt_end AND attempt_end <= publication_at)
);
CREATE UNIQUE INDEX leaderboard_cohort_code_idx ON leaderboard_cohort(code) WHERE code IS NOT NULL;

CREATE TABLE leaderboard_participant (
    cohort_id UUID NOT NULL REFERENCES leaderboard_cohort(id) ON DELETE RESTRICT,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE RESTRICT,
    status VARCHAR(24) NOT NULL DEFAULT 'REGISTERED'
        CHECK (status IN ('REGISTERED', 'STARTED', 'FINISHED', 'WITHDRAWN', 'DISQUALIFIED')),
    attempt_id UUID REFERENCES attempt(id) ON DELETE RESTRICT,
    registered_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    disqualification_reason VARCHAR(500),
    reviewed_at TIMESTAMPTZ,
    reviewed_by UUID REFERENCES app_user(id) ON DELETE RESTRICT,
    PRIMARY KEY (cohort_id, user_id),
    UNIQUE (cohort_id, attempt_id)
);

ALTER TABLE attempt ADD COLUMN leaderboard_cohort_id UUID REFERENCES leaderboard_cohort(id) ON DELETE RESTRICT;
CREATE UNIQUE INDEX attempt_one_per_leaderboard_event_idx
    ON attempt(leaderboard_cohort_id, user_id) WHERE leaderboard_cohort_id IS NOT NULL;

ALTER TABLE leaderboard_entry ADD COLUMN total_score_snapshot NUMERIC(12,4);
ALTER TABLE leaderboard_entry ADD COLUMN correct_count_snapshot INTEGER;
ALTER TABLE leaderboard_entry ADD COLUMN effective_duration_seconds BIGINT;
ALTER TABLE leaderboard_entry ADD COLUMN integrity_status VARCHAR(24) NOT NULL DEFAULT 'APPROVED'
    CHECK (integrity_status IN ('PENDING', 'APPROVED', 'DISQUALIFIED'));
ALTER TABLE leaderboard_entry ADD COLUMN ranking_policy_version VARCHAR(80) NOT NULL DEFAULT 'LEGACY';
ALTER TABLE leaderboard_entry ADD COLUMN published_at TIMESTAMPTZ;

CREATE TABLE leaderboard_integrity_review (
    cohort_id UUID NOT NULL REFERENCES leaderboard_cohort(id) ON DELETE RESTRICT,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE RESTRICT,
    attempt_id UUID NOT NULL REFERENCES attempt(id) ON DELETE RESTRICT,
    violation_count INTEGER NOT NULL DEFAULT 0,
    suspicious_duration BOOLEAN NOT NULL DEFAULT FALSE,
    risk_level VARCHAR(16) NOT NULL DEFAULT 'LOW' CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH')),
    decision VARCHAR(24) NOT NULL DEFAULT 'PENDING' CHECK (decision IN ('PENDING', 'APPROVED', 'DISQUALIFIED')),
    reason VARCHAR(500),
    reviewed_by UUID REFERENCES app_user(id) ON DELETE RESTRICT,
    reviewed_at TIMESTAMPTZ,
    PRIMARY KEY (cohort_id, user_id),
    UNIQUE (attempt_id)
);

CREATE INDEX leaderboard_participant_status_idx ON leaderboard_participant(cohort_id, status);
CREATE INDEX attempt_leaderboard_event_idx ON attempt(leaderboard_cohort_id, status);
