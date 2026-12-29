-- Pemetaan jumlah soal per sesi latihan, diatur admin per subtes.
-- Subtes tanpa baris berarti tidak ikut. Sumber tanpa satu baris pun memakai bagi rata, maksimal 50 soal.
CREATE TABLE question_set_practice_section (
    question_set_id UUID NOT NULL REFERENCES question_set(id) ON DELETE CASCADE,
    subtest_id UUID NOT NULL REFERENCES subtest(id),
    question_count INTEGER NOT NULL CHECK (question_count BETWEEN 1 AND 50),
    PRIMARY KEY (question_set_id, subtest_id)
);

-- Urutan subtes mengikuti template soal terbit yang terbaru.
CREATE FUNCTION subtest_template_position(subtest_uuid UUID) RETURNS INTEGER LANGUAGE sql STABLE AS $$
    SELECT coalesce((
        SELECT ws.position
        FROM workbook_template_sheet ws
        JOIN workbook_template_version wv ON wv.id = ws.version_id AND wv.status = 'PUBLISHED'
        JOIN workbook_template wt ON wt.id = wv.template_id
        JOIN subtest s ON s.id = ws.subtest_id AND s.exam_type_id = wt.exam_type_id
        WHERE ws.subtest_id = subtest_uuid
        ORDER BY wv.version DESC, wt.id
        LIMIT 1), 2147483647);
$$;

-- available: stok soal yang disetujui. session_count: jumlah terbanyak dalam satu sesi latihan.
CREATE VIEW practice_source_section AS
WITH stock AS MATERIALIZED (
    SELECT p.question_set_id, p.subtest_id, count(*)::int AS available
    FROM distributable_question_pool p
    WHERE question_usage_allowed(p.question_id, 'PRACTICE')
    GROUP BY p.question_set_id, p.subtest_id
), dealt AS (
    SELECT s.question_set_id, s.subtest_id,
           row_number() OVER (PARTITION BY s.question_set_id
                              ORDER BY turn, subtest_template_position(t.id), t.code, t.id) AS place
    FROM stock s
    JOIN subtest t ON t.id = s.subtest_id
    CROSS JOIN LATERAL generate_series(1, least(s.available, 50)) AS turn
), even AS (
    SELECT question_set_id, subtest_id, count(*)::int AS question_count
    FROM dealt
    WHERE place <= 50
    GROUP BY question_set_id, subtest_id
)
SELECT s.question_set_id, s.subtest_id, s.available,
       least(s.available, CASE
           WHEN EXISTS (SELECT 1 FROM question_set_practice_section c WHERE c.question_set_id = s.question_set_id)
               THEN coalesce(m.question_count, 0)
           ELSE coalesce(e.question_count, 0)
       END) AS session_count
FROM stock s
LEFT JOIN even e ON e.question_set_id = s.question_set_id AND e.subtest_id = s.subtest_id
LEFT JOIN question_set_practice_section m ON m.question_set_id = s.question_set_id AND m.subtest_id = s.subtest_id;
