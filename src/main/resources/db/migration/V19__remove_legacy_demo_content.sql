-- Legacy demo fixtures must not appear in operational admin/staff data.
-- Referenced snapshots are retained for history; unreferenced fixtures are removed.
UPDATE exam_type SET active=false WHERE code='DEMO';
UPDATE subtest SET active=false
WHERE exam_type_id IN (SELECT id FROM exam_type WHERE code='DEMO');
UPDATE topic SET active=false
WHERE subtest_id IN (SELECT s.id FROM subtest s JOIN exam_type e ON e.id=s.exam_type_id WHERE e.code='DEMO');

CREATE TEMP TABLE legacy_demo_blueprint ON COMMIT DROP AS
SELECT b.id FROM blueprint b
WHERE (b.demo OR b.code='DEMO_TRYOUT')
  AND NOT EXISTS (
    SELECT 1 FROM blueprint_version v JOIN attempt a ON a.blueprint_version_id=v.id
    WHERE v.blueprint_id=b.id
  )
  AND NOT EXISTS (
    SELECT 1 FROM blueprint_version v JOIN exam_form f ON f.blueprint_version_id=v.id
    WHERE v.blueprint_id=b.id
  );

UPDATE blueprint SET active_version_id=NULL
WHERE id IN (SELECT id FROM legacy_demo_blueprint);

DELETE FROM blueprint_section_source
WHERE section_id IN (
  SELECT s.id FROM blueprint_section s JOIN blueprint_version v ON v.id=s.blueprint_version_id
  WHERE v.blueprint_id IN (SELECT id FROM legacy_demo_blueprint)
);

ALTER TABLE blueprint_section DISABLE TRIGGER blueprint_section_immutable_guard;
DELETE FROM blueprint_section
WHERE blueprint_version_id IN (
  SELECT id FROM blueprint_version WHERE blueprint_id IN (SELECT id FROM legacy_demo_blueprint)
);
ALTER TABLE blueprint_section ENABLE TRIGGER blueprint_section_immutable_guard;

ALTER TABLE blueprint_version DISABLE TRIGGER blueprint_version_immutable_guard;
DELETE FROM blueprint_version WHERE blueprint_id IN (SELECT id FROM legacy_demo_blueprint);
ALTER TABLE blueprint_version ENABLE TRIGGER blueprint_version_immutable_guard;

DELETE FROM blueprint WHERE id IN (SELECT id FROM legacy_demo_blueprint);

CREATE TEMP TABLE legacy_demo_question ON COMMIT DROP AS
SELECT DISTINCT q.id FROM question q JOIN question_version v ON v.question_id=q.id
WHERE q.code ~ '^DEMO-(UTBK|CPNS|KEDINASAN|SEKOLAH)-([1-9]|1[0-2])$'
  AND v.source_title='Dummy PastiSiap'
  AND NOT EXISTS (SELECT 1 FROM attempt_item i WHERE i.question_id=q.id)
  AND NOT EXISTS (
    SELECT 1 FROM question_version version JOIN exam_form_item item ON item.question_version_id=version.id
    WHERE version.question_id=q.id
  );

DELETE FROM question_set_item WHERE question_id IN (SELECT id FROM legacy_demo_question);
UPDATE import_candidate SET expected_version_id=NULL,resolved_version_id=NULL,resolved_question_id=NULL
WHERE resolved_question_id IN (SELECT id FROM legacy_demo_question)
   OR expected_version_id IN (SELECT v.id FROM question_version v WHERE v.question_id IN (SELECT id FROM legacy_demo_question));

ALTER TABLE question_asset DISABLE TRIGGER question_asset_source_guard;
DELETE FROM question_asset
WHERE question_version_id IN (SELECT id FROM question_version WHERE question_id IN (SELECT id FROM legacy_demo_question));
ALTER TABLE question_asset ENABLE TRIGGER question_asset_source_guard;

ALTER TABLE question_option DISABLE TRIGGER question_option_immutable_guard;
DELETE FROM question_option
WHERE question_version_id IN (SELECT id FROM question_version WHERE question_id IN (SELECT id FROM legacy_demo_question));
ALTER TABLE question_option ENABLE TRIGGER question_option_immutable_guard;

ALTER TABLE question_version DISABLE TRIGGER question_version_immutable_guard;
DELETE FROM question_version WHERE question_id IN (SELECT id FROM legacy_demo_question);
ALTER TABLE question_version ENABLE TRIGGER question_version_immutable_guard;

DELETE FROM question WHERE id IN (SELECT id FROM legacy_demo_question);

DELETE FROM scoring_policy p
WHERE p.code='DEMO_BINARY'
  AND NOT EXISTS (SELECT 1 FROM blueprint_version v WHERE v.scoring_policy_id=p.id)
  AND NOT EXISTS (SELECT 1 FROM score_run s WHERE s.scoring_policy_id=p.id)
  AND NOT EXISTS (SELECT 1 FROM leaderboard_cohort c WHERE c.scoring_policy_id=p.id);
