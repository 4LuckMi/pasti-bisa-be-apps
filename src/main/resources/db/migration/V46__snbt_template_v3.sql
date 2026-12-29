-- Kunci Benar/Salah dibaca dari answer_key. Soal yang diunggah lewat template V2 tidak menyalinnya
-- ke correct_key, sehingga jawaban yang benar dinilai salah.
CREATE OR REPLACE FUNCTION answer_matches_key(item_uuid UUID) RETURNS boolean LANGUAGE sql STABLE AS $$
 SELECT CASE
  WHEN v.answer_type IN ('SINGLE_CHOICE', 'MULTIPLE_CHOICE', 'MULTIPLE_CHOICE_EXACT') THEN
   EXISTS (SELECT 1 FROM answer_selection WHERE attempt_item_id = item_uuid)
   AND NOT EXISTS (
      SELECT o.id FROM question_option o WHERE o.question_version_id = i.question_version_id AND o.correct_key
      EXCEPT
      SELECT option_id FROM answer_selection WHERE attempt_item_id = item_uuid
   )
   AND NOT EXISTS (
      SELECT 1 FROM answer_selection s
      JOIN question_option o ON o.id = s.option_id
      WHERE s.attempt_item_id = item_uuid AND NOT o.correct_key
   )
  WHEN v.answer_type = 'TRUE_FALSE_MATRIX' THEN
   a.response_payload IS NOT NULL
   AND NOT EXISTS (
      SELECT 1 FROM question_option o
      WHERE o.question_version_id = i.question_version_id
        AND (NOT a.response_payload ? o.option_code
          OR (a.response_payload ->> o.option_code)::boolean
             IS DISTINCT FROM coalesce((v.answer_key ->> o.option_code)::boolean, o.correct_key))
   )
   AND NOT EXISTS (
      SELECT 1 FROM jsonb_object_keys(a.response_payload) key
      WHERE NOT EXISTS (
         SELECT 1 FROM question_option o
         WHERE o.question_version_id = i.question_version_id AND o.option_code = key
      )
   )
  WHEN v.answer_type = 'NUMERIC_SHORT_ANSWER' THEN
   a.response_payload ? 'value'
   AND abs((a.response_payload ->> 'value')::numeric - (v.answer_key ->> 'value')::numeric)
       <= coalesce((v.answer_key ->> 'tolerance')::numeric, 0)
  ELSE false END
 FROM attempt_item i
 JOIN question_version v ON v.id = i.question_version_id
 LEFT JOIN answer a ON a.attempt_item_id = i.id
 WHERE i.id = item_uuid;
$$;

-- Template V3 SNBT: tujuh subtes dengan empat tipe soal yang dipilih per baris.
DO $$
DECLARE
    type_uuid UUID;
    template_uuid UUID;
    version_uuid UUID := md5('pastisiap:utbk-snbt:template:v3')::uuid;
BEGIN
    SELECT e.id INTO STRICT type_uuid
    FROM exam_type e
    JOIN exam_category c ON c.id = e.category_id
    WHERE c.code = 'UTBK' AND e.code = 'SNBT';

    INSERT INTO topic(id, subtest_id, name, code)
    SELECT md5('pastisiap:product:topic:UTBK:SNBT:' || d.code)::uuid, s.id, d.name, d.code
    FROM (VALUES
        ('PU', 'PU_PENALARAN_INDUKTIF', 'Penalaran Induktif'),
        ('PU', 'PU_PENALARAN_DEDUKTIF', 'Penalaran Deduktif'),
        ('PU', 'PU_PENALARAN_KUANTITATIF', 'Penalaran Kuantitatif'),
        ('PPU', 'PPU_MAKNA_KATA', 'Makna Kata'),
        ('PPU', 'PPU_ISI_BACAAN', 'Isi Bacaan'),
        ('PPU', 'PPU_HUBUNGAN_ANTARKALIMAT', 'Hubungan Antarkalimat'),
        ('PPU', 'PPU_PENGETAHUAN_UMUM', 'Pengetahuan Umum'),
        ('PBM', 'PBM_EJAAN', 'Ejaan'),
        ('PBM', 'PBM_BENTUK_KATA', 'Bentuk Kata'),
        ('PBM', 'PBM_KALIMAT_EFEKTIF', 'Kalimat Efektif'),
        ('PBM', 'PBM_KATA_HUBUNG', 'Kata Hubung'),
        ('PBM', 'PBM_KEPADUAN_PARAGRAF', 'Kepaduan Paragraf'),
        ('PK', 'PK_BILANGAN', 'Bilangan'),
        ('PK', 'PK_ALJABAR', 'Aljabar'),
        ('PK', 'PK_GEOMETRI', 'Geometri'),
        ('PK', 'PK_STATISTIKA_PELUANG', 'Statistika dan Peluang'),
        ('LBI', 'LBI_MENEMUKAN_INFORMASI', 'Menemukan Informasi'),
        ('LBI', 'LBI_MENAFSIRKAN_ISI', 'Menafsirkan Isi'),
        ('LBI', 'LBI_MENGEVALUASI', 'Mengevaluasi dan Merefleksi'),
        ('LBE', 'LBE_MENEMUKAN_INFORMASI', 'Menemukan Informasi'),
        ('LBE', 'LBE_MENAFSIRKAN_ISI', 'Menafsirkan Isi'),
        ('LBE', 'LBE_MENGEVALUASI', 'Mengevaluasi dan Merefleksi'),
        ('PM', 'PM_BILANGAN', 'Bilangan'),
        ('PM', 'PM_ALJABAR', 'Aljabar'),
        ('PM', 'PM_GEOMETRI_PENGUKURAN', 'Geometri dan Pengukuran'),
        ('PM', 'PM_DATA_KETIDAKPASTIAN', 'Data dan Ketidakpastian')
    ) d(subtest_code, code, name)
    JOIN subtest s ON s.exam_type_id = type_uuid AND s.code = d.subtest_code
    ON CONFLICT DO NOTHING;

    INSERT INTO workbook_template(id, exam_type_id, code)
    VALUES (md5('pastisiap:utbk-snbt:template')::uuid, type_uuid, 'STANDARD')
    ON CONFLICT (exam_type_id, code) DO NOTHING;
    SELECT id INTO STRICT template_uuid FROM workbook_template WHERE exam_type_id = type_uuid AND code = 'STANDARD';

    INSERT INTO workbook_template_version(id, template_id, version, status, headers, schema_version, metadata)
    SELECT version_uuid, template_uuid, coalesce(max(version), 0) + 1, 'DRAFT',
        '["No","Cek Otomatis","Topik","Tipe Soal","Kode Bacaan","Soal","Gambar Soal","Pilihan A","Pilihan B","Pilihan C","Pilihan D","Pilihan E","Kunci","Pembahasan","Gambar Pembahasan","Kesulitan"]'::jsonb,
        3, jsonb_build_object('format', 'UTBK_SNBT')
    FROM workbook_template_version
    WHERE template_id = template_uuid;

    INSERT INTO workbook_template_sheet(version_id, position, sheet_name, subtest_id)
    SELECT version_uuid, d.position, d.code, s.id
    FROM (VALUES (0, 'PU'), (1, 'PPU'), (2, 'PBM'), (3, 'PK'), (4, 'LBI'), (5, 'LBE'), (6, 'PM')) d(position, code)
    JOIN subtest s ON s.exam_type_id = type_uuid AND s.code = d.code;

    UPDATE workbook_template_version SET status = 'PUBLISHED' WHERE id = version_uuid;
END; $$;
