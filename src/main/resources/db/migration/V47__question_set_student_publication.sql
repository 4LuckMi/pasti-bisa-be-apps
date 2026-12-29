-- Menyetujui isi soal (release APPROVED) tidak lagi berarti menerbitkannya ke siswa.
-- NULL = belum diterbitkan. Sumber lama sengaja dimulai sebagai belum terbit karena
-- belum pernah ada keputusan publish dari admin.
ALTER TABLE question_set
    ADD COLUMN student_published_at TIMESTAMPTZ,
    ADD COLUMN student_published_by UUID REFERENCES app_user(id),
    ADD CONSTRAINT question_set_publication_requires_active
        CHECK (student_published_at IS NULL OR status = 'ACTIVE');

-- Mengarsipkan sumber mencabut publikasinya. Staff yang mengaktifkannya kembali
-- tidak boleh menampilkannya lagi ke siswa tanpa keputusan admin.
CREATE OR REPLACE FUNCTION bump_question_set_revision() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.status <> 'ACTIVE' THEN
        NEW.student_published_at = NULL;
        NEW.student_published_by = NULL;
    END IF;
    NEW.revision = OLD.revision + 1;
    RETURN NEW;
END; $$;

-- Pool latihan siswa: disetujui dan sumbernya sudah diterbitkan admin.
CREATE VIEW student_practice_question_pool AS
SELECT DISTINCT ON (p.question_id) p.question_id,p.subtest_id,p.topic_id,p.exam_type_id,p.version_id
FROM distributable_question_pool p
JOIN question_set qs ON qs.id = p.question_set_id AND qs.student_published_at IS NOT NULL
WHERE question_usage_allowed(p.question_id,'PRACTICE')
ORDER BY p.question_id,p.question_version DESC,p.release_id;

-- Sama dengan V33, ditambah syarat publikasi untuk mode PRACTICE.
-- Tryout tidak berubah: admin menerbitkannya lewat paket.
CREATE OR REPLACE FUNCTION question_composition_available(subtest_uuid UUID,topic_uuid UUID,source_year_value INTEGER,
 source_ids UUID[],difficulty_quotas JSONB,scoring_method TEXT,session_mode TEXT)
RETURNS BIGINT LANGUAGE sql STABLE AS $$
 WITH eligible AS (
  SELECT DISTINCT ON (p.question_id) p.* FROM distributable_question_pool p WHERE p.subtest_id=subtest_uuid
   AND question_usage_allowed(p.question_id,session_mode)
   AND (session_mode<>'PRACTICE' OR EXISTS(
     SELECT 1 FROM question_set qs WHERE qs.id=p.question_set_id AND qs.student_published_at IS NOT NULL))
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
