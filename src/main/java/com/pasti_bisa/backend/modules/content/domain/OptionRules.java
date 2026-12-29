package com.pasti_bisa.backend.modules.content.domain;

/** Jumlah pilihan yang diminta tiap jenjang, beserta kode kesalahannya. Dipakai server dan rumus Cek Otomatis. */
public record OptionRules(int singleCount, String singleError, int multipleMinimum, String multipleError) {
    /** SNBT dan TKA SMA. */
    public static final OptionRules STANDARD = new OptionRules(5, "OPTIONS_INCOMPLETE", 4, "MULTIPLE_OPTIONS_INCOMPLETE");
    public static final OptionRules SMP = new OptionRules(4, "FOUR_OPTIONS_REQUIRED", 4, "MULTIPLE_OPTIONS_INCOMPLETE");
    public static final OptionRules SD = new OptionRules(4, "FOUR_OPTIONS_REQUIRED", 3, "THREE_OPTIONS_REQUIRED");
}
