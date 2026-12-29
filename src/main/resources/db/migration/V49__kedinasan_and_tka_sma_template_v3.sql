-- Template V3 Kedinasan SKD. Kolom dan aturannya sama dengan CPNS SKD.
-- Bahasa Inggris tidak ikut karena bukan materi SKD. Subtesnya tetap ada.
DO $$
DECLARE
    type_uuid UUID;
    template_uuid UUID;
    version_uuid UUID := md5('pastisiap:kedinasan-skd:template:v3')::uuid;
BEGIN
    SELECT e.id INTO STRICT type_uuid
    FROM exam_type e
    JOIN exam_category c ON c.id = e.category_id
    WHERE c.code = 'KEDINASAN' AND e.code = 'SKD';

    INSERT INTO topic(id, subtest_id, name, code)
    SELECT md5('pastisiap:product:topic:KEDINASAN:SKD:' || d.code)::uuid, s.id, d.name, d.code
    FROM (VALUES
        ('TWK', 'TWK_NASIONALISME', 'Nasionalisme'),
        ('TWK', 'TWK_INTEGRITAS', 'Integritas'),
        ('TWK', 'TWK_BELA_NEGARA', 'Bela Negara'),
        ('TWK', 'TWK_PILAR_NEGARA', 'Pilar Negara'),
        ('TWK', 'TWK_BAHASA_INDONESIA', 'Bahasa Indonesia'),
        ('TIU', 'TIU_ANALOGI', 'Analogi'),
        ('TIU', 'TIU_SILOGISME', 'Silogisme'),
        ('TIU', 'TIU_ANALITIS', 'Analitis'),
        ('TIU', 'TIU_BERHITUNG', 'Berhitung'),
        ('TIU', 'TIU_DERET_ANGKA', 'Deret Angka'),
        ('TIU', 'TIU_PERBANDINGAN_KUANTITATIF', 'Perbandingan Kuantitatif'),
        ('TIU', 'TIU_SOAL_CERITA', 'Soal Cerita'),
        ('TIU', 'TIU_ANALOGI_GAMBAR', 'Analogi Gambar'),
        ('TIU', 'TIU_KETIDAKSAMAAN_GAMBAR', 'Ketidaksamaan Gambar'),
        ('TIU', 'TIU_SERIAL_GAMBAR', 'Serial Gambar'),
        ('TKP', 'TKP_PELAYANAN_PUBLIK', 'Pelayanan Publik'),
        ('TKP', 'TKP_JEJARING_KERJA', 'Jejaring Kerja'),
        ('TKP', 'TKP_SOSIAL_BUDAYA', 'Sosial Budaya'),
        ('TKP', 'TKP_TIK', 'Teknologi Informasi dan Komunikasi'),
        ('TKP', 'TKP_PROFESIONALISME', 'Profesionalisme'),
        ('TKP', 'TKP_ANTI_RADIKALISME', 'Anti Radikalisme')
    ) d(subtest_code, code, name)
    JOIN subtest s ON s.exam_type_id = type_uuid AND s.code = d.subtest_code
    ON CONFLICT DO NOTHING;

    INSERT INTO workbook_template(id, exam_type_id, code)
    VALUES (md5('pastisiap:kedinasan-skd:template')::uuid, type_uuid, 'STANDARD')
    ON CONFLICT (exam_type_id, code) DO NOTHING;
    SELECT id INTO STRICT template_uuid FROM workbook_template WHERE exam_type_id = type_uuid AND code = 'STANDARD';

    INSERT INTO workbook_template_version(id, template_id, version, status, headers, schema_version, metadata)
    SELECT version_uuid, template_uuid, coalesce(max(version), 0) + 1, 'DRAFT',
        '["No","Cek Otomatis","Topik","Kode Bacaan","Soal","Gambar Soal","Pilihan A","Pilihan B","Pilihan C","Pilihan D","Pilihan E","Kunci","Pembahasan","Gambar Pembahasan","Kesulitan"]'::jsonb,
        3, jsonb_build_object('format', 'KEDINASAN_SKD')
    FROM workbook_template_version
    WHERE template_id = template_uuid;

    INSERT INTO workbook_template_sheet(version_id, position, sheet_name, subtest_id)
    SELECT version_uuid, d.position, d.code, s.id
    FROM (VALUES (0, 'TWK'), (1, 'TIU'), (2, 'TKP')) d(position, code)
    JOIN subtest s ON s.exam_type_id = type_uuid AND s.code = d.code;

    UPDATE workbook_template_version SET status = 'PUBLISHED' WHERE id = version_uuid;
END; $$;

-- Template V3 TKA SMA mata pelajaran wajib. Topiknya mengikuti kerangka asesmen Pusmendik:
-- https://pusmendik.kemendikdasmen.go.id/tka/kerangka/sma/
DO $$
DECLARE
    category_uuid UUID;
    type_uuid UUID;
    template_uuid UUID;
    version_uuid UUID := md5('pastisiap:tka-sma:template:v3')::uuid;
BEGIN
    UPDATE exam_category SET name = 'TKA' WHERE code = 'SEKOLAH' RETURNING id INTO STRICT category_uuid;

    INSERT INTO exam_type(id, category_id, code, name, active)
    VALUES (md5('pastisiap:product:exam-type:SEKOLAH:TKA_SMA')::uuid, category_uuid, 'TKA_SMA', 'TKA SMA', true)
    ON CONFLICT (category_id, code) DO UPDATE SET name = EXCLUDED.name, active = true;
    SELECT id INTO STRICT type_uuid FROM exam_type WHERE category_id = category_uuid AND code = 'TKA_SMA';

    INSERT INTO subtest(id, exam_type_id, code, name, active)
    SELECT md5('pastisiap:product:subtest:SEKOLAH:TKA_SMA:' || d.code)::uuid, type_uuid, d.code, d.name, true
    FROM (VALUES
        ('BAHASA_INDONESIA', 'Bahasa Indonesia'),
        ('MATEMATIKA', 'Matematika'),
        ('BAHASA_INGGRIS', 'Bahasa Inggris')
    ) d(code, name)
    ON CONFLICT (exam_type_id, code) DO UPDATE SET name = EXCLUDED.name, active = true;

    INSERT INTO topic(id, subtest_id, name, code)
    SELECT md5('pastisiap:product:topic:SEKOLAH:TKA_SMA:' || d.code)::uuid, s.id, d.name, d.code
    FROM (VALUES
        ('BAHASA_INDONESIA', 'BIN_PEMAHAMAN_TEKSTUAL', 'Pemahaman Tekstual'),
        ('BAHASA_INDONESIA', 'BIN_PEMAHAMAN_INFERENSIAL', 'Pemahaman Inferensial'),
        ('BAHASA_INDONESIA', 'BIN_EVALUASI_APRESIASI', 'Evaluasi dan Apresiasi'),
        ('MATEMATIKA', 'MAT_BILANGAN_REAL', 'Bilangan Real'),
        ('MATEMATIKA', 'MAT_PERSAMAAN_PERTIDAKSAMAAN', 'Persamaan dan Pertidaksamaan Linear'),
        ('MATEMATIKA', 'MAT_FUNGSI', 'Fungsi'),
        ('MATEMATIKA', 'MAT_BARISAN_DERET', 'Barisan dan Deret'),
        ('MATEMATIKA', 'MAT_OBJEK_GEOMETRI', 'Objek Geometri'),
        ('MATEMATIKA', 'MAT_TRANSFORMASI_GEOMETRI', 'Transformasi Geometri'),
        ('MATEMATIKA', 'MAT_PENGUKURAN', 'Pengukuran'),
        ('MATEMATIKA', 'MAT_TRIGONOMETRI', 'Perbandingan Trigonometri'),
        ('MATEMATIKA', 'MAT_DATA', 'Data'),
        ('MATEMATIKA', 'MAT_PELUANG', 'Peluang'),
        ('BAHASA_INGGRIS', 'BIG_PEMAHAMAN_TEKSTUAL', 'Pemahaman Tekstual'),
        ('BAHASA_INGGRIS', 'BIG_PEMAHAMAN_INFERENSIAL', 'Pemahaman Inferensial'),
        ('BAHASA_INGGRIS', 'BIG_EVALUASI_APRESIASI', 'Evaluasi dan Apresiasi')
    ) d(subtest_code, code, name)
    JOIN subtest s ON s.exam_type_id = type_uuid AND s.code = d.subtest_code
    ON CONFLICT DO NOTHING;

    INSERT INTO workbook_template(id, exam_type_id, code)
    VALUES (md5('pastisiap:tka-sma:template')::uuid, type_uuid, 'STANDARD')
    ON CONFLICT (exam_type_id, code) DO NOTHING;
    SELECT id INTO STRICT template_uuid FROM workbook_template WHERE exam_type_id = type_uuid AND code = 'STANDARD';

    INSERT INTO workbook_template_version(id, template_id, version, status, headers, schema_version, metadata)
    SELECT version_uuid, template_uuid, coalesce(max(version), 0) + 1, 'DRAFT',
        '["No","Cek Otomatis","Topik","Tipe Soal","Kode Bacaan","Soal","Gambar Soal","Pilihan A","Pilihan B","Pilihan C","Pilihan D","Pilihan E","Kunci","Pembahasan","Gambar Pembahasan","Kesulitan"]'::jsonb,
        3, jsonb_build_object('format', 'TKA_SMA')
    FROM workbook_template_version
    WHERE template_id = template_uuid;

    INSERT INTO workbook_template_sheet(version_id, position, sheet_name, subtest_id)
    SELECT version_uuid, d.position, d.code, s.id
    FROM (VALUES (0, 'BAHASA_INDONESIA'), (1, 'MATEMATIKA'), (2, 'BAHASA_INGGRIS')) d(position, code)
    JOIN subtest s ON s.exam_type_id = type_uuid AND s.code = d.code;

    UPDATE workbook_template_version SET status = 'PUBLISHED' WHERE id = version_uuid;

    -- Digantikan TKA SMA. Kalau sudah pernah dipakai, tetap aktif supaya sumber dan soalnya masih bisa dikelola.
    UPDATE exam_type e SET active = false
    WHERE e.category_id = category_uuid AND e.code = 'SMA_XII'
      AND NOT EXISTS (SELECT 1 FROM question_set q WHERE q.exam_type_id = e.id)
      AND NOT EXISTS (SELECT 1 FROM blueprint b WHERE b.exam_type_id = e.id)
      AND NOT EXISTS (SELECT 1 FROM question q JOIN subtest s ON s.id = q.subtest_id WHERE s.exam_type_id = e.id);
END; $$;
