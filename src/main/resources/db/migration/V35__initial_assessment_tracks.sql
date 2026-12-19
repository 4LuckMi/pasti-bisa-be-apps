CREATE TABLE initial_assessment_track (
    id UUID PRIMARY KEY,
    exam_type_id UUID NOT NULL UNIQUE REFERENCES exam_type(id) ON DELETE RESTRICT,
    code VARCHAR(80) NOT NULL UNIQUE,
    title VARCHAR(180) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO initial_assessment_track(id,exam_type_id,code,title)
SELECT gen_random_uuid(),e.id,c.code||'_'||e.code,e.name||' Initial Assessment'
FROM exam_type e JOIN exam_category c ON c.id=e.category_id
WHERE EXISTS (
    SELECT 1 FROM initial_assessment_version a
    JOIN blueprint b ON b.id=a.blueprint_id
    WHERE b.exam_type_id=e.id
);

ALTER TABLE initial_assessment_version ADD COLUMN track_id UUID;
UPDATE initial_assessment_version a
SET track_id=t.id
FROM blueprint b
JOIN initial_assessment_track t ON t.exam_type_id=b.exam_type_id
WHERE b.id=a.blueprint_id;
ALTER TABLE initial_assessment_version ALTER COLUMN track_id SET NOT NULL;
ALTER TABLE initial_assessment_version ADD CONSTRAINT initial_assessment_version_track_fk
    FOREIGN KEY (track_id) REFERENCES initial_assessment_track(id) ON DELETE RESTRICT;

ALTER TABLE initial_assessment_version
    DROP CONSTRAINT IF EXISTS initial_assessment_version_version_key;
ALTER TABLE initial_assessment_version
    ADD CONSTRAINT initial_assessment_track_version_key UNIQUE(track_id,version);
DROP INDEX IF EXISTS initial_assessment_one_active_idx;
CREATE UNIQUE INDEX initial_assessment_one_active_per_track_idx
    ON initial_assessment_version(track_id) WHERE status='ACTIVE';

ALTER TABLE attempt ADD COLUMN assessment_track_id UUID REFERENCES initial_assessment_track(id) ON DELETE RESTRICT;
UPDATE attempt a
SET assessment_track_id=v.track_id
FROM initial_assessment_version v
WHERE v.id=a.initial_assessment_version_id;

DROP INDEX IF EXISTS initial_assessment_once_per_user_idx;
CREATE UNIQUE INDEX initial_assessment_once_per_user_track_idx
    ON attempt(user_id,assessment_track_id)
    WHERE mode='ASSESSMENT' AND status='COMPLETED' AND assessment_track_id IS NOT NULL;

CREATE FUNCTION validate_attempt_assessment_track() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE expected_track UUID;
BEGIN
    IF NEW.initial_assessment_version_id IS NULL THEN RETURN NEW; END IF;
    SELECT track_id INTO expected_track FROM initial_assessment_version WHERE id=NEW.initial_assessment_version_id;
    IF expected_track IS NULL OR NEW.assessment_track_id IS DISTINCT FROM expected_track THEN
        RAISE EXCEPTION 'Assessment attempt track must match its assessment version' USING ERRCODE='23514';
    END IF;
    RETURN NEW;
END; $$;

CREATE TRIGGER attempt_assessment_track_guard
BEFORE INSERT OR UPDATE OF initial_assessment_version_id,assessment_track_id ON attempt
FOR EACH ROW EXECUTE FUNCTION validate_attempt_assessment_track();

