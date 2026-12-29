-- Product taxonomy must exist in every environment, independent of demo fixtures.
DO $$
DECLARE
    category_uuid UUID;
    type_uuid UUID;
BEGIN
    INSERT INTO exam_category(id,code,name,active)
    VALUES(md5('pastisiap:product:category:UTBK')::uuid,'UTBK','UTBK',true)
    ON CONFLICT(code) DO UPDATE SET name=EXCLUDED.name,active=true;
    SELECT id INTO category_uuid FROM exam_category WHERE code='UTBK';
    INSERT INTO exam_type(id,category_id,code,name,active)
    VALUES(md5('pastisiap:product:exam-type:UTBK:SNBT')::uuid,category_uuid,'SNBT','UTBK-SNBT (7 Subtes)',true)
    ON CONFLICT(category_id,code) DO UPDATE SET name=EXCLUDED.name,active=true;
    SELECT id INTO type_uuid FROM exam_type WHERE category_id=category_uuid AND code='SNBT';
    INSERT INTO subtest(id,exam_type_id,code,name,active)
    SELECT md5('pastisiap:product:subtest:UTBK:SNBT:'||code)::uuid,type_uuid,code,name,true
    FROM (VALUES
        ('PU','Penalaran Umum'),
        ('PPU','Pengetahuan dan Pemahaman Umum'),
        ('PBM','Pemahaman Bacaan dan Menulis'),
        ('PK','Pengetahuan Kuantitatif'),
        ('LBI','Literasi dalam Bahasa Indonesia'),
        ('LBE','Literasi dalam Bahasa Inggris'),
        ('PM','Penalaran Matematika')
    ) definitions(code,name)
    ON CONFLICT(exam_type_id,code) DO UPDATE SET name=EXCLUDED.name,active=true;

    INSERT INTO exam_category(id,code,name,active)
    VALUES(md5('pastisiap:product:category:CPNS')::uuid,'CPNS','CPNS',true)
    ON CONFLICT(code) DO UPDATE SET name=EXCLUDED.name,active=true;
    SELECT id INTO category_uuid FROM exam_category WHERE code='CPNS';
    INSERT INTO exam_type(id,category_id,code,name,active)
    VALUES(md5('pastisiap:product:exam-type:CPNS:SKD')::uuid,category_uuid,'SKD','Seleksi Kompetensi Dasar CPNS',true)
    ON CONFLICT(category_id,code) DO UPDATE SET name=EXCLUDED.name,active=true;
    SELECT id INTO type_uuid FROM exam_type WHERE category_id=category_uuid AND code='SKD';
    INSERT INTO subtest(id,exam_type_id,code,name,active)
    SELECT md5('pastisiap:product:subtest:CPNS:SKD:'||code)::uuid,type_uuid,code,name,true
    FROM (VALUES
        ('TWK','Tes Wawasan Kebangsaan'),
        ('TIU','Tes Intelegensia Umum'),
        ('TKP','Tes Karakteristik Pribadi')
    ) definitions(code,name)
    ON CONFLICT(exam_type_id,code) DO UPDATE SET name=EXCLUDED.name,active=true;

    INSERT INTO exam_category(id,code,name,active)
    VALUES(md5('pastisiap:product:category:KEDINASAN')::uuid,'KEDINASAN','Kedinasan',true)
    ON CONFLICT(code) DO UPDATE SET name=EXCLUDED.name,active=true;
    SELECT id INTO category_uuid FROM exam_category WHERE code='KEDINASAN';
    INSERT INTO exam_type(id,category_id,code,name,active)
    VALUES(md5('pastisiap:product:exam-type:KEDINASAN:SKD')::uuid,category_uuid,'SKD','Seleksi Kompetensi Dasar Kedinasan',true)
    ON CONFLICT(category_id,code) DO UPDATE SET name=EXCLUDED.name,active=true;
    SELECT id INTO type_uuid FROM exam_type WHERE category_id=category_uuid AND code='SKD';
    INSERT INTO subtest(id,exam_type_id,code,name,active)
    SELECT md5('pastisiap:product:subtest:KEDINASAN:SKD:'||code)::uuid,type_uuid,code,name,true
    FROM (VALUES
        ('TWK','Tes Wawasan Kebangsaan'),
        ('TIU','Tes Intelegensia Umum'),
        ('TKP','Tes Karakteristik Pribadi'),
        ('BING','Bahasa Inggris')
    ) definitions(code,name)
    ON CONFLICT(exam_type_id,code) DO UPDATE SET name=EXCLUDED.name,active=true;

    INSERT INTO exam_category(id,code,name,active)
    VALUES(md5('pastisiap:product:category:SEKOLAH')::uuid,'SEKOLAH','Sekolah',true)
    ON CONFLICT(code) DO UPDATE SET name=EXCLUDED.name,active=true;
    SELECT id INTO category_uuid FROM exam_category WHERE code='SEKOLAH';
    INSERT INTO exam_type(id,category_id,code,name,active)
    VALUES(md5('pastisiap:product:exam-type:SEKOLAH:SMA_XII')::uuid,category_uuid,'SMA_XII','SMA Kelas XII',true)
    ON CONFLICT(category_id,code) DO UPDATE SET name=EXCLUDED.name,active=true;
    SELECT id INTO type_uuid FROM exam_type WHERE category_id=category_uuid AND code='SMA_XII';
    INSERT INTO subtest(id,exam_type_id,code,name,active)
    VALUES(md5('pastisiap:product:subtest:SEKOLAH:SMA_XII:MATEMATIKA')::uuid,type_uuid,'MATEMATIKA','Matematika',true)
    ON CONFLICT(exam_type_id,code) DO UPDATE SET name=EXCLUDED.name,active=true;
END; $$;
