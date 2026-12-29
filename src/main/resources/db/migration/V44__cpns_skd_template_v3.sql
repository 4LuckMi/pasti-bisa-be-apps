-- Template V3: format Excel berbahasa Indonesia dengan pemeriksaan isi yang ketat.
ALTER TABLE workbook_template_version DROP CONSTRAINT workbook_template_version_schema_version_check;
ALTER TABLE workbook_template_version ADD CONSTRAINT workbook_template_version_schema_version_check
    CHECK (schema_version IN (1, 2, 3));

ALTER TABLE import_batch
    ADD COLUMN error_detail VARCHAR(500),
    ADD COLUMN submitted_release_id UUID REFERENCES question_set_release(id);

CREATE INDEX import_batch_submitted_release_idx ON import_batch(submitted_release_id)
    WHERE submitted_release_id IS NOT NULL;

DO $$
DECLARE
    type_uuid UUID;
    template_uuid UUID;
    version_uuid UUID := md5('pastisiap:cpns-skd:template:v3')::uuid;
BEGIN
    SELECT e.id INTO STRICT type_uuid
    FROM exam_type e
    JOIN exam_category c ON c.id = e.category_id
    WHERE c.code = 'CPNS' AND e.code = 'SKD';

    INSERT INTO topic(id, subtest_id, name, code)
    SELECT md5('pastisiap:product:topic:CPNS:SKD:' || d.code)::uuid, s.id, d.name, d.code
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
    VALUES (md5('pastisiap:cpns-skd:template')::uuid, type_uuid, 'STANDARD')
    ON CONFLICT (exam_type_id, code) DO NOTHING;
    SELECT id INTO STRICT template_uuid FROM workbook_template WHERE exam_type_id = type_uuid AND code = 'STANDARD';

    INSERT INTO workbook_template_version(id, template_id, version, status, headers, schema_version, metadata)
    SELECT version_uuid, template_uuid, coalesce(max(version), 0) + 1, 'DRAFT',
        '["No","Cek Otomatis","Topik","Kode Bacaan","Soal","Gambar Soal","Pilihan A","Pilihan B","Pilihan C","Pilihan D","Pilihan E","Kunci","Pembahasan","Gambar Pembahasan","Kesulitan"]'::jsonb,
        3, jsonb_build_object('format', 'CPNS_SKD')
    FROM workbook_template_version
    WHERE template_id = template_uuid;

    INSERT INTO workbook_template_sheet(version_id, position, sheet_name, subtest_id)
    SELECT version_uuid, d.position, d.code, s.id
    FROM (VALUES (0, 'TWK'), (1, 'TIU'), (2, 'TKP')) d(position, code)
    JOIN subtest s ON s.exam_type_id = type_uuid AND s.code = d.code;

    UPDATE workbook_template_version SET status = 'PUBLISHED' WHERE id = version_uuid;
END; $$;
