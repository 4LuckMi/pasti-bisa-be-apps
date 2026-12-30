-- Nilai SKD (CPNS dan Kedinasan): kunci TWK dan TIU bernilai 5, pilihan TKP bernilai 1 sampai 5, jawaban kosong 0.
-- SCORED = tiap pilihan punya skor (TKP). SINGLE_KEY = satu kunci. NULL = bukan SKD.
CREATE FUNCTION skd_scoring(category_code TEXT, exam_code TEXT, subtest_code TEXT) RETURNS TEXT LANGUAGE sql IMMUTABLE AS $$
 SELECT CASE
  WHEN category_code NOT IN ('CPNS','KEDINASAN') OR exam_code<>'SKD' THEN NULL
  WHEN subtest_code='TKP' THEN 'SCORED'
  ELSE 'SINGLE_KEY' END;
$$;

CREATE FUNCTION subtest_skd_scoring(subtest_uuid UUID) RETURNS TEXT LANGUAGE sql STABLE AS $$
 SELECT skd_scoring(c.code,e.code,s.code)
 FROM subtest s JOIN exam_type e ON e.id=s.exam_type_id JOIN exam_category c ON c.id=e.category_id
 WHERE s.id=subtest_uuid;
$$;

CREATE FUNCTION skd_scores_ready(version_uuid UUID, scoring TEXT) RETURNS BOOLEAN LANGUAGE sql STABLE AS $$
 SELECT coalesce(CASE scoring
  WHEN 'SCORED' THEN array_agg(o.score_weight ORDER BY o.score_weight)=ARRAY[1,2,3,4,5]::numeric[]
   AND bool_and(o.correct_key=(o.score_weight=5))
  ELSE bool_and(o.score_weight=CASE WHEN o.correct_key THEN 5 ELSE 0 END) END,false)
 FROM question_option o WHERE o.question_version_id=version_uuid;
$$;

-- Trigger dimatikan sebentar karena pilihan pada soal terbit terkunci. Teks dan kuncinya tidak berubah.
-- Hasil lama sudah tersimpan di score_run dan tidak dihitung ulang.
ALTER TABLE question_option DISABLE TRIGGER question_option_immutable_guard;

UPDATE question_option o
SET score_weight=CASE WHEN o.correct_key THEN 5 ELSE 0 END
FROM question_version v
JOIN question q ON q.id=v.question_id
WHERE v.id=o.question_version_id AND v.answer_type='SINGLE_CHOICE'
  AND subtest_skd_scoring(q.subtest_id)='SINGLE_KEY'
  AND o.score_weight<>CASE WHEN o.correct_key THEN 5 ELSE 0 END;

ALTER TABLE question_option ENABLE TRIGGER question_option_immutable_guard;

-- Skala 550 = nilai maksimal SKD (TWK 150, TIU 175, TKP 225) untuk paket dengan 30, 35, dan 45 soal.
INSERT INTO scoring_policy(id,code,version,method,rules,aggregation,scale,rounding,code_hash,status)
VALUES(gen_random_uuid(),'SKD_TRYOUT',1,'OPTION_WEIGHT','{"emptyPoints":0}','SUM',550,'HALF_UP','skd-tryout-v1','ACTIVE')
ON CONFLICT(code,version) DO NOTHING;

-- Sama dengan V37. Bedanya, soal SKD hanya boleh dipakai kalau skor pilihannya lengkap.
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
AND NOT EXISTS(SELECT 1 FROM question_option o WHERE o.question_version_id=v.id AND (o.score_weight IS NULL OR o.score_weight<0))
AND (skd_scoring(c.code,e.code,s.code) IS NULL
 OR (v.answer_type='SINGLE_CHOICE' AND skd_scores_ready(v.id,skd_scoring(c.code,e.code,s.code))));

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
AND NOT EXISTS(SELECT 1 FROM question_option o WHERE o.question_version_id=v.id AND (o.score_weight IS NULL OR o.score_weight<0))
AND (skd_scoring(c.code,e.code,s.code) IS NULL
 OR (v.answer_type='SINGLE_CHOICE' AND skd_scores_ready(v.id,skd_scoring(c.code,e.code,s.code))));
