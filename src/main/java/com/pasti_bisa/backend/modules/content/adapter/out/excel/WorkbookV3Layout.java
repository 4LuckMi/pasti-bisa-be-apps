package com.pasti_bisa.backend.modules.content.adapter.out.excel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import com.pasti_bisa.backend.modules.content.application.WorkbookColumns;
import com.pasti_bisa.backend.modules.content.domain.WorkbookSheetKind;

/** Nama sheet, kolom, dan pilihan tetap pada template V3. */
final class WorkbookV3Layout {
    static final String GUIDE = "PETUNJUK";
    static final String PACKAGE = "INFO_PAKET";
    static final String EXAMPLE = "CONTOH";
    static final String PASSAGES = "BACAAN";
    static final String CHOICES = "DAFTAR_PILIHAN";
    static final Set<String> SYSTEM_SHEETS = Set.of(GUIDE, PACKAGE, EXAMPLE, PASSAGES, CHOICES);

    static final String NUMBER = "No";
    static final String CHECK = "Cek Otomatis";
    static final String TOPIC = "Topik";
    static final String TYPE = "Tipe Soal";
    static final String PASSAGE = "Kode Bacaan";
    static final String STEM = "Soal";
    static final String STEM_IMAGE = "Gambar Soal";
    static final String OPTION = "Pilihan ";
    static final String KEY = "Kunci";
    static final String SCORE = "Skor ";
    static final String EXPLANATION = "Pembahasan";
    static final String EXPLANATION_IMAGE = "Gambar Pembahasan";
    static final String DIFFICULTY = "Kesulitan";
    static final String SYSTEM_NOTE = "Catatan Sistem";
    static final String PASSAGE_TEXT = "Isi Bacaan";
    static final String PASSAGE_IMAGE = "Gambar Bacaan";
    static final String PASSAGE_USAGE = "Dipakai (jumlah soal)";

    static final List<String> LETTERS = List.of("A", "B", "C", "D", "E");
    static final List<String> CHOICE_COLUMNS = WorkbookColumns.V3_HEADERS;
    static final List<String> MIXED_COLUMNS = WorkbookColumns.V3_SNBT_HEADERS;
    static final List<String> SCORED_COLUMNS = List.of(NUMBER, CHECK, TOPIC, STEM, STEM_IMAGE,
            "Pilihan A", "Pilihan B", "Pilihan C", "Pilihan D", "Pilihan E",
            "Skor A", "Skor B", "Skor C", "Skor D", "Skor E", EXPLANATION, DIFFICULTY);
    static final List<String> PASSAGE_COLUMNS = List.of(PASSAGE, PASSAGE_TEXT, PASSAGE_IMAGE, PASSAGE_USAGE);
    /** Kolom yang diisi rumus atau sistem, bukan staff. */
    static final Set<String> IGNORED_COLUMNS = Set.of(CHECK, SYSTEM_NOTE, PASSAGE_USAGE);

    static final String LABEL_EXAM = "Jenis Ujian";
    static final String LABEL_TITLE = "Nama Paket";
    static final String LABEL_YEAR = "Tahun";
    static final String LABEL_USAGE = "Dipakai Untuk";
    static final String LABEL_VERSION = "Versi Template";
    static final String VERSION = "V3";

    static final Map<String, String> DIFFICULTIES = ordered("Mudah", "EASY", "Sedang", "MEDIUM", "Sulit", "HARD");
    static final Map<String, String> USAGES = ordered("Latihan", "PRACTICE", "Tryout", "TRYOUT", "Latihan dan Tryout", "BOTH");
    static final String SINGLE = "Pilihan Ganda";
    static final String MULTIPLE = "Pilihan Ganda Kompleks";
    static final String STATEMENTS = "Benar/Salah";
    static final String NUMERIC = "Isian Angka";
    static final Map<String, String> QUESTION_TYPES = ordered(SINGLE, "SINGLE_CHOICE", MULTIPLE, "MULTIPLE_CHOICE_EXACT",
            STATEMENTS, "TRUE_FALSE_MATRIX", NUMERIC, "NUMERIC_SHORT_ANSWER");
    static final String IMAGE_MARKER = "[GAMBAR]";

    private WorkbookV3Layout() {}

    static List<String> columns(String sheetName) {
        return switch (WorkbookSheetKind.of(sheetName)) {
            case SCORED -> SCORED_COLUMNS;
            case SINGLE_KEY -> CHOICE_COLUMNS;
            case MIXED, TKA, TKA_SMP, TKA_SD -> MIXED_COLUMNS;
        };
    }

    /** Tipe soal yang boleh dipilih di sheet ini, dari nama di Excel ke kode sistem. */
    static Map<String, String> questionTypes(WorkbookSheetKind kind) {
        var types = new LinkedHashMap<>(QUESTION_TYPES);
        types.values().removeIf(type -> !kind.accepts(type));
        return types;
    }

    static List<String> expand(String columnGroup) {
        if (columnGroup.equals(OPTION.strip()) || columnGroup.equals(SCORE.strip())) {
            return LETTERS.stream().map(letter -> columnGroup + " " + letter).toList();
        }
        return List.of(columnGroup);
    }

    static boolean hasMarker(String text) {
        return text.toUpperCase(Locale.ROOT).contains(IMAGE_MARKER);
    }

    static String fromLabel(Map<String, String> values, String label) {
        return values.entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(label.strip()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse("");
    }

    static String toLabel(Map<String, String> values, String value) {
        return values.entrySet().stream()
                .filter(entry -> entry.getValue().equals(value))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse("");
    }

    /** Isi sel yang akan terbaca berbeda dari yang dilihat staff. */
    static List<String> cellIssues(Cell cell) {
        if (cell.getCellType() == CellType.FORMULA) {
            return List.of("FORMULA_NOT_ALLOWED");
        }
        if (cell.getCellType() == CellType.ERROR) {
            return List.of("CELL_ERROR");
        }
        var issues = new ArrayList<String>();
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            issues.add("DATE_CELL");
        }
        if (cell.getCellType() != CellType.BLANK && hasRaisedText((XSSFCell) cell)) {
            issues.add("SUPERSCRIPT_UNSUPPORTED");
        }
        return issues;
    }

    private static boolean hasRaisedText(XSSFCell cell) {
        XSSFCellStyle style = cell.getCellStyle();
        if (style.getFont().getTypeOffset() != Font.SS_NONE) {
            return true;
        }
        if (cell.getCellType() != CellType.STRING) {
            return false;
        }
        var text = cell.getRichStringCellValue();
        for (int run = 0; run < text.numFormattingRuns(); run++) {
            var font = text.getFontOfFormattingRun(run);
            if (font != null && font.getTypeOffset() != Font.SS_NONE) {
                return true;
            }
        }
        return false;
    }

    private static Map<String, String> ordered(String... pairs) {
        var values = new LinkedHashMap<String, String>();
        for (int index = 0; index < pairs.length; index += 2) {
            values.put(pairs[index], pairs[index + 1]);
        }
        return values;
    }
}
