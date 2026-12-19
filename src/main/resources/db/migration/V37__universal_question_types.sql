ALTER TABLE question_version DROP CONSTRAINT IF EXISTS question_version_answer_type_check;
ALTER TABLE question_version ADD CONSTRAINT question_version_answer_type_check CHECK(answer_type IN (
    'SINGLE_CHOICE','MULTIPLE_CHOICE','MULTIPLE_CHOICE_EXACT','TRUE_FALSE_MATRIX','NUMERIC_SHORT_ANSWER'
));
ALTER TABLE question_version ADD COLUMN answer_key JSONB NOT NULL DEFAULT '{}'::jsonb CHECK(jsonb_typeof(answer_key)='object');

-- This deterministic backfill is the only allowed mutation of existing published versions.
-- PostgreSQL runs Flyway migrations transactionally, so the guard is restored on failure too.
ALTER TABLE question_version DISABLE TRIGGER question_version_immutable_guard;
UPDATE question_version v SET answer_key=jsonb_build_object(
    'optionCodes',coalesce((SELECT jsonb_agg(o.option_code ORDER BY o.original_position)
        FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key),'[]'::jsonb)
);
ALTER TABLE question_version ENABLE TRIGGER question_version_immutable_guard;

ALTER TABLE answer ADD COLUMN response_payload JSONB;

CREATE OR REPLACE FUNCTION answer_has_response(item_uuid UUID) RETURNS boolean LANGUAGE sql STABLE AS $$
 SELECT EXISTS(SELECT 1 FROM answer_selection WHERE attempt_item_id=item_uuid)
 OR EXISTS(SELECT 1 FROM answer WHERE attempt_item_id=item_uuid AND response_payload IS NOT NULL);
$$;

CREATE OR REPLACE FUNCTION answer_matches_key(item_uuid UUID) RETURNS boolean LANGUAGE sql STABLE AS $$
 SELECT CASE v.answer_type
  WHEN 'SINGLE_CHOICE' THEN
   EXISTS(SELECT 1 FROM answer_selection WHERE attempt_item_id=item_uuid)
   AND NOT EXISTS(SELECT o.id FROM question_option o WHERE o.question_version_id=i.question_version_id AND o.correct_key
      EXCEPT SELECT option_id FROM answer_selection WHERE attempt_item_id=item_uuid)
   AND NOT EXISTS(SELECT s.option_id FROM answer_selection s JOIN question_option o ON o.id=s.option_id
      WHERE s.attempt_item_id=item_uuid AND NOT o.correct_key)
  WHEN 'MULTIPLE_CHOICE' THEN
   EXISTS(SELECT 1 FROM answer_selection WHERE attempt_item_id=item_uuid)
   AND NOT EXISTS(SELECT o.id FROM question_option o WHERE o.question_version_id=i.question_version_id AND o.correct_key
      EXCEPT SELECT option_id FROM answer_selection WHERE attempt_item_id=item_uuid)
   AND NOT EXISTS(SELECT s.option_id FROM answer_selection s JOIN question_option o ON o.id=s.option_id
      WHERE s.attempt_item_id=item_uuid AND NOT o.correct_key)
  WHEN 'MULTIPLE_CHOICE_EXACT' THEN
   EXISTS(SELECT 1 FROM answer_selection WHERE attempt_item_id=item_uuid)
   AND NOT EXISTS(SELECT o.id FROM question_option o WHERE o.question_version_id=i.question_version_id AND o.correct_key
      EXCEPT SELECT option_id FROM answer_selection WHERE attempt_item_id=item_uuid)
   AND NOT EXISTS(SELECT s.option_id FROM answer_selection s JOIN question_option o ON o.id=s.option_id
      WHERE s.attempt_item_id=item_uuid AND NOT o.correct_key)
  WHEN 'TRUE_FALSE_MATRIX' THEN
   a.response_payload IS NOT NULL
   AND NOT EXISTS(
      SELECT 1 FROM question_option o
      WHERE o.question_version_id=i.question_version_id
        AND coalesce((a.response_payload->>o.option_code)::boolean,false) IS DISTINCT FROM o.correct_key
   )
   AND NOT EXISTS(
      SELECT key FROM jsonb_object_keys(a.response_payload) key
      WHERE NOT EXISTS(SELECT 1 FROM question_option o WHERE o.question_version_id=i.question_version_id AND o.option_code=key)
   )
  WHEN 'NUMERIC_SHORT_ANSWER' THEN
   a.response_payload ? 'value'
   AND abs((a.response_payload->>'value')::numeric-(v.answer_key->>'value')::numeric)
       <= coalesce((v.answer_key->>'tolerance')::numeric,0)
  ELSE false END
 FROM attempt_item i JOIN question_version v ON v.id=i.question_version_id
 LEFT JOIN answer a ON a.attempt_item_id=i.id WHERE i.id=item_uuid;
$$;

CREATE OR REPLACE VIEW published_question_pool AS
SELECT q.id AS question_id,q.subtest_id,q.topic_id,s.exam_type_id,v.id AS version_id,v.source_year,v.difficulty,v.shuffle_allowed,
       (v.answer_type='SINGLE_CHOICE' AND EXISTS(SELECT 1 FROM question_option o WHERE o.question_version_id=v.id AND o.score_weight>0)) AS weighted_ready,v.answer_type
FROM question q JOIN subtest s ON s.id=q.subtest_id AND s.active
JOIN exam_type e ON e.id=s.exam_type_id AND e.active JOIN exam_category c ON c.id=e.category_id AND c.active
LEFT JOIN topic t ON t.id=q.topic_id
JOIN LATERAL(SELECT * FROM question_version WHERE question_id=q.id AND status='PUBLISHED' ORDER BY version DESC LIMIT 1) v ON true
WHERE q.withdrawn_at IS NULL AND q.archived_at IS NULL AND (q.topic_id IS NULL OR t.active)
AND question_upload_available(q.id)
AND (
 (v.answer_type='SINGLE_CHOICE' AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id) BETWEEN 2 AND 5
   AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key)=1)
 OR (v.answer_type IN ('MULTIPLE_CHOICE','MULTIPLE_CHOICE_EXACT') AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id) BETWEEN 2 AND 5
   AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key)>=2)
 OR (v.answer_type='TRUE_FALSE_MATRIX' AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id) BETWEEN 2 AND 5)
 OR (v.answer_type='NUMERIC_SHORT_ANSWER' AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id)=0
   AND v.answer_key ? 'value' AND v.answer_key ? 'tolerance')
)
AND NOT EXISTS(SELECT 1 FROM question_option o WHERE o.question_version_id=v.id AND (o.score_weight IS NULL OR o.score_weight<0));

CREATE OR REPLACE VIEW release_eligible_question_version AS
SELECT q.id AS question_id,q.subtest_id,q.topic_id,s.exam_type_id,v.id AS version_id,v.version AS question_version,v.source_year,v.difficulty,v.shuffle_allowed,
       (v.answer_type='SINGLE_CHOICE' AND EXISTS(SELECT 1 FROM question_option o WHERE o.question_version_id=v.id AND o.score_weight>0)) AS weighted_ready,v.answer_type
FROM question q JOIN subtest s ON s.id=q.subtest_id AND s.active
JOIN exam_type e ON e.id=s.exam_type_id AND e.active JOIN exam_category c ON c.id=e.category_id AND c.active
LEFT JOIN topic t ON t.id=q.topic_id JOIN question_version v ON v.question_id=q.id AND v.status='PUBLISHED'
WHERE q.withdrawn_at IS NULL AND q.archived_at IS NULL AND (q.topic_id IS NULL OR t.active) AND question_upload_available(q.id)
AND (
 (v.answer_type='SINGLE_CHOICE' AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id) BETWEEN 2 AND 5
   AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key)=1)
 OR (v.answer_type IN ('MULTIPLE_CHOICE','MULTIPLE_CHOICE_EXACT') AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id) BETWEEN 2 AND 5
   AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key)>=2)
 OR (v.answer_type='TRUE_FALSE_MATRIX' AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id) BETWEEN 2 AND 5)
 OR (v.answer_type='NUMERIC_SHORT_ANSWER' AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id)=0
   AND v.answer_key ? 'value' AND v.answer_key ? 'tolerance')
)
AND NOT EXISTS(SELECT 1 FROM question_option o WHERE o.question_version_id=v.id AND (o.score_weight IS NULL OR o.score_weight<0));

