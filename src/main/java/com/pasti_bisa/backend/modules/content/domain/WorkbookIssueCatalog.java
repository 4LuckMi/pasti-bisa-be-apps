package com.pasti_bisa.backend.modules.content.domain;

import java.util.List;
import java.util.Map;

/** Penjelasan kode kesalahan unggahan Excel, dipakai di respons API dan file perbaikan. */
public final class WorkbookIssueCatalog {
    /** Kolom memakai judul pada template V3. "Pilihan" dan "Skor" mewakili kolom A sampai E. */
    public record Issue(String code, String message, List<String> columns) {}

    private static final Map<String, Issue> ISSUES = Map.ofEntries(
            issue("INVALID_QUESTION_CODE", "Nomor soal kosong atau memakai karakter yang tidak didukung", "No"),
            issue("DUPLICATE_QUESTION_CODE", "Nomor soal dipakai lebih dari sekali di sheet ini", "No"),
            issue("QUESTION_HAS_DRAFT", "Nomor ini masih punya draft yang belum terbit di paket yang sama", "No"),
            issue("DUPLICATE_QUESTION_TEXT", "Soal dan pilihannya sama dengan baris lain", "Soal"),
            issue("TOPIC_REQUIRED", "Topik belum diisi", "Topik"),
            issue("TOPIC_UNKNOWN", "Topik tidak ada di DAFTAR_PILIHAN", "Topik"),
            issue("TOPIC_CHANGED", "Nomor ini sudah dipakai soal lama dengan topik lain, pakai nomor baru", "No", "Topik"),
            issue("INVALID_TOPIC_SCOPE", "Topik tidak berlaku untuk subtes ini", "Topik"),
            issue("STEM_MISSING", "Soal kosong", "Soal"),
            issue("STEM_TOO_SHORT", "Soal terlalu pendek", "Soal"),
            issue("STEM_TOO_LONG", "Soal dan bacaannya terlalu panjang", "Soal"),
            issue("OPTIONS_IN_STEM", "Pilihan jawaban tercampur di kolom Soal", "Soal"),
            issue("STEM_IMAGE_MARKER_MISSING", "Tulis [GAMBAR] di kolom Soal karena soal ini memakai gambar", "Soal"),
            issue("STEM_IMAGE_MISSING", "Ada [GAMBAR], tetapi gambarnya tidak tertempel di baris ini", "Gambar Soal"),
            issue("IMAGE_LIMIT", "Terlalu banyak gambar dalam satu soal", "Gambar Soal"),
            issue("OPTIONS_INCOMPLETE", "Pilihan A sampai E belum lengkap", "Pilihan"),
            issue("OPTIONS_DUPLICATE", "Ada pilihan yang isinya sama", "Pilihan"),
            issue("OPTION_PREFIX", "Hapus huruf atau tanda baca di awal pilihan", "Pilihan"),
            issue("OPTION_TEXT_INVALID", "Isi pilihan kosong atau terlalu panjang", "Pilihan"),
            issue("OPTION_IMAGE_MARKER_MISSING", "Tulis [GAMBAR] di sel pilihan yang memakai gambar", "Pilihan"),
            issue("OPTION_IMAGE_MISSING", "Ada [GAMBAR] di pilihan, tetapi gambarnya tidak tertempel di sel itu", "Pilihan"),
            issue("OPTION_WEIGHT_INVALID", "Nilai pilihan tidak sesuai dengan kuncinya", "Kunci"),
            issue("INVALID_ANSWER_KEY", "Kunci harus satu huruf: A, B, C, D, atau E", "Kunci"),
            issue("QUESTION_TYPE_REQUIRED", "Tipe Soal belum dipilih dari daftar", "Tipe Soal"),
            issue("MULTIPLE_OPTIONS_INCOMPLETE", "Pilihan Ganda Kompleks butuh 4 atau 5 pilihan", "Pilihan"),
            issue("FOUR_OPTIONS_REQUIRED", "Pilihan Ganda SD dan SMP memakai tepat 4 pilihan, A sampai D", "Pilihan"),
            issue("THREE_OPTIONS_REQUIRED", "Pilihan Ganda Kompleks SD butuh 3 sampai 5 pilihan", "Pilihan"),
            issue("STATEMENTS_INCOMPLETE", "Benar/Salah butuh 2 sampai 5 pernyataan di kolom Pilihan", "Pilihan"),
            issue("NUMERIC_OPTIONS_NOT_ALLOWED", "Isian Angka tidak memakai pilihan, kosongkan kolomnya", "Pilihan"),
            issue("OPTIONS_GAP", "Pilihan harus diisi berurutan mulai dari A", "Pilihan"),
            issue("MULTIPLE_KEY_INVALID", "Kunci harus dua huruf atau lebih, contoh: A,C", "Kunci"),
            issue("KEY_OPTION_EMPTY", "Kunci menunjuk pilihan yang kosong", "Kunci"),
            issue("MATRIX_KEY_INVALID", "Kunci harus Benar atau Salah untuk tiap pernyataan, contoh: Benar,Salah,Benar", "Kunci"),
            issue("NUMERIC_KEY_INVALID", "Kunci harus angka dengan koma desimal, contoh: 7 atau 37,5", "Kunci"),
            issue("SCORES_INVALID", "Skor 1 sampai 5 harus dipakai masing-masing tepat sekali", "Skor"),
            issue("PASSAGE_UNKNOWN", "Kode Bacaan tidak ada di sheet BACAAN", "Kode Bacaan"),
            issue("PASSAGE_REQUIRED", "Soal merujuk bacaan, isi Kode Bacaan", "Kode Bacaan"),
            issue("PASSAGE_EMPTY", "Isi bacaan untuk kode ini masih kosong di sheet BACAAN", "Kode Bacaan"),
            issue("PASSAGE_CODE_DUPLICATE", "Kode bacaan ini tertulis lebih dari sekali di sheet BACAAN", "Kode Bacaan"),
            issue("PASSAGE_CELL_INVALID", "Sel di sheet BACAAN berisi rumus, tanggal, format pangkat, atau teks terlalu panjang", "Kode Bacaan"),
            issue("PASSAGE_SCAN_SYMBOLS", "Bacaan di sheet BACAAN masih berisi simbol sisa scan", "Kode Bacaan"),
            issue("PASSAGE_IMAGE_MARKER_MISSING", "Tulis [GAMBAR] di Isi Bacaan karena bacaan ini memakai gambar", "Kode Bacaan"),
            issue("PASSAGE_IMAGE_MISSING", "Bacaan memuat [GAMBAR], tetapi gambarnya tidak tertempel di sheet BACAAN", "Kode Bacaan"),
            issue("EXPLANATION_MISSING", "Pembahasan kosong", "Pembahasan"),
            issue("EXPLANATION_TOO_SHORT", "Pembahasan terlalu pendek", "Pembahasan"),
            issue("EXPLANATION_PREFIX", "Awali pembahasan dengan \"Jawaban: X.\" (X = jawabannya)", "Pembahasan"),
            issue("EXPLANATION_KEY_MISMATCH", "Jawaban di pembahasan berbeda dengan kunci atau skor 5", "Pembahasan", "Kunci", "Skor"),
            issue("EXPLANATION_IMAGE_MISSING", "Ada [GAMBAR] di pembahasan, tetapi gambarnya tidak tertempel di baris ini", "Pembahasan"),
            issue("INVALID_DIFFICULTY", "Kesulitan harus Mudah, Sedang, atau Sulit", "Kesulitan"),
            issue("SCAN_SYMBOLS", "Ada simbol sisa scan, bersihkan teksnya"),
            issue("FORMULA_NOT_ALLOWED", "Ada sel berisi rumus, ganti dengan teks biasa"),
            issue("CELL_ERROR", "Ada sel yang berisi kesalahan Excel"),
            issue("DATE_CELL", "Excel mengubah isian menjadi tanggal, tulis ulang sebagai teks"),
            issue("SUPERSCRIPT_UNSUPPORTED", "Format pangkat atau indeks bawah akan hilang, tulis seperti x\u00B2 atau x^2"),
            issue("CELL_TOO_LONG", "Ada sel yang teksnya terlalu panjang"),
            issue("UNMAPPED_CELL", "Ada isian di luar kolom template"));

    private WorkbookIssueCatalog() {}

    public static Issue describe(String code) {
        return ISSUES.getOrDefault(code, new Issue(code, "Periksa kembali isi soal ini (" + code + ")", List.of()));
    }

    private static Map.Entry<String, Issue> issue(String code, String message, String... columns) {
        return Map.entry(code, new Issue(code, message, List.of(columns)));
    }
}
