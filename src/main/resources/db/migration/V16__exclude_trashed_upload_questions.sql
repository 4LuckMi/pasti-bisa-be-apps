-- Trash retains provenance and historical snapshots, but removes linked masters from every new pool.
CREATE INDEX candidate_resolved_question_trash_idx ON import_candidate(resolved_question_id,batch_id)
WHERE resolved_question_id IS NOT NULL;

CREATE FUNCTION question_upload_available(question_uuid UUID) RETURNS boolean LANGUAGE sql STABLE AS $$
 SELECT NOT EXISTS (
   SELECT 1 FROM import_candidate c JOIN import_batch b ON b.id=c.batch_id
   WHERE b.deleted_at IS NOT NULL AND c.resolved_question_id=question_uuid
 ) AND NOT EXISTS (
   SELECT 1 FROM question q JOIN import_candidate c ON c.id=q.candidate_id
   JOIN import_batch b ON b.id=c.batch_id
   WHERE q.id=question_uuid AND b.deleted_at IS NOT NULL
 );
$$;

-- Selection holds a shared lock until its snapshot commits. Trash/restore waits for it,
-- so a start and a trash operation cannot observe half of a pool state change.
CREATE FUNCTION lock_upload_pool_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 IF NEW.deleted_at IS DISTINCT FROM OLD.deleted_at THEN
   PERFORM pg_advisory_xact_lock(149243);
 END IF;
 RETURN NEW;
END; $$;
CREATE TRIGGER upload_pool_change_guard BEFORE UPDATE OF deleted_at ON import_batch
FOR EACH ROW EXECUTE FUNCTION lock_upload_pool_change();

CREATE OR REPLACE VIEW published_question_pool AS
SELECT q.id AS question_id,q.subtest_id,q.topic_id,s.exam_type_id,v.id AS version_id,v.source_year,v.difficulty,v.shuffle_allowed,
       (v.answer_type='SINGLE_CHOICE' AND EXISTS(SELECT 1 FROM question_option o WHERE o.question_version_id=v.id AND o.score_weight>0)) AS weighted_ready,v.answer_type
FROM question q JOIN subtest s ON s.id=q.subtest_id AND s.active
JOIN exam_type e ON e.id=s.exam_type_id AND e.active JOIN exam_category c ON c.id=e.category_id AND c.active
LEFT JOIN topic t ON t.id=q.topic_id
JOIN LATERAL(SELECT * FROM question_version WHERE question_id=q.id AND status='PUBLISHED' ORDER BY version DESC LIMIT 1) v ON true
WHERE q.withdrawn_at IS NULL AND q.archived_at IS NULL AND (q.topic_id IS NULL OR t.active)
AND question_upload_available(q.id)
AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id) BETWEEN 2 AND 5
AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key)>=1
AND ((v.answer_type='SINGLE_CHOICE' AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key)=1) OR (v.answer_type='MULTIPLE_CHOICE' AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key)>=2))
AND NOT EXISTS(SELECT 1 FROM question_option o WHERE o.question_version_id=v.id AND (o.score_weight IS NULL OR o.score_weight<0));
