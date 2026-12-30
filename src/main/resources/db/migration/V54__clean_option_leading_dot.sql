-- Impor lama menyisakan tanda penomoran di awal pilihan, misalnya ". 15". Hanya pola titik lalu spasi yang dibuang,
-- jadi ".5" dan "..." tidak berubah. Trigger dimatikan sebentar karena pilihan pada soal terbit terkunci.
-- Isi dan kuncinya tetap sama, jadi hasil siswa yang sudah ada tidak terpengaruh.
ALTER TABLE question_option DISABLE TRIGGER question_option_immutable_guard;

UPDATE question_option
SET content = jsonb_set(content, '{text}', to_jsonb(regexp_replace(content->>'text', '^\s*\.\s+', '')))
WHERE content->>'text' ~ '^\s*\.\s+\S';

ALTER TABLE question_option ENABLE TRIGGER question_option_immutable_guard;
