ALTER TABLE leaderboard_cohort ADD COLUMN last_calculated_at TIMESTAMPTZ;
ALTER TABLE leaderboard_cohort ADD COLUMN published_at TIMESTAMPTZ;

ALTER TABLE leaderboard_entry ADD COLUMN target_kind_snapshot VARCHAR(32);
ALTER TABLE leaderboard_entry ADD COLUMN target_institution_snapshot VARCHAR(180);
ALTER TABLE leaderboard_entry ADD COLUMN target_program_snapshot VARCHAR(180);

UPDATE leaderboard_entry entry
SET target_kind_snapshot=target.kind,
    target_institution_snapshot=target.institution,
    target_program_snapshot=target.program
FROM user_profile profile
LEFT JOIN target ON target.id=profile.target_id
WHERE profile.user_id=entry.user_id;

CREATE INDEX leaderboard_entry_scope_idx
    ON leaderboard_entry(cohort_id,target_kind_snapshot,target_institution_snapshot,target_program_snapshot,rank);
