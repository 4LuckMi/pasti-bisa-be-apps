-- Batas soal per sesi latihan campuran, diatur admin per jenis ujian. Tanpa baris berarti 50.
CREATE TABLE practice_exam_limit (
    exam_type_id UUID PRIMARY KEY REFERENCES exam_type(id),
    max_question_count INTEGER NOT NULL CHECK (max_question_count BETWEEN 10 AND 50),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID REFERENCES app_user(id)
);
