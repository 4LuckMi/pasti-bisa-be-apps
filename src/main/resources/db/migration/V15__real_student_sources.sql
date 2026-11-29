-- Generated source sessions are snapshots, not separately advertised admin packages.
ALTER TABLE blueprint ADD COLUMN source_question_set_id UUID REFERENCES question_set(id);
CREATE INDEX blueprint_source_idx ON blueprint(source_question_set_id) WHERE source_question_set_id IS NOT NULL;

-- Retire only the old content fixture. Never delete attempts, answers or versions.
UPDATE blueprint SET status='ARCHIVED' WHERE demo AND code='DEMO_TRYOUT';
UPDATE question q SET archived_at=coalesce(q.archived_at,now())
WHERE q.code ~ '^DEMO-(UTBK|CPNS|KEDINASAN|SEKOLAH)-([1-9]|1[0-2])$'
AND EXISTS(SELECT 1 FROM question_version v WHERE v.question_id=q.id AND v.source_title='Dummy PastiSiap');

UPDATE topic t SET active=false FROM subtest s JOIN exam_type e ON e.id=s.exam_type_id
WHERE t.subtest_id=s.id AND e.code='DEMO' AND t.name='Aritmetika Dasar Contoh'
AND NOT EXISTS(SELECT 1 FROM question q WHERE q.topic_id=t.id AND q.archived_at IS NULL);
