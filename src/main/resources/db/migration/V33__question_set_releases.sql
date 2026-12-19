CREATE TABLE question_set_release (
    id UUID PRIMARY KEY,
    question_set_id UUID NOT NULL REFERENCES question_set(id),
    release_number INTEGER NOT NULL CHECK (release_number > 0),
    status VARCHAR(24) NOT NULL CHECK (status IN ('DRAFT','SUBMITTED','APPROVED','REJECTED','SUPERSEDED')),
    usage_scope VARCHAR(16) NOT NULL CHECK (usage_scope IN ('PRACTICE','TRYOUT','BOTH')),
    selection JSONB NOT NULL DEFAULT '{}'::jsonb,
    requested_count INTEGER NOT NULL CHECK (requested_count >= 0),
    excluded_count INTEGER NOT NULL CHECK (excluded_count >= 0),
    revision BIGINT NOT NULL DEFAULT 0 CHECK (revision >= 0),
    created_by UUID REFERENCES app_user(id),
    submitted_by UUID REFERENCES app_user(id),
    approved_by UUID REFERENCES app_user(id),
    rejected_by UUID REFERENCES app_user(id),
    superseded_by UUID REFERENCES question_set_release(id),
    submitted_at TIMESTAMPTZ,
    approved_at TIMESTAMPTZ,
    rejected_at TIMESTAMPTZ,
    decision_reason VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (question_set_id, release_number),
    UNIQUE (id, question_set_id)
);

CREATE UNIQUE INDEX question_set_release_one_approved_idx
    ON question_set_release(question_set_id, usage_scope)
    WHERE status = 'APPROVED';
CREATE INDEX question_set_release_review_queue_idx
    ON question_set_release(status, submitted_at, id);

CREATE TABLE question_set_release_item (
    release_id UUID NOT NULL,
    question_set_id UUID NOT NULL,
    position INTEGER NOT NULL CHECK (position > 0),
    question_id UUID NOT NULL,
    question_version_id UUID NOT NULL,
    subtest_id UUID NOT NULL,
    topic_id UUID,
    source_item_code VARCHAR(80) NOT NULL,
    difficulty VARCHAR(24),
    answer_type VARCHAR(32) NOT NULL,
    PRIMARY KEY (release_id, position),
    UNIQUE (release_id, question_id),
    FOREIGN KEY (release_id, question_set_id) REFERENCES question_set_release(id, question_set_id) ON DELETE CASCADE,
    FOREIGN KEY (question_set_id, question_id) REFERENCES question_set_item(question_set_id, question_id),
    FOREIGN KEY (question_version_id, question_id) REFERENCES question_version(id, question_id),
    FOREIGN KEY (question_id, subtest_id) REFERENCES question(id, subtest_id),
    FOREIGN KEY (topic_id) REFERENCES topic(id)
);
CREATE INDEX question_set_release_item_version_idx
    ON question_set_release_item(question_version_id, release_id);
CREATE INDEX question_set_release_item_source_idx
    ON question_set_release_item(question_set_id, subtest_id, difficulty);

CREATE FUNCTION guard_question_set_release_scope() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM question_set qs
        WHERE qs.id = NEW.question_set_id AND qs.usage_scope = NEW.usage_scope
    ) THEN
        RAISE EXCEPTION 'Release usage scope must match its question source' USING ERRCODE='23514';
    END IF;
    RETURN NEW;
END; $$;
CREATE TRIGGER question_set_release_scope_guard
BEFORE INSERT OR UPDATE OF question_set_id, usage_scope ON question_set_release
FOR EACH ROW EXECUTE FUNCTION guard_question_set_release_scope();

CREATE FUNCTION guard_question_set_release_transition() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.question_set_id <> OLD.question_set_id
       OR NEW.release_number <> OLD.release_number
       OR NEW.usage_scope <> OLD.usage_scope
       OR NEW.selection <> OLD.selection
       OR NEW.requested_count <> OLD.requested_count
       OR NEW.excluded_count <> OLD.excluded_count
       OR NEW.created_by IS DISTINCT FROM OLD.created_by
       OR NEW.created_at <> OLD.created_at THEN
        RAISE EXCEPTION 'Release identity and snapshot metadata are immutable' USING ERRCODE='23514';
    END IF;
    IF NOT (
        (OLD.status='DRAFT' AND NEW.status='SUBMITTED')
        OR (OLD.status='SUBMITTED' AND NEW.status IN ('APPROVED','REJECTED'))
        OR (OLD.status='APPROVED' AND NEW.status='SUPERSEDED')
    ) THEN
        RAISE EXCEPTION 'Invalid question source release transition' USING ERRCODE='23514';
    END IF;
    IF NEW.revision <> OLD.revision + 1 THEN
        RAISE EXCEPTION 'Release revision must increase by one' USING ERRCODE='23514';
    END IF;
    NEW.updated_at = now();
    RETURN NEW;
END; $$;
CREATE TRIGGER question_set_release_transition_guard
BEFORE UPDATE ON question_set_release
FOR EACH ROW EXECUTE FUNCTION guard_question_set_release_transition();

CREATE FUNCTION guard_question_set_release_item() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP <> 'INSERT' THEN
        RAISE EXCEPTION 'Release items are immutable' USING ERRCODE='23514';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM question_set_release WHERE id=NEW.release_id AND status='DRAFT') THEN
        RAISE EXCEPTION 'Items may only be inserted while a release is draft' USING ERRCODE='23514';
    END IF;
    RETURN NEW;
END; $$;
CREATE TRIGGER question_set_release_item_guard
BEFORE INSERT OR UPDATE OR DELETE ON question_set_release_item
FOR EACH ROW EXECUTE FUNCTION guard_question_set_release_item();

-- A release keeps its pinned published version even after a newer version is published.
CREATE VIEW release_eligible_question_version AS
SELECT q.id AS question_id,q.subtest_id,q.topic_id,s.exam_type_id,v.id AS version_id,v.version AS question_version,v.source_year,v.difficulty,v.shuffle_allowed,
       (v.answer_type='SINGLE_CHOICE' AND EXISTS(
           SELECT 1 FROM question_option o WHERE o.question_version_id=v.id AND o.score_weight>0
       )) AS weighted_ready,v.answer_type
FROM question q
JOIN subtest s ON s.id=q.subtest_id AND s.active
JOIN exam_type e ON e.id=s.exam_type_id AND e.active
JOIN exam_category c ON c.id=e.category_id AND c.active
LEFT JOIN topic t ON t.id=q.topic_id
JOIN question_version v ON v.question_id=q.id AND v.status='PUBLISHED'
WHERE q.withdrawn_at IS NULL AND q.archived_at IS NULL
AND (q.topic_id IS NULL OR t.active)
AND question_upload_available(q.id)
AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id) BETWEEN 2 AND 5
AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key)>=1
AND (
    (v.answer_type='SINGLE_CHOICE' AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key)=1)
    OR (v.answer_type='MULTIPLE_CHOICE' AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key)>=2)
)
AND NOT EXISTS(
    SELECT 1 FROM question_option o
    WHERE o.question_version_id=v.id AND (o.score_weight IS NULL OR o.score_weight<0)
);

-- Existing production content remains visible after migration through an initial approved snapshot.
INSERT INTO question_set_release(
    id,question_set_id,release_number,status,usage_scope,selection,requested_count,excluded_count,
    revision,decision_reason
)
SELECT gen_random_uuid(),qs.id,1,'DRAFT',qs.usage_scope,'{"mode":"MIGRATION_BACKFILL"}'::jsonb,
       count(*),0,0,'Initial approved release created during migration'
FROM question_set qs
JOIN question_set_item i ON i.question_set_id=qs.id
JOIN published_question_pool p ON p.question_id=i.question_id
WHERE qs.status='ACTIVE'
GROUP BY qs.id,qs.usage_scope;

INSERT INTO question_set_release_item(
    release_id,question_set_id,position,question_id,question_version_id,subtest_id,topic_id,
    source_item_code,difficulty,answer_type
)
SELECT r.id,r.question_set_id,
       row_number() OVER (PARTITION BY r.id ORDER BY i.subtest_id,i.source_item_code,i.question_id),
       i.question_id,p.version_id,p.subtest_id,p.topic_id,i.source_item_code,p.difficulty,p.answer_type
FROM question_set_release r
JOIN question_set_item i ON i.question_set_id=r.question_set_id
JOIN published_question_pool p ON p.question_id=i.question_id
WHERE r.selection->>'mode'='MIGRATION_BACKFILL';

UPDATE question_set_release
SET status='SUBMITTED',revision=1,submitted_at=now()
WHERE selection->>'mode'='MIGRATION_BACKFILL';

UPDATE question_set_release
SET status='APPROVED',revision=2,approved_at=now()
WHERE selection->>'mode'='MIGRATION_BACKFILL';

CREATE VIEW distributable_question_pool AS
SELECT r.id AS release_id,r.question_set_id,r.usage_scope AS release_usage_scope,
       p.question_id,p.subtest_id,p.topic_id,p.exam_type_id,p.version_id,p.question_version,p.source_year,p.difficulty,
       p.shuffle_allowed,p.weighted_ready,p.answer_type
FROM question_set_release r
JOIN question_set qs ON qs.id=r.question_set_id AND qs.status='ACTIVE'
JOIN question_set_release_item i ON i.release_id=r.id AND i.question_set_id=r.question_set_id
JOIN release_eligible_question_version p
  ON p.question_id=i.question_id AND p.version_id=i.question_version_id
WHERE r.status='APPROVED';

CREATE VIEW approved_question_pool AS
SELECT DISTINCT ON (question_id) question_id,subtest_id,topic_id,exam_type_id,version_id,source_year,difficulty,
       shuffle_allowed,weighted_ready,answer_type
FROM distributable_question_pool
ORDER BY question_id,question_version DESC,release_id;

CREATE OR REPLACE FUNCTION question_composition_available(subtest_uuid UUID,topic_uuid UUID,source_year_value INTEGER,
 source_ids UUID[],difficulty_quotas JSONB,scoring_method TEXT,session_mode TEXT)
RETURNS BIGINT LANGUAGE sql STABLE AS $$
 WITH eligible AS (
  SELECT DISTINCT ON (p.question_id) p.* FROM distributable_question_pool p WHERE p.subtest_id=subtest_uuid
   AND question_usage_allowed(p.question_id,session_mode)
   AND (topic_uuid IS NULL OR p.topic_id=topic_uuid)
   AND (source_year_value IS NULL OR p.source_year=source_year_value)
   AND scoring_method IN ('BINARY','OPTION_WEIGHT') AND (scoring_method<>'OPTION_WEIGHT' OR p.weighted_ready)
   AND (coalesce(cardinality(source_ids),0)=0 OR p.question_set_id=ANY(source_ids))
   ORDER BY p.question_id,p.question_version DESC,p.release_id
 ), quotas AS (
  SELECT q->>'difficulty' AS difficulty,(q->>'count')::int AS needed
  FROM jsonb_array_elements(coalesce(difficulty_quotas,'[]'::jsonb)) q
 ) SELECT CASE WHEN EXISTS(SELECT 1 FROM quotas) THEN
  (SELECT coalesce(sum(least(needed,(SELECT count(*) FROM eligible e WHERE e.difficulty=q.difficulty))),0) FROM quotas q)
  ELSE (SELECT count(*) FROM eligible) END;
$$;

CREATE OR REPLACE FUNCTION question_section_available(section_uuid UUID) RETURNS BIGINT LANGUAGE sql STABLE AS $$
 SELECT coalesce((SELECT question_composition_available(s.subtest_id,(s.filters->>'topicId')::uuid,
  (s.filters->>'sourceYear')::int,ARRAY(SELECT question_set_id FROM blueprint_section_source WHERE section_id=s.id),
  s.filters->'difficultyQuotas',p.method,b.mode)
 FROM blueprint_section s JOIN blueprint_version v ON v.id=s.blueprint_version_id
 JOIN blueprint b ON b.id=v.blueprint_id JOIN scoring_policy p ON p.id=v.scoring_policy_id
 WHERE s.id=section_uuid AND p.status='ACTIVE' AND p.method IN ('BINARY','OPTION_WEIGHT')),0);
$$;
