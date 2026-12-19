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
        AND (NOT a.response_payload ? o.option_code
          OR (a.response_payload->>o.option_code)::boolean IS DISTINCT FROM o.correct_key)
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
