package com.pasti_bisa.backend.modules.content.adapter.out.excel;

import static com.pasti_bisa.backend.modules.content.adapter.out.excel.WorkbookV3Layout.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import com.pasti_bisa.backend.modules.content.application.WorkbookParser.TemplateWorkbookV2;
import com.pasti_bisa.backend.modules.content.application.WorkbookV3Format;
import com.pasti_bisa.backend.modules.content.domain.SkdContentRules;
import com.pasti_bisa.backend.modules.content.domain.SnbtContentRules;
import com.pasti_bisa.backend.modules.content.domain.WorkbookIssueCatalog;
import com.pasti_bisa.backend.modules.content.domain.WorkbookSheetKind;

/** Menyusun file template V3. Rumus Cek Otomatis mengikuti aturan di {@link SkdContentRules} dan {@link SnbtContentRules}. */
final class WorkbookV3Writer {
    private static final int LAST_QUESTION_ROW = 301;
    /** SNBT punya tujuh sheet. Lebih dari ini, template kosongnya sudah melewati batas 2.000 baris per file. */
    private static final int LAST_MIXED_QUESTION_ROW = 201;
    private static final int LAST_PASSAGE_ROW = 101;
    private static final String NAVY = "1F4E79";
    private static final String INPUT = "FFFAE1";
    private static final String AUTOMATIC = "EDEDED";
    private static final String BORDER = "C8C8C8";

    private static final Map<String, Integer> WIDTHS = Map.ofEntries(
            Map.entry(NUMBER, 6), Map.entry(CHECK, 32), Map.entry(TOPIC, 22), Map.entry(TYPE, 24), Map.entry(PASSAGE, 14), Map.entry(STEM, 55),
            Map.entry(STEM_IMAGE, 34), Map.entry(KEY, 8), Map.entry(EXPLANATION, 55), Map.entry(EXPLANATION_IMAGE, 24),
            Map.entry(DIFFICULTY, 12), Map.entry(PASSAGE_TEXT, 100), Map.entry(PASSAGE_IMAGE, 34), Map.entry(PASSAGE_USAGE, 16));

    private final XSSFWorkbook workbook;
    private final TemplateWorkbookV2 definition;
    private final Map<String, String> choiceRanges = new LinkedHashMap<>();
    private final XSSFCellStyle headerStyle;
    private final XSSFCellStyle inputStyle;
    private final XSSFCellStyle centeredInputStyle;
    private final XSSFCellStyle automaticStyle;
    private final XSSFCellStyle textStyle;
    private final XSSFCellStyle headingStyle;

    /** Syarat rumus yang bernilai TRUE jika baris bermasalah. */
    private record Rule(String condition, String code) {}

    WorkbookV3Writer(XSSFWorkbook workbook, TemplateWorkbookV2 definition) {
        this.workbook = workbook;
        this.definition = definition;
        headerStyle = style(NAVY, font("FFFFFF", 10, true));
        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        inputStyle = style(INPUT, font("000000", 10, false));
        inputStyle.setDataFormat(workbook.createDataFormat().getFormat("@"));
        centeredInputStyle = style(INPUT, font("000000", 10, false));
        centeredInputStyle.cloneStyleFrom(inputStyle);
        centeredInputStyle.setAlignment(HorizontalAlignment.CENTER);
        automaticStyle = style(AUTOMATIC, font("000000", 10, true));
        textStyle = plain(font("000000", 10, false));
        headingStyle = plain(font(NAVY, 13, true));
        headingStyle.setWrapText(false);
    }

    void write() {
        for (String name : List.of(GUIDE, PACKAGE, EXAMPLE)) {
            workbook.createSheet(name);
        }
        definition.sheets().forEach(sheet -> workbook.createSheet(sheet.name()));
        workbook.createSheet(PASSAGES);
        workbook.createSheet(CHOICES);

        writeChoices(workbook.getSheet(CHOICES));
        writePassages(workbook.getSheet(PASSAGES));
        definition.sheets().forEach(sheet -> writeQuestions(workbook.getSheet(sheet.name())));
        writePackage(workbook.getSheet(PACKAGE));
        writeGuide(workbook.getSheet(GUIDE));
        writeExamples(workbook.getSheet(EXAMPLE));
        workbook.forEach(sheet -> {
            var print = sheet.getPrintSetup();
            print.setLandscape(true);
            print.setFitWidth((short) 1);
            print.setFitHeight((short) 0);
            sheet.setFitToPage(true);
        });
        workbook.setActiveSheet(0);
        workbook.setForceFormulaRecalculation(true);
    }

    private void writeChoices(XSSFSheet sheet) {
        var lists = new LinkedHashMap<String, Collection<String>>();
        for (var target : definition.sheets()) {
            lists.put(topicList(target.name()), definition.topics().stream()
                    .filter(topic -> topic.subtestId().equals(target.subtestId()))
                    .map(topic -> topic.name())
                    .toList());
        }
        if (mixed()) {
            lists.put(TYPE, QUESTION_TYPES.keySet());
        } else {
            lists.put(KEY, LETTERS);
            lists.put("Skor", List.of("1", "2", "3", "4", "5"));
        }
        lists.put(DIFFICULTY, DIFFICULTIES.keySet());
        lists.put(LABEL_USAGE, USAGES.keySet());
        int column = 0;
        for (var list : lists.entrySet()) {
            cell(sheet, 0, column, list.getKey(), headerStyle);
            int row = 1;
            for (String value : list.getValue()) {
                cell(sheet, row++, column, value, textStyle);
            }
            sheet.setColumnWidth(column, 28 * 256);
            String letter = CellReference.convertNumToColString(column);
            choiceRanges.put(list.getKey(), CHOICES + "!$" + letter + "$2:$" + letter + "$" + Math.max(2, row));
            column++;
        }
        sheet.createFreezePane(0, 1);
    }

    private void writePassages(XSSFSheet sheet) {
        header(sheet, 0, PASSAGE_COLUMNS);
        var usage = definition.sheets().stream()
                .filter(target -> WorkbookV3Layout.columns(target.name()).contains(PASSAGE))
                .map(target -> "COUNTIF(" + target.name() + "!" + range(PASSAGE, WorkbookV3Layout.columns(target.name())) + ",A{r})")
                .collect(Collectors.joining("+"));
        for (int row = 2; row <= LAST_PASSAGE_ROW; row++) {
            var line = sheet.createRow(row - 1);
            for (int column = 0; column < PASSAGE_COLUMNS.size() - 1; column++) {
                line.createCell(column).setCellStyle(inputStyle);
            }
            formula(line, PASSAGE_COLUMNS.size() - 1, "IF(A{r}=\"\",\"\"," + (usage.isEmpty() ? "0" : usage) + ")", automaticStyle);
        }
        sheet.createFreezePane(1, 1);
    }

    private void writeQuestions(XSSFSheet sheet) {
        var columns = WorkbookV3Layout.columns(sheet.getSheetName());
        var kind = WorkbookSheetKind.of(sheet.getSheetName());
        header(sheet, 0, columns);
        String check = checkFormula(columns, kind, choiceRanges.get(topicList(sheet.getSheetName())));
        for (int row = 2; row <= lastRow(columns); row++) {
            var line = sheet.createRow(row - 1);
            for (int column = 0; column < columns.size(); column++) {
                String name = columns.get(column);
                boolean centered = name.equals(NUMBER) || name.equals(KEY) || name.startsWith(SCORE);
                line.createCell(column).setCellStyle(centered ? centeredInputStyle : inputStyle);
            }
            line.getCell(0).setCellValue(String.valueOf(row - 1));
            formula(line, columns.indexOf(CHECK), check, automaticStyle);
        }
        sheet.createFreezePane(2, 1);
        colorCheckColumn(sheet, columns.indexOf(CHECK));

        pick(sheet, columns.indexOf(TOPIC), choiceRanges.get(topicList(sheet.getSheetName())), "Pilih topik dari daftar.");
        pick(sheet, columns.indexOf(DIFFICULTY), choiceRanges.get(DIFFICULTY), "Pilih Mudah, Sedang, atau Sulit.");
        if (kind == WorkbookSheetKind.SCORED) {
            LETTERS.forEach(letter -> pick(sheet, columns.indexOf(SCORE + letter), choiceRanges.get("Skor"), "Pilih skor 1 sampai 5."));
        } else {
            pick(sheet, columns.indexOf(PASSAGE), PASSAGES + "!$A$2:$A$" + LAST_PASSAGE_ROW, "Tulis dulu bacaannya di sheet BACAAN.");
            if (kind == WorkbookSheetKind.MIXED) {
                pick(sheet, columns.indexOf(TYPE), choiceRanges.get(TYPE), "Pilih tipe soal dari daftar.");
                sheet.setColumnWidth(columns.indexOf(KEY), 24 * 256);
            } else {
                pick(sheet, columns.indexOf(KEY), choiceRanges.get(KEY), "Pilih A, B, C, D, atau E.");
            }
        }
    }

    private boolean mixed() {
        return definition.sheets().stream().anyMatch(target -> WorkbookSheetKind.of(target.name()) == WorkbookSheetKind.MIXED);
    }

    private String checkFormula(List<String> columns, WorkbookSheetKind kind, String topics) {
        boolean scored = kind == WorkbookSheetKind.SCORED;
        boolean mixed = kind == WorkbookSheetKind.MIXED;
        String number = at(columns, NUMBER);
        String topic = at(columns, TOPIC);
        String stem = at(columns, STEM);
        String explanation = at(columns, EXPLANATION);
        String options = span(columns, OPTION + "A", OPTION + "E");
        String scores = scored ? span(columns, SCORE + "A", SCORE + "E") : "";
        String marker = "ISNUMBER(SEARCH(\"" + IMAGE_MARKER + "\"," + stem + "))";

        var rules = new ArrayList<Rule>();
        rules.add(new Rule(number + "=\"\"", "INVALID_QUESTION_CODE"));
        rules.add(new Rule("COUNTIF(" + range(NUMBER, columns) + "," + number + ")>1", "DUPLICATE_QUESTION_CODE"));
        rules.add(new Rule(topic + "=\"\"", "TOPIC_REQUIRED"));
        rules.add(new Rule("COUNTIF(" + topics + "," + topic + ")=0", "TOPIC_UNKNOWN"));
        if (mixed) {
            rules.add(new Rule("COUNTIF(" + choiceRanges.get(TYPE) + "," + at(columns, TYPE) + ")=0", "QUESTION_TYPE_REQUIRED"));
        }
        rules.add(new Rule("LEN(TRIM(" + stem + "))=0", "STEM_MISSING"));
        rules.add(new Rule("AND(LEN(TRIM(" + stem + "))<" + SkdContentRules.MIN_STEM_LENGTH + ",NOT(" + marker + "))", "STEM_TOO_SHORT"));
        rules.add(new Rule("AND(" + contains(stem, " B. ") + "," + contains(stem, " C. ") + ")", "OPTIONS_IN_STEM"));
        rules.add(new Rule("AND(NOT(" + marker + ")," + (scored ? "" : at(columns, PASSAGE) + "=\"\",") + mentions(stem,
                List.of("gambar", "grafik"), List.of("berikut", "di atas", "di bawah", "di samping")) + ")", "STEM_IMAGE_MARKER_MISSING"));
        if (!scored) {
            String passage = at(columns, PASSAGE);
            rules.add(new Rule("AND(" + passage + "<>\"\",COUNTIF(" + PASSAGES + "!$A$2:$A$" + LAST_PASSAGE_ROW + "," + passage + ")=0)", "PASSAGE_UNKNOWN"));
            String mentioned = mentions(stem, List.of("teks", "bacaan", "paragraf"), List.of("di atas", "tersebut"));
            if (mixed) {
                mentioned = "OR(" + mentioned + "," + mentions(stem, List.of("the"), List.of("passage", "text")) + ")";
            }
            rules.add(new Rule("AND(" + passage + "=\"\",LEN(" + stem + ")<" + SkdContentRules.INLINE_PASSAGE_LENGTH + "," + mentioned + ")", "PASSAGE_REQUIRED"));
        }
        if (mixed) {
            addOptionCountRules(rules, columns);
        } else {
            rules.add(new Rule("SUMPRODUCT(--(LEN(TRIM(" + options + "))=0))>0", "OPTIONS_INCOMPLETE"));
        }
        String written = "(" + options + "<>\"\")*(" + options + "<>\"" + IMAGE_MARKER + "\")";
        rules.add(new Rule("SUMPRODUCT(" + written + "*(" + LETTERS.stream()
                .map(letter -> "EXACT(" + options + "," + at(columns, OPTION + letter) + ")").collect(Collectors.joining("+"))
                + "))>SUMPRODUCT(" + written + ")", "OPTIONS_DUPLICATE"));
        rules.add(new Rule("SUMPRODUCT((" + options + "<>\"\")*ISNUMBER(FIND(LEFT(" + options + ",1),\".,;:)\")))+SUMPRODUCT(--(MID("
                + options + ",2,2)=\". \"))>0", "OPTION_PREFIX"));
        rules.add(new Rule("AND(" + withoutMarkers(columns, stem) + ",SUMPRODUCT(" + sameRow(columns, scored) + ")>1)", "DUPLICATE_QUESTION_TEXT"));
        String key;
        if (mixed) {
            key = compactKey(columns);
            addMixedKeyRules(rules, columns);
        } else if (scored) {
            rules.add(new Rule("SUMPRODUCT(--(" + scores + "&\"\"={\"1\";\"2\";\"3\";\"4\";\"5\"}))<>5", "SCORES_INVALID"));
            rules.add(new Rule("OR(" + List.of(1, 2, 3, 4, 5).stream()
                    .map(score -> "COUNTIF(" + scores + "," + score + ")<>1").collect(Collectors.joining(",")) + ")", "SCORES_INVALID"));
            key = "MID(\"ABCDE\",MATCH(\"5\",INDEX(" + scores + "&\"\",0),0),1)";
        } else {
            key = at(columns, KEY);
            rules.add(new Rule("OR(LEN(" + key + ")<>1,ISERROR(SEARCH(" + key + ",\"ABCDE\")))", "INVALID_ANSWER_KEY"));
        }
        rules.add(new Rule("LEN(TRIM(" + explanation + "))=0", "EXPLANATION_MISSING"));
        rules.add(new Rule("LEN(TRIM(" + explanation + "))<" + SkdContentRules.MIN_EXPLANATION_LENGTH, "EXPLANATION_TOO_SHORT"));
        if (mixed) {
            rules.add(new Rule("NOT(EXACT(LEFT(" + explanation + ",9),\"Jawaban: \"))", "EXPLANATION_PREFIX"));
            rules.add(new Rule("LEFT(SUBSTITUTE(" + explanation + ",\" \",\"\"),LEN(" + key + ")+9)<>\"Jawaban:\"&" + key + "&\".\"", "EXPLANATION_KEY_MISMATCH"));
        } else {
            rules.add(new Rule("NOT(AND(EXACT(LEFT(" + explanation + ",9),\"Jawaban: \"),MID(" + explanation + ",11,1)=\".\"))", "EXPLANATION_PREFIX"));
            rules.add(new Rule("MID(" + explanation + ",10,1)<>" + key, "EXPLANATION_KEY_MISMATCH"));
        }
        rules.add(new Rule("COUNTIF(" + choiceRanges.get(DIFFICULTY) + "," + at(columns, DIFFICULTY) + ")=0", "INVALID_DIFFICULTY"));
        rules.add(new Rule("SUMPRODUCT(--ISNUMBER(FIND({" + SkdContentRules.SCAN_SYMBOLS.chars()
                .mapToObj(symbol -> "\"" + (char) symbol + "\"").collect(Collectors.joining(",")) + "}," + stem + "&\" \"&" + explanation + "&\" \"&"
                + LETTERS.stream().map(letter -> at(columns, OPTION + letter)).collect(Collectors.joining("&\" \"&")) + ")))>0", "SCAN_SYMBOLS"));

        String result = "\"OK\"";
        for (var rule : rules.reversed()) {
            String message = WorkbookIssueCatalog.describe(rule.code()).message().replace("\"", "\"\"");
            result = "IF(" + rule.condition() + ",\"" + message + "\"," + result + ")";
        }
        return "IF(COUNTA(" + span(columns, TOPIC, DIFFICULTY) + ")=0,\"\"," + result + ")";
    }

    private static void addOptionCountRules(List<Rule> rules, List<String> columns) {
        String type = at(columns, TYPE);
        String filled = filledOptions(columns);
        rules.add(new Rule("AND(" + type + "=\"" + SINGLE + "\"," + filled + "<>" + SkdContentRules.OPTION_COUNT + ")", "OPTIONS_INCOMPLETE"));
        rules.add(new Rule("AND(" + type + "=\"" + MULTIPLE + "\"," + filled + "<" + SnbtContentRules.MIN_MULTIPLE_OPTIONS + ")", "MULTIPLE_OPTIONS_INCOMPLETE"));
        rules.add(new Rule("AND(" + type + "=\"" + STATEMENTS + "\"," + filled + "<" + SnbtContentRules.MIN_STATEMENTS + ")", "STATEMENTS_INCOMPLETE"));
        rules.add(new Rule("AND(" + type + "=\"" + NUMERIC + "\"," + filled + ">0)", "NUMERIC_OPTIONS_NOT_ALLOWED"));
        rules.add(new Rule("SUMPRODUCT((LEN(TRIM(" + span(columns, OPTION + "A", OPTION + "D") + "))=0)*(LEN(TRIM("
                + span(columns, OPTION + "B", OPTION + "E") + "))>0))>0", "OPTIONS_GAP"));
    }

    private static void addMixedKeyRules(List<Rule> rules, List<String> columns) {
        String type = at(columns, TYPE);
        String key = compactKey(columns);
        String found = "ISNUMBER(FIND({\"A\",\"B\",\"C\",\"D\",\"E\"}," + key + "))";
        String letters = "SUMPRODUCT(--" + found + ")";
        rules.add(new Rule("AND(" + type + "=\"" + SINGLE + "\",OR(LEN(" + key + ")<>1," + letters + "<>1))", "INVALID_ANSWER_KEY"));
        rules.add(new Rule("AND(" + type + "=\"" + MULTIPLE + "\",OR(" + letters + "<2,LEN(" + key + ")<>2*" + letters
                + "-1,SUMPRODUCT(--(MID(" + key + ",{2,4,6,8},1)=\",\"))<>" + letters + "-1))", "MULTIPLE_KEY_INVALID"));
        rules.add(new Rule("AND(" + type + "=\"" + MULTIPLE + "\",SUMPRODUCT(" + found + "*(LEN(TRIM("
                + span(columns, OPTION + "A", OPTION + "E") + "))=0))>0)", "KEY_OPTION_EMPTY"));
        rules.add(new Rule("AND(" + type + "=\"" + STATEMENTS + "\",SUBSTITUTE(SUBSTITUTE(" + key + ",\"BENAR\",1),\"SALAH\",1)<>LEFT(\"1,1,1,1,1\",MAX(0,2*"
                + filledOptions(columns) + "-1)))", "MATRIX_KEY_INVALID"));
        rules.add(new Rule("AND(" + type + "=\"" + NUMERIC + "\"," + notNumeric(key) + ")", "NUMERIC_KEY_INVALID"));
    }

    /** Hanya angka, satu koma desimal, dan minus di depan. VALUE tidak dipakai karena hasilnya bergantung pada bahasa Excel. */
    private static String notNumeric(String key) {
        String commas = "(LEN(" + key + ")-LEN(SUBSTITUTE(" + key + ",\",\",\"\")))";
        String decimals = "(LEN(" + key + "&\",\")-FIND(\",\"," + key + "&\",\")-" + commas + ")";
        String integers = "(FIND(\",\"," + key + "&\",\")-1-LEN(" + key + ")+LEN(SUBSTITUTE(" + key + ",\"-\",\"\")))";
        String allowed = "{\"0\",\"1\",\"2\",\"3\",\"4\",\"5\",\"6\",\"7\",\"8\",\"9\",\",\",\"-\"}";
        return "OR(SUMPRODUCT(LEN(" + key + ")-LEN(SUBSTITUTE(" + key + "," + allowed + ",\"\")))<>LEN(" + key + "),"
                + commas + ">1,ISNUMBER(FIND(\"-\"," + key + ",2)),RIGHT(" + key + ",1)=\",\","
                + integers + "<1," + integers + ">" + SnbtContentRules.MAX_INTEGER_DIGITS + ","
                + decimals + ">" + SnbtContentRules.MAX_DECIMAL_DIGITS + ")";
    }

    /** Sama seperti pembacaan di server: spasi dan besar kecil huruf pada kunci tidak dipersoalkan. */
    private static String compactKey(List<String> columns) {
        return "UPPER(SUBSTITUTE(" + at(columns, KEY) + ",\" \",\"\"))";
    }

    private static String filledOptions(List<String> columns) {
        return "SUMPRODUCT(--(LEN(TRIM(" + span(columns, OPTION + "A", OPTION + "E") + "))>0))";
    }

    private static String contains(String cell, String text) {
        return "ISNUMBER(SEARCH(\"" + text + "\"," + cell + "))";
    }

    private static String mentions(String cell, List<String> subjects, List<String> positions) {
        return "OR(" + subjects.stream()
                .flatMap(subject -> positions.stream().map(position -> "ISNUMBER(SEARCH(\" " + subject + " " + position + "\",\" \"&" + cell + "))"))
                .collect(Collectors.joining(",")) + ")";
    }

    private static String withoutMarkers(List<String> columns, String stem) {
        return "ISERROR(SEARCH(\"" + IMAGE_MARKER + "\"," + stem + "&" + LETTERS.stream()
                .map(letter -> at(columns, OPTION + letter)).collect(Collectors.joining("&")) + "))";
    }

    private static String sameRow(List<String> columns, boolean scored) {
        var compared = new ArrayList<String>(List.of(STEM));
        if (!scored) {
            compared.add(PASSAGE);
        }
        LETTERS.forEach(letter -> compared.add(OPTION + letter));
        return compared.stream()
                .map(column -> "(" + range(column, columns) + "=" + at(columns, column) + ")")
                .collect(Collectors.joining("*"));
    }

    private void writePackage(XSSFSheet sheet) {
        cell(sheet, 0, 0, "Informasi Paket Soal", headingStyle);
        String year = definition.sourceYear() == null ? "" : definition.sourceYear().toString();
        String title = definition.sourceTitle() == null ? "" : definition.sourceTitle();
        packageField(sheet, 2, LABEL_EXAM, WorkbookV3Format.examTypeLabel(definition), automaticStyle);
        packageField(sheet, 3, LABEL_TITLE, title, inputStyle);
        packageField(sheet, 4, LABEL_YEAR, year, inputStyle);
        packageField(sheet, 5, LABEL_USAGE, toLabel(USAGES, definition.usageScope()), inputStyle);
        packageField(sheet, 6, LABEL_VERSION, VERSION, automaticStyle);
        pick(sheet, 5, 5, 1, choiceRanges.get(LABEL_USAGE), "Pilih dari daftar.");

        cell(sheet, 8, 0, "Ringkasan Pemeriksaan", headingStyle);
        header(sheet, 9, List.of("Subtes", "Jumlah Soal", "Sudah OK", "Perlu Diperbaiki"));
        int row = 10;
        for (var target : definition.sheets()) {
            String checks = target.name() + "!$B$2:$B$" + lastRow(WorkbookV3Layout.columns(target.name()));
            var line = sheet.createRow(row++);
            cell(sheet, line.getRowNum(), 0, target.name(), textStyle);
            formula(line, 1, "SUMPRODUCT(--(LEN(" + checks + ")>0))", automaticStyle);
            formula(line, 2, "COUNTIF(" + checks + ",\"OK\")", automaticStyle);
            formula(line, 3, "B{r}-C{r}", automaticStyle);
        }
        var total = sheet.createRow(row);
        cell(sheet, row, 0, "Total", textStyle);
        for (String column : List.of("B", "C", "D")) {
            formula(total, column.charAt(0) - 'A', "SUM(" + column + "11:" + column + row + ")", automaticStyle);
        }
        cell(sheet, row + 2, 0, "Status", textStyle);
        formula(sheet.getRow(row + 2), 1, "IF(B" + (row + 1) + "=0,\"Belum ada soal\",IF(D" + (row + 1)
                + ">0,\"Masih ada soal yang perlu diperbaiki\",\"Semua soal lolos pemeriksaan\"))", automaticStyle);
        int[] widths = {26, 44, 18, 20};
        for (int column = 0; column < widths.length; column++) {
            sheet.setColumnWidth(column, widths[column] * 256);
        }
        sheet.setDisplayGridlines(false);
    }

    private void packageField(XSSFSheet sheet, int row, String label, String value, XSSFCellStyle style) {
        cell(sheet, row, 0, label, textStyle);
        cell(sheet, row, 1, value, style);
    }

    private void writeGuide(XSSFSheet sheet) {
        String sheets = definition.sheets().stream().map(target -> target.name()).collect(Collectors.joining(", "));
        var lines = new ArrayList<String>(List.of(
                "# Template Soal V3 " + WorkbookV3Format.examTypeLabel(definition),
                "",
                "# Cara mengisi",
                "1. Isi nama paket, tahun, dan pemakaian di INFO_PAKET. Isinya harus sama dengan yang dipilih saat mengunggah.",
                "2. Isi soal di sheet " + sheets + ". Satu baris untuk satu soal. Subtes yang belum ada soalnya boleh dikosongkan.",
                "3. Kalau satu bacaan dipakai beberapa soal, tulis sekali di sheet BACAAN, lalu pilih kodenya di kolom Kode Bacaan.",
                "4. Lihat Cek Otomatis. OK berarti lolos. Kalau merah, perbaiki masalah yang tertulis sampai menjadi OK.",
                "5. Cocokkan lagi soal, kunci, dan pembahasan dengan sumber asli. Sistem tidak tahu apakah jawabannya benar secara materi.",
                "6. Unggah file. Kalau ada yang ditolak, unduh file perbaikannya, betulkan sel merah, lalu unggah lagi.",
                "",
                "# Aturan penting",
                "- Isi sel kuning saja. Sel abu-abu berisi rumus.",
                "- Tulis pilihan tanpa huruf di depannya: \"Rantai\", bukan \"B. Rantai\".",
                "- Awali pembahasan dengan \"Jawaban: X.\" dan samakan X dengan kunci.",
                "- Untuk soal bergambar, tulis [GAMBAR] di kolom Soal, lalu letakkan gambar PNG atau JPG di kolom Gambar Soal pada baris yang sama.",
                "- Untuk pilihan bergambar, tulis [GAMBAR] di sel pilihan, lalu letakkan gambarnya di sel itu.",
                "- Pakai Sisipkan > Gambar > Letakkan di Atas Sel. Gambar di dalam sel tidak bisa dibaca sistem.",
                "- Tulis pangkat dengan karakter seperti x\u00B2 atau x^2. Format superscript Excel tidak ikut terbaca.",
                "- Nomor yang sama pada paket yang sama dianggap revisi soal lama. Untuk soal baru, lanjutkan nomornya.",
                "- Jangan mengubah nama sheet atau judul kolom, dan jangan menggabungkan sel. Setiap subtes menampung " + (lastRow(WorkbookV3Layout.columns(definition.sheets().getFirst().name())) - 1) + " soal per file."));
        lines.addAll(lines.indexOf("# Aturan penting"), mixed()
                ? List.of("# Tipe soal dan cara menulis kunci",
                        "- Pilihan Ganda: isi pilihan A sampai E. Kunci satu huruf, contoh: D",
                        "- Pilihan Ganda Kompleks: isi 4 atau 5 pilihan. Kunci dua huruf atau lebih, dipisah koma tanpa spasi, contoh: A,C",
                        "- Benar/Salah: tulis 2 sampai 5 pernyataan mulai dari kolom Pilihan A. Kunci ditulis berurutan, contoh: Benar,Salah,Benar",
                        "- Isian Angka: kosongkan semua pilihan. Kunci berupa angka dengan koma desimal, contoh: 7 atau 37,5",
                        "- Jawaban di awal pembahasan ditulis sama persis dengan kunci, contoh: \"Jawaban: A,C. Teks menyebut ...\"",
                        "")
                : List.of("# Khusus TKP",
                        "- TKP tidak memakai kunci. Isi skor 1 sampai 5, masing-masing sekali. X pada pembahasan adalah pilihan dengan skor 5.",
                        ""));
        for (int row = 0; row < lines.size(); row++) {
            boolean heading = lines.get(row).startsWith("# ");
            cell(sheet, row, 0, heading ? lines.get(row).substring(2) : lines.get(row), heading ? headingStyle : textStyle);
        }
        sheet.setColumnWidth(0, 125 * 256);
        sheet.setDisplayGridlines(false);
    }

    private void writeExamples(XSSFSheet sheet) {
        cell(sheet, 0, 0, "Contoh pengisian. Sheet ini tidak dibaca sistem.", headingStyle);
        if (mixed()) {
            writeMixedExamples(sheet);
            return;
        }
        header(sheet, 2, CHOICE_COLUMNS);
        example(sheet, 3, List.of("1", "OK", "Pilar Negara", "", "Sila keempat Pancasila dilambangkan dengan ....", "", "Bintang", "Rantai",
                "Pohon beringin", "Kepala banteng", "Padi dan kapas", "D",
                "Jawaban: D. Sila keempat, tentang kerakyatan, dilambangkan dengan kepala banteng yang bermakna musyawarah.", "", "Mudah"));
        example(sheet, 4, List.of("2", "OK", "Bahasa Indonesia", "BC-01", "Gagasan utama teks di atas adalah ....", "",
                "Penambahan jam layanan meningkatkan kunjungan.", "Warga hanya menyukai buku pertanian.", "Perpustakaan kekurangan pengelola.",
                "Warga yang bekerja tidak suka membaca.", "Perpustakaan tutup lebih awal.", "A",
                "Jawaban: A. Teks menjelaskan jam layanan yang ditambah dan akibatnya, yaitu jumlah pengunjung naik.", "", "Sedang"));
        header(sheet, 6, SCORED_COLUMNS);
        example(sheet, 7, List.of("1", "OK", "Pelayanan Publik",
                "Menjelang jam layanan berakhir, seorang warga lansia kesulitan mengisi formulir digital. Sikap Anda adalah ....", "",
                "Memintanya kembali besok pagi.", "Memberikan brosur panduan.", "Meminta rekan lain untuk membantunya.",
                "Membantunya mengisi sebagian.", "Mendampinginya sampai formulir selesai.", "1", "2", "3", "4", "5",
                "Jawaban: E. Mendampingi sampai tuntas paling menunjukkan kepedulian dan tanggung jawab dalam pelayanan.", "Sedang"));
        for (int column = 0; column < SCORED_COLUMNS.size(); column++) {
            sheet.setColumnWidth(column, 26 * 256);
        }
        sheet.setColumnWidth(0, 8 * 256);
    }

    private void writeMixedExamples(XSSFSheet sheet) {
        header(sheet, 2, MIXED_COLUMNS);
        example(sheet, 3, List.of("1", "OK", "Penalaran Deduktif", SINGLE, "",
                "Semua peserta seminar memperoleh sertifikat. Sebagian mahasiswa adalah peserta seminar. Simpulan yang pasti benar adalah ....", "",
                "Semua mahasiswa memperoleh sertifikat.", "Sebagian mahasiswa memperoleh sertifikat.", "Semua penerima sertifikat adalah mahasiswa.",
                "Tidak ada mahasiswa yang memperoleh sertifikat.", "Semua peserta seminar adalah mahasiswa.", "B",
                "Jawaban: B. Mahasiswa yang menjadi peserta seminar pasti memperoleh sertifikat.", "", "Sedang"));
        example(sheet, 4, List.of("2", "OK", "Isi Bacaan", MULTIPLE, "BC-01",
                "Pernyataan yang sesuai dengan teks tersebut adalah .... (Jawaban benar lebih dari satu.)", "",
                "Taman saku berada di sela permukiman padat.", "Taman saku memerlukan lahan yang sangat luas.", "Taman saku membantu menyerap air hujan.",
                "Taman saku menggantikan semua taman kota.", "", "A,C",
                "Jawaban: A,C. Teks menyebut taman saku berada di sela permukiman padat dan membantu menyerap air hujan.", "", "Sedang"));
        example(sheet, 5, List.of("3", "OK", "Penalaran Kuantitatif", STATEMENTS, "",
                "Sebuah toko menjual 40 buku pada Senin, 50 buku pada Selasa, dan 35 buku pada Rabu. Tentukan Benar atau Salah untuk setiap pernyataan.", "",
                "Penjualan tertinggi terjadi pada Selasa.", "Penjualan Rabu lebih tinggi daripada Senin.", "Total penjualan tiga hari adalah 125 buku.", "", "",
                "Benar,Salah,Benar", "Jawaban: Benar,Salah,Benar. Penjualan Selasa 50 buku, Rabu lebih rendah daripada Senin, dan totalnya 125 buku.", "", "Mudah"));
        example(sheet, 6, List.of("4", "OK", "Bilangan", NUMERIC, "",
                "Sebuah mobil menempuh jarak 150 km dalam 4 jam dengan kecepatan tetap. Kecepatan mobil itu adalah ... km/jam.", "",
                "", "", "", "", "", "37,5", "Jawaban: 37,5. Kecepatan = jarak : waktu = 150 : 4 = 37,5 km/jam.", "", "Mudah"));
        sheet.setColumnWidth(0, 8 * 256);
        sheet.setColumnWidth(MIXED_COLUMNS.indexOf(KEY), 24 * 256);
    }

    private void example(XSSFSheet sheet, int row, List<String> values) {
        for (int column = 0; column < values.size(); column++) {
            cell(sheet, row, column, values.get(column), inputStyle);
        }
    }

    private void colorCheckColumn(XSSFSheet sheet, int column) {
        String cell = "$" + CellReference.convertNumToColString(column) + "2";
        var formatting = sheet.getSheetConditionalFormatting();
        var passed = formatting.createConditionalFormattingRule(cell + "=\"OK\"");
        var passedFill = passed.createPatternFormatting();
        passedFill.setFillBackgroundColor(color("C6EFCE"));
        passedFill.setFillPattern(org.apache.poi.ss.usermodel.PatternFormatting.SOLID_FOREGROUND);
        var failed = formatting.createConditionalFormattingRule("AND(" + cell + "<>\"\"," + cell + "<>\"OK\")");
        var failedFill = failed.createPatternFormatting();
        failedFill.setFillBackgroundColor(color("FFC7CE"));
        failedFill.setFillPattern(org.apache.poi.ss.usermodel.PatternFormatting.SOLID_FOREGROUND);
        var region = new CellRangeAddress[] {new CellRangeAddress(1, sheet.getLastRowNum(), column, column)};
        formatting.addConditionalFormatting(region, passed, failed);
    }

    private void pick(XSSFSheet sheet, int column, String source, String message) {
        pick(sheet, 1, sheet.getLastRowNum(), column, source, message);
    }

    private void pick(XSSFSheet sheet, int firstRow, int lastRow, int column, String source, String message) {
        var helper = sheet.getDataValidationHelper();
        var validation = helper.createValidation(helper.createFormulaListConstraint(source),
                new CellRangeAddressList(firstRow, lastRow, column, column));
        validation.setErrorStyle(DataValidation.ErrorStyle.STOP);
        validation.createErrorBox("Isian tidak sesuai", message);
        validation.setShowErrorBox(true);
        validation.setEmptyCellAllowed(true);
        sheet.addValidationData(validation);
    }

    private void header(XSSFSheet sheet, int row, List<String> titles) {
        for (int column = 0; column < titles.size(); column++) {
            cell(sheet, row, column, titles.get(column), headerStyle);
            String title = titles.get(column);
            int width = title.startsWith(SCORE) ? 7 : WIDTHS.getOrDefault(title, 26);
            sheet.setColumnWidth(column, width * 256);
        }
        sheet.getRow(row).setHeightInPoints(32);
    }

    private static void cell(XSSFSheet sheet, int row, int column, String value, XSSFCellStyle style) {
        var line = sheet.getRow(row) == null ? sheet.createRow(row) : sheet.getRow(row);
        var cell = line.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private static void formula(Row row, int column, String template, XSSFCellStyle style) {
        var cell = row.createCell(column);
        cell.setCellFormula(template.replace("{r}", String.valueOf(row.getRowNum() + 1)));
        cell.setCellStyle(style);
    }

    private static int lastRow(List<String> columns) {
        return columns.contains(TYPE) ? LAST_MIXED_QUESTION_ROW : LAST_QUESTION_ROW;
    }

    private static String topicList(String sheetName) {
        return TOPIC + " " + sheetName;
    }

    private static String letter(List<String> columns, String name) {
        return CellReference.convertNumToColString(columns.indexOf(name));
    }

    private static String at(List<String> columns, String name) {
        return letter(columns, name) + "{r}";
    }

    private static String span(List<String> columns, String first, String last) {
        return at(columns, first) + ":" + at(columns, last);
    }

    private static String range(String name, List<String> columns) {
        String letter = letter(columns, name);
        return "$" + letter + "$2:$" + letter + "$" + lastRow(columns);
    }

    private XSSFFont font(String color, int size, boolean bold) {
        var font = workbook.createFont();
        font.setFontName("Arial");
        font.setFontHeightInPoints((short) size);
        font.setBold(bold);
        font.setColor(color(color));
        return font;
    }

    private XSSFCellStyle plain(XSSFFont font) {
        var style = workbook.createCellStyle();
        style.setFont(font);
        style.setWrapText(true);
        style.setVerticalAlignment(VerticalAlignment.TOP);
        return style;
    }

    private XSSFCellStyle style(String fill, XSSFFont font) {
        var style = plain(font);
        style.setFillForegroundColor(color(fill));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setTopBorderColor(color(BORDER));
        style.setBottomBorderColor(color(BORDER));
        style.setLeftBorderColor(color(BORDER));
        style.setRightBorderColor(color(BORDER));
        return style;
    }

    private static XSSFColor color(String hex) {
        int value = Integer.parseInt(hex, 16);
        return new XSSFColor(new byte[] {(byte) (value >> 16), (byte) (value >> 8), (byte) value});
    }
}
