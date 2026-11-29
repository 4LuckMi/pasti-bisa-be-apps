ALTER TABLE blueprint
    ADD COLUMN package_number INTEGER CHECK (package_number > 0),
    ADD COLUMN edition_year INTEGER CHECK (edition_year BETWEEN 2000 AND 2200),
    ADD COLUMN description VARCHAR(500);

ALTER TABLE blueprint DROP CONSTRAINT blueprint_mode_check;
ALTER TABLE blueprint ADD CONSTRAINT blueprint_mode_check
    CHECK (mode IN ('TRYOUT', 'PRACTICE', 'ASSESSMENT'));

CREATE TABLE initial_assessment_version (
    id UUID PRIMARY KEY,
    version INTEGER NOT NULL UNIQUE CHECK (version > 0),
    title VARCHAR(180) NOT NULL,
    duration_seconds INTEGER NOT NULL CHECK (duration_seconds BETWEEN 60 AND 86400),
    scoring_policy_id UUID NOT NULL REFERENCES scoring_policy(id),
    blueprint_id UUID NOT NULL UNIQUE REFERENCES blueprint(id),
    blueprint_version_id UUID NOT NULL UNIQUE REFERENCES blueprint_version(id),
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED')),
    revision BIGINT NOT NULL DEFAULT 0,
    published_at TIMESTAMPTZ,
    created_by UUID NOT NULL REFERENCES app_user(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX initial_assessment_one_active_idx
    ON initial_assessment_version ((status)) WHERE status = 'ACTIVE';

CREATE TABLE initial_assessment_item (
    assessment_version_id UUID NOT NULL REFERENCES initial_assessment_version(id) ON DELETE CASCADE,
    position INTEGER NOT NULL CHECK (position BETWEEN 1 AND 12),
    question_id UUID NOT NULL REFERENCES question(id),
    question_version_id UUID NOT NULL REFERENCES question_version(id),
    section_id UUID NOT NULL REFERENCES blueprint_section(id),
    PRIMARY KEY (assessment_version_id, position),
    UNIQUE (assessment_version_id, question_id)
);

ALTER TABLE attempt
    ADD COLUMN initial_assessment_version_id UUID REFERENCES initial_assessment_version(id);

CREATE UNIQUE INDEX initial_assessment_once_per_user_idx
    ON attempt(user_id) WHERE mode = 'ASSESSMENT' AND status = 'COMPLETED';

CREATE INDEX initial_assessment_attempt_user_idx
    ON attempt(user_id, started_at DESC) WHERE mode = 'ASSESSMENT';
