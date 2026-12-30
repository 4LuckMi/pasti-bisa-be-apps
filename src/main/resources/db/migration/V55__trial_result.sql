-- Skor "Coba 5 soal" yang dikirim browser setelah siswa mendaftar. Satu hasil per akun, hanya untuk ditampilkan.
-- Tidak dipakai untuk poin, peringkat, riwayat, assessment, atau kuota.
CREATE TABLE trial_result (
    user_id UUID PRIMARY KEY REFERENCES app_user(id) ON DELETE CASCADE,
    category VARCHAR(16) NOT NULL CHECK (category IN ('UTBK', 'CPNS', 'KEDINASAN', 'SEKOLAH')),
    completed_at TIMESTAMPTZ NOT NULL,
    items JSONB NOT NULL CHECK (jsonb_typeof(items) = 'array' AND jsonb_array_length(items) = 5),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
