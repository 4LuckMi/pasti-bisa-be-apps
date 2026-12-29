-- A form-set cohort stores only its first variant in form_id, while participants may be assigned any variant.
-- Such cohorts accept every form of their set. Cohorts without a form set keep the exact form rule.
CREATE OR REPLACE FUNCTION validate_leaderboard_entry() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE cohort_policy UUID;
DECLARE cohort_form UUID;
DECLARE cohort_form_set UUID;
DECLARE result_policy UUID;
DECLARE result_user UUID;
DECLARE result_form UUID;
DECLARE user_opted_in BOOLEAN;
DECLARE form_mismatch BOOLEAN;
BEGIN
    SELECT scoring_policy_id, form_id, form_set_id INTO cohort_policy, cohort_form, cohort_form_set
    FROM leaderboard_cohort WHERE id = NEW.cohort_id;
    SELECT score.scoring_policy_id, attempt.user_id, attempt.form_id
    INTO result_policy, result_user, result_form
    FROM score_run AS score
    JOIN attempt ON attempt.id = score.attempt_id
    WHERE score.id = NEW.score_run_id;
    SELECT leaderboard_opt_in INTO user_opted_in FROM user_profile WHERE user_id = NEW.user_id;
    IF cohort_form_set IS NULL THEN
        form_mismatch := result_form <> cohort_form;
    ELSE
        form_mismatch := NOT EXISTS (
            SELECT 1 FROM exam_form
            WHERE id = result_form AND form_set_id = cohort_form_set
        );
    END IF;
    IF cohort_policy IS NULL OR result_policy <> cohort_policy
       OR result_user <> NEW.user_id OR form_mismatch
       OR user_opted_in IS DISTINCT FROM TRUE THEN
        RAISE EXCEPTION 'Leaderboard entry requires a matching result and an opted-in user'
            USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;
