CREATE OR REPLACE FUNCTION prevent_referenced_scoring_policy_changes() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF EXISTS (SELECT 1 FROM blueprint_version WHERE scoring_policy_id = OLD.id)
       OR EXISTS (SELECT 1 FROM initial_assessment_version WHERE scoring_policy_id = OLD.id)
       OR EXISTS (SELECT 1 FROM score_run WHERE scoring_policy_id = OLD.id)
       OR EXISTS (SELECT 1 FROM leaderboard_cohort WHERE scoring_policy_id = OLD.id) THEN
        RAISE EXCEPTION 'A referenced scoring policy is immutable; create a new policy version'
            USING ERRCODE = '23514';
    END IF;
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$;
