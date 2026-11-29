
ALTER TABLE question ADD COLUMN usage_scope VARCHAR(16) NOT NULL DEFAULT 'BOTH' CHECK(usage_scope IN ('PRACTICE','TRYOUT','BOTH'));
ALTER TABLE question_set ADD COLUMN usage_scope VARCHAR(16) NOT NULL DEFAULT 'BOTH' CHECK(usage_scope IN ('PRACTICE','TRYOUT','BOTH'));
ALTER TABLE import_batch ADD COLUMN usage_scope VARCHAR(16) NOT NULL DEFAULT 'BOTH' CHECK(usage_scope IN ('PRACTICE','TRYOUT','BOTH'));
ALTER TABLE question ADD COLUMN withdrawn_at TIMESTAMPTZ;
ALTER TABLE question ADD COLUMN publication_revision BIGINT NOT NULL DEFAULT 0;
CREATE FUNCTION question_usage_allowed(question_uuid UUID, session_mode TEXT) RETURNS boolean LANGUAGE sql STABLE AS $$
 SELECT EXISTS(SELECT 1 FROM question WHERE id=question_uuid AND (usage_scope='BOTH' OR usage_scope=session_mode));
$$;
CREATE FUNCTION guard_question_usage() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE source_scope TEXT; master_scope TEXT;
BEGIN
 SELECT usage_scope INTO source_scope FROM question_set WHERE id=NEW.question_set_id FOR SHARE;
 SELECT usage_scope INTO master_scope FROM question WHERE id=NEW.question_id FOR SHARE;
 IF source_scope<>master_scope THEN RAISE EXCEPTION 'Question usage must match source usage' USING ERRCODE='23514'; END IF;
 RETURN NEW;
END; $$;
CREATE TRIGGER question_source_usage_guard BEFORE INSERT OR UPDATE ON question_set_item FOR EACH ROW EXECUTE FUNCTION guard_question_usage();
CREATE FUNCTION guard_immutable_usage() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 IF NEW.usage_scope<>OLD.usage_scope THEN RAISE EXCEPTION 'Usage scope is immutable; create a new source or master' USING ERRCODE='23514'; END IF;
 RETURN NEW;
END; $$;
CREATE TRIGGER question_usage_immutable BEFORE UPDATE ON question FOR EACH ROW EXECUTE FUNCTION guard_immutable_usage();
CREATE TRIGGER source_usage_immutable BEFORE UPDATE ON question_set FOR EACH ROW EXECUTE FUNCTION guard_immutable_usage();
CREATE FUNCTION check_section_usage() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 IF NOT EXISTS(SELECT 1 FROM blueprint_section s JOIN blueprint_version v ON v.id=s.blueprint_version_id
 JOIN blueprint b ON b.id=v.blueprint_id JOIN question_set qs ON qs.id=NEW.question_set_id
 WHERE s.id=NEW.section_id AND (qs.usage_scope='BOTH' OR qs.usage_scope=b.mode)) THEN
 RAISE EXCEPTION 'Source usage must match blueprint mode' USING ERRCODE='23514'; END IF;
 RETURN NEW;
END; $$;
CREATE TRIGGER section_usage_guard BEFORE INSERT OR UPDATE ON blueprint_section_source FOR EACH ROW EXECUTE FUNCTION check_section_usage();
CREATE INDEX question_available_usage_idx ON question(usage_scope,subtest_id) WHERE archived_at IS NULL AND withdrawn_at IS NULL;
CREATE INDEX candidate_review_filter_idx ON import_candidate(batch_id,sheet_id,(validation_errors='[]'::jsonb),(resolved_question_id IS NOT NULL));
CREATE OR REPLACE VIEW published_question_pool AS
SELECT q.id AS question_id,q.subtest_id,q.topic_id,s.exam_type_id,v.id AS version_id,v.source_year,v.difficulty,v.shuffle_allowed,
       EXISTS(SELECT 1 FROM question_option o WHERE o.question_version_id=v.id AND o.score_weight>0) AS weighted_ready
FROM question q JOIN subtest s ON s.id=q.subtest_id AND s.active
JOIN exam_type e ON e.id=s.exam_type_id AND e.active JOIN exam_category c ON c.id=e.category_id AND c.active
LEFT JOIN topic t ON t.id=q.topic_id
JOIN LATERAL(SELECT * FROM question_version WHERE question_id=q.id AND status='PUBLISHED' ORDER BY version DESC LIMIT 1) v ON true
WHERE q.withdrawn_at IS NULL AND q.archived_at IS NULL AND (q.topic_id IS NULL OR t.active)
AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id) BETWEEN 2 AND 5
AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key)=1
AND NOT EXISTS(SELECT 1 FROM question_option o WHERE o.question_version_id=v.id AND (o.score_weight IS NULL OR o.score_weight<0));

CREATE OR REPLACE FUNCTION question_section_available(section_uuid UUID) RETURNS BIGINT LANGUAGE sql STABLE AS $$
WITH definition AS (
    SELECT s.*,p.method,b.mode FROM blueprint_section s JOIN blueprint_version v ON v.id=s.blueprint_version_id
    JOIN blueprint b ON b.id=v.blueprint_id JOIN scoring_policy p ON p.id=v.scoring_policy_id AND p.status='ACTIVE' AND p.method IN ('BINARY','OPTION_WEIGHT')
    WHERE s.id=section_uuid
), eligible AS (
    SELECT pool.* FROM definition d JOIN published_question_pool pool ON pool.subtest_id=d.subtest_id
    WHERE question_usage_allowed(pool.question_id,d.mode) AND (d.filters->>'topicId' IS NULL OR pool.topic_id=(d.filters->>'topicId')::uuid)
    AND (d.filters->>'sourceYear' IS NULL OR pool.source_year=(d.filters->>'sourceYear')::int)
    AND (d.method<>'OPTION_WEIGHT' OR pool.weighted_ready)
    AND (NOT EXISTS(SELECT 1 FROM blueprint_section_source ss WHERE ss.section_id=d.id)
      OR EXISTS(SELECT 1 FROM blueprint_section_source ss JOIN question_set qs ON qs.id=ss.question_set_id AND qs.status='ACTIVE'
        JOIN question_set_item i ON i.question_set_id=qs.id WHERE ss.section_id=d.id AND i.question_id=pool.question_id))
), quotas AS (
    SELECT q->>'difficulty' AS difficulty,(q->>'count')::int AS needed FROM definition d,
    jsonb_array_elements(coalesce(d.filters->'difficultyQuotas','[]'::jsonb)) q
)
SELECT CASE WHEN EXISTS(SELECT 1 FROM quotas) THEN
    (SELECT coalesce(sum(least(needed,(SELECT count(*) FROM eligible e WHERE e.difficulty=q.difficulty))),0) FROM quotas q)
    ELSE (SELECT count(*) FROM eligible) END;
$$;
