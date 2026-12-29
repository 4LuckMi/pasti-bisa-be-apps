package com.pasti_bisa.backend.modules.content.domain;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import com.pasti_bisa.backend.modules.content.domain.ContentModels.Question;

/** Bentuk sheet soal pada template V3. Bentuknya menentukan kolom dan aturan isi yang dipakai. */
public enum WorkbookSheetKind {
    /** Lima pilihan dengan satu kunci: TWK dan TIU. */
    SINGLE_KEY,
    /** Lima pilihan dengan skor 1 sampai 5: TKP. */
    SCORED,
    /** Empat tipe soal yang dipilih per baris: semua subtes SNBT. */
    MIXED,
    /** Seperti SNBT tanpa Isian Angka: semua mata pelajaran TKA SMA. */
    TKA,
    /** Seperti TKA SMA, tetapi Pilihan Ganda memakai empat pilihan. */
    TKA_SMP,
    /** Seperti TKA SMP, dan Pilihan Ganda Kompleks boleh tiga pilihan. */
    TKA_SD;

    /** Setiap sheet template V3 harus terdaftar di sini. */
    private static final Map<String, WorkbookSheetKind> SHEETS = Map.ofEntries(
            Map.entry("TWK", SINGLE_KEY), Map.entry("TIU", SINGLE_KEY), Map.entry("TKP", SCORED),
            Map.entry("PU", MIXED), Map.entry("PPU", MIXED), Map.entry("PBM", MIXED), Map.entry("PK", MIXED),
            Map.entry("LBI", MIXED), Map.entry("LBE", MIXED), Map.entry("PM", MIXED),
            Map.entry("BAHASA_INDONESIA", TKA), Map.entry("MATEMATIKA", TKA), Map.entry("BAHASA_INGGRIS", TKA),
            Map.entry("MATEMATIKA_LANJUT", TKA), Map.entry("FISIKA", TKA), Map.entry("KIMIA", TKA), Map.entry("BIOLOGI", TKA),
            Map.entry("EKONOMI", TKA), Map.entry("GEOGRAFI", TKA), Map.entry("SOSIOLOGI", TKA), Map.entry("SEJARAH", TKA),
            Map.entry("ANTROPOLOGI", TKA), Map.entry("PPKN", TKA),
            Map.entry("BAHASA_INDONESIA_SMP", TKA_SMP), Map.entry("MATEMATIKA_SMP", TKA_SMP),
            Map.entry("BAHASA_INDONESIA_SD", TKA_SD), Map.entry("MATEMATIKA_SD", TKA_SD));

    public static WorkbookSheetKind of(String sheetName) {
        var kind = SHEETS.get(sheetName);
        if (kind == null) {
            throw new IllegalArgumentException("Sheet template V3 belum terdaftar: " + sheetName);
        }
        return kind;
    }

    /** Benar jika tipe soal dipilih per baris. */
    public boolean choosesType() {
        return this == MIXED || isTka();
    }

    public boolean isTka() {
        return this == TKA || this == TKA_SMP || this == TKA_SD;
    }

    public OptionRules optionRules() {
        return switch (this) {
            case SINGLE_KEY, SCORED, MIXED, TKA -> OptionRules.STANDARD;
            case TKA_SMP -> OptionRules.SMP;
            case TKA_SD -> OptionRules.SD;
        };
    }

    public boolean accepts(String answerType) {
        return switch (this) {
            case SINGLE_KEY, SCORED -> answerType.equals("SINGLE_CHOICE");
            case MIXED -> true;
            case TKA, TKA_SMP, TKA_SD -> !answerType.equals("NUMERIC_SHORT_ANSWER");
        };
    }

    public List<String> errors(Question question, boolean hasTopic) {
        if (!choosesType()) {
            return SkdContentRules.errors(question, this == SCORED, hasTopic);
        }
        var errors = SnbtContentRules.errors(question, hasTopic, optionRules());
        return accepts(question.answerType())
                ? errors
                : Stream.concat(Stream.of("QUESTION_TYPE_REQUIRED"), errors.stream()).toList();
    }

    public boolean mentionsMissingPassage(String stem) {
        return switch (this) {
            case SCORED -> false;
            case SINGLE_KEY -> SkdContentRules.mentionsMissingPassage(stem);
            case MIXED, TKA, TKA_SMP, TKA_SD -> SnbtContentRules.mentionsMissingPassage(stem);
        };
    }
}
