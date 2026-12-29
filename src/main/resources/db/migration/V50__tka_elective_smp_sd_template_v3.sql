-- Template V3 TKA SMP, TKA SD, dan mata pelajaran pilihan umum TKA SMA (MIPA dan IPS).
-- Topiknya mengikuti kerangka asesmen Pusmendik: https://pusmendik.kemendikdasmen.go.id/tka/kerangka/
-- Kode subtes sama dengan nama sheet. SMP dan SD diberi akhiran karena aturan jumlah pilihannya berbeda dari SMA.
DO $$
DECLARE
    category_uuid UUID;
    exam RECORD;
    type_uuid UUID;
    template_uuid UUID;
    version_uuid UUID;
BEGIN
    SELECT id INTO STRICT category_uuid FROM exam_category WHERE code = 'SEKOLAH';

    CREATE TEMP TABLE tka_subject(exam_code TEXT, position INT, code TEXT, name TEXT) ON COMMIT DROP;
    INSERT INTO tka_subject VALUES
        ('TKA_SMP', 0, 'BAHASA_INDONESIA_SMP', 'Bahasa Indonesia'),
        ('TKA_SMP', 1, 'MATEMATIKA_SMP', 'Matematika'),
        ('TKA_SD', 0, 'BAHASA_INDONESIA_SD', 'Bahasa Indonesia'),
        ('TKA_SD', 1, 'MATEMATIKA_SD', 'Matematika'),
        ('TKA_SMA_MIPA', 0, 'MATEMATIKA_LANJUT', 'Matematika Tingkat Lanjut'),
        ('TKA_SMA_MIPA', 1, 'FISIKA', 'Fisika'),
        ('TKA_SMA_MIPA', 2, 'KIMIA', 'Kimia'),
        ('TKA_SMA_MIPA', 3, 'BIOLOGI', 'Biologi'),
        ('TKA_SMA_IPS', 0, 'EKONOMI', 'Ekonomi'),
        ('TKA_SMA_IPS', 1, 'GEOGRAFI', 'Geografi'),
        ('TKA_SMA_IPS', 2, 'SOSIOLOGI', 'Sosiologi'),
        ('TKA_SMA_IPS', 3, 'SEJARAH', 'Sejarah'),
        ('TKA_SMA_IPS', 4, 'ANTROPOLOGI', 'Antropologi'),
        ('TKA_SMA_IPS', 5, 'PPKN', 'PPKn');

    CREATE TEMP TABLE tka_topic(subtest_code TEXT, code TEXT, name TEXT) ON COMMIT DROP;
    INSERT INTO tka_topic VALUES
        ('BAHASA_INDONESIA_SMP', 'BIN_PEMAHAMAN_TEKSTUAL', 'Pemahaman Tekstual'),
        ('BAHASA_INDONESIA_SMP', 'BIN_PEMAHAMAN_INFERENSIAL', 'Pemahaman Inferensial'),
        ('BAHASA_INDONESIA_SMP', 'BIN_EVALUASI_APRESIASI', 'Evaluasi dan Apresiasi'),
        ('MATEMATIKA_SMP', 'MAT_BILANGAN_REAL', 'Bilangan Real'),
        ('MATEMATIKA_SMP', 'MAT_PERSAMAAN_PERTIDAKSAMAAN', 'Persamaan dan Pertidaksamaan Linear'),
        ('MATEMATIKA_SMP', 'MAT_BENTUK_ALJABAR', 'Bentuk Aljabar'),
        ('MATEMATIKA_SMP', 'MAT_FUNGSI', 'Fungsi'),
        ('MATEMATIKA_SMP', 'MAT_BARISAN_DERET', 'Barisan dan Deret'),
        ('MATEMATIKA_SMP', 'MAT_OBJEK_GEOMETRI', 'Objek Geometri'),
        ('MATEMATIKA_SMP', 'MAT_TRANSFORMASI_GEOMETRI', 'Transformasi Geometri'),
        ('MATEMATIKA_SMP', 'MAT_PENGUKURAN', 'Pengukuran'),
        ('MATEMATIKA_SMP', 'MAT_DATA', 'Data'),
        ('MATEMATIKA_SMP', 'MAT_PELUANG', 'Peluang'),
        ('BAHASA_INDONESIA_SD', 'BIN_PEMAHAMAN_TEKSTUAL', 'Pemahaman Tekstual'),
        ('BAHASA_INDONESIA_SD', 'BIN_PEMAHAMAN_INFERENSIAL', 'Pemahaman Inferensial'),
        ('BAHASA_INDONESIA_SD', 'BIN_EVALUASI_APRESIASI', 'Evaluasi dan Apresiasi'),
        ('MATEMATIKA_SD', 'MAT_BILANGAN_RASIONAL', 'Bilangan Rasional'),
        ('MATEMATIKA_SD', 'MAT_OBJEK_GEOMETRI', 'Objek Geometri'),
        ('MATEMATIKA_SD', 'MAT_PENGUKURAN', 'Pengukuran'),
        ('MATEMATIKA_SD', 'MAT_PENYAJIAN_DATA', 'Penyajian dan Penggunaan Data'),
        ('MATEMATIKA_LANJUT', 'MTL_MATRIKS', 'Matriks'),
        ('MATEMATIKA_LANJUT', 'MTL_POLINOMIAL', 'Polinomial'),
        ('MATEMATIKA_LANJUT', 'MTL_FUNGSI', 'Fungsi'),
        ('MATEMATIKA_LANJUT', 'MTL_VEKTOR', 'Vektor'),
        ('MATEMATIKA_LANJUT', 'MTL_LINGKARAN', 'Lingkaran'),
        ('MATEMATIKA_LANJUT', 'MTL_TRANSFORMASI_GEOMETRI', 'Transformasi Geometri'),
        ('MATEMATIKA_LANJUT', 'MTL_LIMIT', 'Limit'),
        ('FISIKA', 'FIS_KINEMATIKA', 'Kinematika'),
        ('FISIKA', 'FIS_DINAMIKA', 'Dinamika'),
        ('FISIKA', 'FIS_FLUIDA', 'Fluida'),
        ('FISIKA', 'FIS_GELOMBANG', 'Gelombang'),
        ('FISIKA', 'FIS_KALOR_TERMODINAMIKA', 'Kalor dan Termodinamika'),
        ('FISIKA', 'FIS_KELISTRIKAN', 'Kelistrikan'),
        ('KIMIA', 'KIM_DASAR', 'Kimia Dasar'),
        ('KIMIA', 'KIM_ANALITIK', 'Kimia Analitik'),
        ('KIMIA', 'KIM_FISIK', 'Kimia Fisik'),
        ('KIMIA', 'KIM_ORGANIK', 'Kimia Organik'),
        ('BIOLOGI', 'BIO_KEANEKARAGAMAN', 'Klasifikasi dan Keanekaragaman Makhluk Hidup'),
        ('BIOLOGI', 'BIO_BAKTERI', 'Bakteri'),
        ('BIOLOGI', 'BIO_EKOSISTEM', 'Ekosistem'),
        ('BIOLOGI', 'BIO_METABOLISME_SEL', 'Metabolisme Sel'),
        ('BIOLOGI', 'BIO_TRANSPORT_PERTUKARAN_ZAT', 'Transport dan Pertukaran Zat pada Manusia'),
        ('BIOLOGI', 'BIO_SISTEM_IMUN', 'Sistem Imun'),
        ('BIOLOGI', 'BIO_SISTEM_KOORDINASI', 'Sistem Koordinasi'),
        ('BIOLOGI', 'BIO_SISTEM_REPRODUKSI', 'Sistem Reproduksi'),
        ('EKONOMI', 'EKO_KONSEP_DASAR', 'Konsep Dasar Ilmu Ekonomi'),
        ('EKONOMI', 'EKO_MIKRO_MAKRO', 'Ekonomi Mikro dan Makro'),
        ('EKONOMI', 'EKO_INTERNASIONAL', 'Ekonomi Internasional'),
        ('EKONOMI', 'EKO_AKUNTANSI', 'Akuntansi Keuangan Dasar'),
        ('GEOGRAFI', 'GEO_WILAYAH', 'Wilayah Tempat Tinggal dan Lingkungan Sekitar'),
        ('GEOGRAFI', 'GEO_PROSES_LINGKUNGAN', 'Proses yang Memengaruhi Lingkungan Fisik dan Sosial'),
        ('GEOGRAFI', 'GEO_INTERAKSI', 'Interaksi Gejala Fisik Alam dan Manusia'),
        ('GEOGRAFI', 'GEO_BENCANA', 'Mitigasi dan Adaptasi Bencana Alam'),
        ('GEOGRAFI', 'GEO_FENOMENA', 'Fenomena Geografi dalam Kehidupan Sehari-hari'),
        ('SOSIOLOGI', 'SOS_ILMU', 'Sosiologi sebagai Ilmu'),
        ('SOSIOLOGI', 'SOS_HUBUNGAN_GEJALA', 'Hubungan dan Gejala Sosial'),
        ('SOSIOLOGI', 'SOS_PENELITIAN', 'Penelitian Sosial'),
        ('SOSIOLOGI', 'SOS_KELOMPOK_KONFLIK', 'Kelompok Sosial, Kesetaraan, dan Konflik Sosial'),
        ('SOSIOLOGI', 'SOS_PERUBAHAN_GLOBALISASI', 'Perubahan Sosial dan Globalisasi'),
        ('SEJARAH', 'SEJ_PENGANTAR', 'Pengantar Ilmu Sejarah'),
        ('SEJARAH', 'SEJ_HINDU_BUDDHA_ISLAM', 'Periode Kerajaan Hindu-Buddha dan Islam'),
        ('SEJARAH', 'SEJ_PERLAWANAN_EROPA', 'Perlawanan terhadap Bangsa Eropa'),
        ('SEJARAH', 'SEJ_PERGERAKAN_PROKLAMASI', 'Pergerakan Nasional sampai Proklamasi Kemerdekaan'),
        ('SEJARAH', 'SEJ_REVOLUSI_TERPIMPIN', 'Revolusi Kemerdekaan sampai Demokrasi Terpimpin'),
        ('SEJARAH', 'SEJ_ORDE_BARU_REFORMASI', 'Orde Baru sampai Reformasi'),
        ('ANTROPOLOGI', 'ANT_PENGANTAR', 'Pengantar dan Ruang Lingkup Antropologi'),
        ('ANTROPOLOGI', 'ANT_ETNOGRAFI', 'Etnografi'),
        ('ANTROPOLOGI', 'ANT_MULTIKULTURAL', 'Masyarakat Multikultural'),
        ('ANTROPOLOGI', 'ANT_PERUBAHAN_SOSIAL_BUDAYA', 'Perubahan Sosial Budaya'),
        ('ANTROPOLOGI', 'ANT_SOSIAL_BUDAYA', 'Antropologi Sosial dan Antropologi Budaya'),
        ('ANTROPOLOGI', 'ANT_KEARIFAN_LOKAL', 'Kearifan Lokal dan Tradisi Lisan'),
        ('PPKN', 'PPK_PANCASILA', 'Pancasila'),
        ('PPKN', 'PPK_UUD_1945', 'Undang-Undang Dasar 1945'),
        ('PPKN', 'PPK_BHINNEKA_TUNGGAL_IKA', 'Bhinneka Tunggal Ika'),
        ('PPKN', 'PPK_NKRI', 'Negara Kesatuan Republik Indonesia');

    FOR exam IN
        SELECT * FROM (VALUES
            ('TKA_SMP', 'TKA SMP', 'tka-smp'),
            ('TKA_SD', 'TKA SD', 'tka-sd'),
            ('TKA_SMA_MIPA', 'TKA SMA Pilihan MIPA', 'tka-sma-mipa'),
            ('TKA_SMA_IPS', 'TKA SMA Pilihan IPS', 'tka-sma-ips')
        ) d(code, name, slug)
    LOOP
        INSERT INTO exam_type(id, category_id, code, name, active)
        VALUES (md5('pastisiap:product:exam-type:SEKOLAH:' || exam.code)::uuid, category_uuid, exam.code, exam.name, true)
        ON CONFLICT (category_id, code) DO UPDATE SET name = EXCLUDED.name, active = true;
        SELECT id INTO STRICT type_uuid FROM exam_type WHERE category_id = category_uuid AND code = exam.code;

        INSERT INTO subtest(id, exam_type_id, code, name, active)
        SELECT md5('pastisiap:product:subtest:SEKOLAH:' || exam.code || ':' || d.code)::uuid, type_uuid, d.code, d.name, true
        FROM tka_subject d
        WHERE d.exam_code = exam.code
        ON CONFLICT (exam_type_id, code) DO UPDATE SET name = EXCLUDED.name, active = true;

        INSERT INTO topic(id, subtest_id, name, code)
        SELECT md5('pastisiap:product:topic:SEKOLAH:' || exam.code || ':' || t.code)::uuid, s.id, t.name, t.code
        FROM tka_topic t
        JOIN tka_subject d ON d.code = t.subtest_code AND d.exam_code = exam.code
        JOIN subtest s ON s.exam_type_id = type_uuid AND s.code = d.code
        ON CONFLICT DO NOTHING;

        INSERT INTO workbook_template(id, exam_type_id, code)
        VALUES (md5('pastisiap:' || exam.slug || ':template')::uuid, type_uuid, 'STANDARD')
        ON CONFLICT (exam_type_id, code) DO NOTHING;
        SELECT id INTO STRICT template_uuid FROM workbook_template WHERE exam_type_id = type_uuid AND code = 'STANDARD';

        version_uuid := md5('pastisiap:' || exam.slug || ':template:v3')::uuid;
        INSERT INTO workbook_template_version(id, template_id, version, status, headers, schema_version, metadata)
        SELECT version_uuid, template_uuid, coalesce(max(version), 0) + 1, 'DRAFT',
            '["No","Cek Otomatis","Topik","Tipe Soal","Kode Bacaan","Soal","Gambar Soal","Pilihan A","Pilihan B","Pilihan C","Pilihan D","Pilihan E","Kunci","Pembahasan","Gambar Pembahasan","Kesulitan"]'::jsonb,
            3, jsonb_build_object('format', exam.code)
        FROM workbook_template_version
        WHERE template_id = template_uuid;

        INSERT INTO workbook_template_sheet(version_id, position, sheet_name, subtest_id)
        SELECT version_uuid, d.position, d.code, s.id
        FROM tka_subject d
        JOIN subtest s ON s.exam_type_id = type_uuid AND s.code = d.code
        WHERE d.exam_code = exam.code;

        UPDATE workbook_template_version SET status = 'PUBLISHED' WHERE id = version_uuid;
    END LOOP;
END; $$;
