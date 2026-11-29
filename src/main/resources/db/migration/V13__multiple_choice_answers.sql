ALTER TABLE question_version ADD COLUMN answer_type VARCHAR(24) NOT NULL DEFAULT 'SINGLE_CHOICE'
 CHECK(answer_type IN ('SINGLE_CHOICE','MULTIPLE_CHOICE'));
CREATE TABLE answer_selection (
 attempt_item_id UUID NOT NULL REFERENCES answer(attempt_item_id),
 option_id UUID NOT NULL REFERENCES question_option(id),
 PRIMARY KEY(attempt_item_id,option_id)
);
INSERT INTO answer_selection(attempt_item_id,option_id) SELECT attempt_item_id,selected_option_id FROM answer WHERE selected_option_id IS NOT NULL;
CREATE FUNCTION guard_answer_selection() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE item_uuid UUID; version_uuid UUID; attempt_state TEXT; deadline TIMESTAMPTZ; kind TEXT;
BEGIN
 IF TG_OP='UPDATE' THEN RAISE EXCEPTION 'Replace selections with delete and insert' USING ERRCODE='23514'; END IF;
 item_uuid=CASE WHEN TG_OP='DELETE' THEN OLD.attempt_item_id ELSE NEW.attempt_item_id END;
 SELECT i.question_version_id,a.status,a.deadline_at,v.answer_type INTO version_uuid,attempt_state,deadline,kind
 FROM attempt_item i JOIN attempt a ON a.id=i.attempt_id JOIN question_version v ON v.id=i.question_version_id
 WHERE i.id=item_uuid FOR UPDATE OF a;
 IF attempt_state IS DISTINCT FROM 'IN_PROGRESS' OR deadline<=statement_timestamp() THEN
 RAISE EXCEPTION 'Attempt is no longer accepting selections' USING ERRCODE='23514'; END IF;
 IF TG_OP='INSERT' THEN
  IF NOT EXISTS(SELECT 1 FROM question_option WHERE id=NEW.option_id AND question_version_id=version_uuid) THEN
   RAISE EXCEPTION 'Selection must belong to snapshot question version' USING ERRCODE='23514'; END IF;
  IF kind='SINGLE_CHOICE' AND EXISTS(SELECT 1 FROM answer_selection WHERE attempt_item_id=item_uuid) THEN
   RAISE EXCEPTION 'Single choice accepts one selection' USING ERRCODE='23514'; END IF;
  RETURN NEW;
 END IF;
 RETURN OLD;
END; $$;
CREATE TRIGGER answer_selection_guard BEFORE INSERT OR UPDATE OR DELETE ON answer_selection FOR EACH ROW EXECUTE FUNCTION guard_answer_selection();
CREATE FUNCTION answer_matches_key(item_uuid UUID) RETURNS boolean LANGUAGE sql STABLE AS $$
 SELECT EXISTS(SELECT 1 FROM answer_selection WHERE attempt_item_id=item_uuid)
 AND NOT EXISTS(SELECT o.id FROM attempt_item i JOIN question_option o ON o.question_version_id=i.question_version_id AND o.correct_key
  WHERE i.id=item_uuid EXCEPT SELECT option_id FROM answer_selection WHERE attempt_item_id=item_uuid)
 AND NOT EXISTS(SELECT s.option_id FROM answer_selection s JOIN question_option o ON o.id=s.option_id WHERE s.attempt_item_id=item_uuid AND NOT o.correct_key);
$$;

CREATE OR REPLACE VIEW published_question_pool AS
SELECT q.id AS question_id,q.subtest_id,q.topic_id,s.exam_type_id,v.id AS version_id,v.source_year,v.difficulty,v.shuffle_allowed,
       (v.answer_type='SINGLE_CHOICE' AND EXISTS(SELECT 1 FROM question_option o WHERE o.question_version_id=v.id AND o.score_weight>0)) AS weighted_ready,v.answer_type
FROM question q JOIN subtest s ON s.id=q.subtest_id AND s.active
JOIN exam_type e ON e.id=s.exam_type_id AND e.active JOIN exam_category c ON c.id=e.category_id AND c.active
LEFT JOIN topic t ON t.id=q.topic_id
JOIN LATERAL(SELECT * FROM question_version WHERE question_id=q.id AND status='PUBLISHED' ORDER BY version DESC LIMIT 1) v ON true
WHERE q.withdrawn_at IS NULL AND q.archived_at IS NULL AND (q.topic_id IS NULL OR t.active)
AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id) BETWEEN 2 AND 5
AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key)>=1
AND ((v.answer_type='SINGLE_CHOICE' AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key)=1) OR (v.answer_type='MULTIPLE_CHOICE' AND (SELECT count(*) FROM question_option o WHERE o.question_version_id=v.id AND o.correct_key)>=2))
AND NOT EXISTS(SELECT 1 FROM question_option o WHERE o.question_version_id=v.id AND (o.score_weight IS NULL OR o.score_weight<0));

