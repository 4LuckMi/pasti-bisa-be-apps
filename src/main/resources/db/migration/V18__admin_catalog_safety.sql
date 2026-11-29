ALTER TABLE blueprint ADD COLUMN revision BIGINT NOT NULL DEFAULT 0 CHECK(revision>=0);
CREATE FUNCTION bump_blueprint_revision() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN NEW.revision=OLD.revision+1; RETURN NEW; END; $$;
CREATE TRIGGER blueprint_revision_guard BEFORE UPDATE ON blueprint FOR EACH ROW EXECUTE FUNCTION bump_blueprint_revision();

CREATE TABLE admin_catalog_request (
 actor_id UUID NOT NULL REFERENCES app_user(id), request_key VARCHAR(128) NOT NULL,
 request_hash CHAR(64) NOT NULL, response JSONB NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 PRIMARY KEY(actor_id,request_key)
);

-- Preview and saved-section readiness deliberately share the same global eligibility function.
CREATE FUNCTION question_composition_available(subtest_uuid UUID,topic_uuid UUID,source_year_value INTEGER,
 source_ids UUID[],difficulty_quotas JSONB,scoring_method TEXT,session_mode TEXT)
RETURNS BIGINT LANGUAGE sql STABLE AS $$
 WITH eligible AS (
  SELECT p.* FROM published_question_pool p WHERE p.subtest_id=subtest_uuid
   AND question_usage_allowed(p.question_id,session_mode)
   AND (topic_uuid IS NULL OR p.topic_id=topic_uuid)
   AND (source_year_value IS NULL OR p.source_year=source_year_value)
   AND scoring_method IN ('BINARY','OPTION_WEIGHT') AND (scoring_method<>'OPTION_WEIGHT' OR p.weighted_ready)
   AND (coalesce(cardinality(source_ids),0)=0 OR EXISTS(
    SELECT 1 FROM question_set qs JOIN question_set_item i ON i.question_set_id=qs.id
    WHERE qs.id=ANY(source_ids) AND qs.status='ACTIVE' AND i.question_id=p.question_id))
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
