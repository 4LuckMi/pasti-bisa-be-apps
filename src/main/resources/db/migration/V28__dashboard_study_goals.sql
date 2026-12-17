ALTER TABLE goal_configuration
    ADD COLUMN daily_target_minutes INTEGER NOT NULL DEFAULT 20
        CHECK (daily_target_minutes BETWEEN 1 AND 1440);

UPDATE goal_configuration
SET daily_target_minutes = 20,
    weekly_target_sessions = 5;

ALTER TABLE attempt ADD COLUMN last_activity_at TIMESTAMPTZ DEFAULT now();

UPDATE attempt
SET last_activity_at = LEAST(COALESCE(finalized_at, started_at), deadline_at)
WHERE last_activity_at IS NULL;

INSERT INTO points_rule(event_type,points_delta)
VALUES ('WEEKLY_GOAL_COMPLETED',50)
ON CONFLICT(event_type) DO UPDATE
SET points_delta=excluded.points_delta,active=true,updated_at=now();

UPDATE points_rule SET points_delta=15,active=true,updated_at=now()
WHERE event_type='DAILY_GOAL_COMPLETED';

CREATE INDEX attempt_dashboard_activity_idx
    ON attempt(user_id, last_activity_at, finalized_at);
