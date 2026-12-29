package com.pasti_bisa.backend.modules.content.application;
import java.util.List;
public final class WorkbookColumns {private WorkbookColumns(){}
    public static final List<String> HEADERS=List.of("question_code","topic_id","question_text","option_a","option_b","option_c","option_d","option_e",
            "correct_answer","explanation","difficulty","shuffle_allowed","weight_a","weight_b","weight_c","weight_d","weight_e","question_image","explanation_image");
    public static final List<String> V2_HEADERS=List.of("question_code","topic_code","question_type","question_text","option_a","option_b","option_c","option_d","option_e",
            "answer_payload","numeric_tolerance","explanation","difficulty","shuffle_allowed","weight_a","weight_b","weight_c","weight_d","weight_e","question_image","explanation_image");
    /** Kolom sheet pilihan ganda V3. Sheet TKP memakai skor per pilihan sebagai pengganti kunci. */
    public static final List<String> V3_HEADERS = List.of("No", "Cek Otomatis", "Topik", "Kode Bacaan", "Soal", "Gambar Soal",
            "Pilihan A", "Pilihan B", "Pilihan C", "Pilihan D", "Pilihan E", "Kunci", "Pembahasan", "Gambar Pembahasan", "Kesulitan");
    /** Kolom sheet SNBT V3. Kolom Pilihan juga dipakai untuk pernyataan Benar/Salah. */
    public static final List<String> V3_SNBT_HEADERS = List.of("No", "Cek Otomatis", "Topik", "Tipe Soal", "Kode Bacaan", "Soal", "Gambar Soal",
            "Pilihan A", "Pilihan B", "Pilihan C", "Pilihan D", "Pilihan E", "Kunci", "Pembahasan", "Gambar Pembahasan", "Kesulitan");

    public static boolean supportsV3(List<String> headers) {
        return headers.equals(V3_HEADERS) || headers.equals(V3_SNBT_HEADERS);
    }
}
