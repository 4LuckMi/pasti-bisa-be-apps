package com.pasti_bisa.backend.modules.content.adapter.out.excel;

import static com.pasti_bisa.backend.modules.content.adapter.out.excel.WorkbookV3Layout.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.util.NumberToTextConverter;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import com.pasti_bisa.backend.modules.content.adapter.out.excel.WorkbookImageReader.RowImages;
import com.pasti_bisa.backend.modules.content.application.WorkbookParser.TemplateWorkbookV2;
import com.pasti_bisa.backend.modules.content.application.WorkbookV3Format.PackageInfo;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.*;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.*;
import com.pasti_bisa.backend.modules.content.domain.SkdContentRules;
import com.pasti_bisa.backend.modules.content.domain.SnbtContentRules;
import com.pasti_bisa.backend.modules.content.domain.WorkbookSheetKind;
import com.pasti_bisa.backend.shared.web.BusinessException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

/** Membaca template V3. Masalah isi dicatat per baris, masalah struktur menghentikan seluruh file. */
final class WorkbookV3Reader {
    private static final int MAX_ROWS = 2000;
    private static final int MAX_PICTURES = 500;
    private static final int MAX_QUESTION_IMAGES = 20;
    private static final int MAX_TEXT = 20000;

    private final XSSFWorkbook workbook;
    private final DataFormatter formatter = new DataFormatter(Locale.ROOT);
    private final Set<UUID> attachedPassageImages = new HashSet<>();
    private int rowCount;
    private int pictureCount;

    private record Passage(String text, List<QuestionImage> images, Map<UUID, ParsedImage> files, List<String> errors) {}

    private record RowText(Map<String, String> values, Set<String> errors) {
        String get(String column) {
            return values.getOrDefault(column, "");
        }
    }

    /** Huruf yang benar untuk soal pilihan, atau payload untuk Benar/Salah dan Isian Angka. */
    private record Answer(String type, Set<String> letters, JsonNode payload) {}

    WorkbookV3Reader(XSSFWorkbook workbook) {
        this.workbook = workbook;
    }

    PackageInfo packageInfo() {
        var sheet = workbook.getSheet(PACKAGE);
        if (sheet == null) {
            throw invalid("TEMPLATE_METADATA_MISMATCH", "Sheet INFO_PAKET tidak ditemukan. Unduh dan pakai template V3 terbaru.");
        }
        var values = new HashMap<String, String>();
        for (Row row : sheet) {
            Cell value = row.getCell(1);
            if (value == null || value.getCellType() == CellType.FORMULA) {
                continue;
            }
            values.putIfAbsent(text(row.getCell(0)).toLowerCase(Locale.ROOT), text(value));
        }
        return new PackageInfo(
                values.getOrDefault(LABEL_EXAM.toLowerCase(Locale.ROOT), ""),
                values.getOrDefault(LABEL_TITLE.toLowerCase(Locale.ROOT), ""),
                values.getOrDefault(LABEL_YEAR.toLowerCase(Locale.ROOT), ""),
                fromLabel(USAGES, values.getOrDefault(LABEL_USAGE.toLowerCase(Locale.ROOT), "")),
                values.getOrDefault(LABEL_VERSION.toLowerCase(Locale.ROOT), ""));
    }

    List<ParsedSheet> read(TemplateWorkbookV2 definition) {
        checkSheets(definition);
        var passages = passages();
        var result = new ArrayList<ParsedSheet>();
        for (int position = 0; position < definition.sheets().size(); position++) {
            var target = definition.sheets().get(position);
            var sheet = workbook.getSheet(target.name());
            if (sheet == null) {
                continue;
            }
            var topics = definition.topics().stream()
                    .filter(topic -> topic.subtestId().equals(target.subtestId()))
                    .collect(Collectors.toMap(topic -> SkdContentRules.normalize(topic.name()), topic -> topic.code(), (first, second) -> first));
            var rows = questions(sheet, topics, passages);
            if (!rows.isEmpty()) {
                result.add(new ParsedSheet(target.name(), position, rows));
            }
        }
        if (result.isEmpty()) {
            throw invalid("EMPTY_SHEET", "Belum ada soal di file ini.");
        }
        return result;
    }

    private void checkSheets(TemplateWorkbookV2 definition) {
        var expected = definition.sheets().stream().map(TemplateSheet::name).toList();
        for (int index = 0; index < workbook.getNumberOfSheets(); index++) {
            String name = workbook.getSheetName(index);
            if (SYSTEM_SHEETS.contains(name)) {
                continue;
            }
            if (!expected.contains(name)) {
                throw invalid("SHEET_MAPPING_MISMATCH", "Sheet \"" + name + "\" tidak dikenal. Sheet soal hanya " + String.join(", ", expected) + ".");
            }
            if (workbook.isSheetHidden(index) || workbook.isSheetVeryHidden(index)) {
                throw invalid("SHEET_MAPPING_MISMATCH", "Sheet \"" + name + "\" disembunyikan. Tampilkan dulu agar isinya bisa diperiksa.");
            }
        }
    }

    private Map<String, Integer> header(XSSFSheet sheet, Collection<String> known, Collection<String> required) {
        if (sheet.getNumMergedRegions() > 0) {
            throw invalid("UNSUPPORTED_WORKBOOK", "Sheet " + sheet.getSheetName() + ": pisahkan sel gabungan di "
                    + sheet.getMergedRegion(0).formatAsString() + ".");
        }
        var columns = new LinkedHashMap<String, Integer>();
        Row row = sheet.getRow(0);
        if (row != null) {
            for (Cell cell : row) {
                String title = text(cell).replaceAll("\\s+", " ");
                if (title.isEmpty()) {
                    continue;
                }
                String column = known.stream().filter(name -> name.equalsIgnoreCase(title)).findFirst().orElseThrow(() ->
                        invalid("INVALID_HEADERS", "Sheet " + sheet.getSheetName() + ": kolom \"" + title + "\" tidak dikenal."));
                if (columns.putIfAbsent(column, cell.getColumnIndex()) != null) {
                    throw invalid("INVALID_HEADERS", "Sheet " + sheet.getSheetName() + ": kolom \"" + title + "\" ada dua.");
                }
            }
        }
        for (String column : required) {
            if (!columns.containsKey(column)) {
                throw invalid("INVALID_HEADERS", "Sheet " + sheet.getSheetName() + ": kolom \"" + column + "\" tidak ada di baris 1.");
            }
        }
        return columns;
    }

    private Map<Integer, RowImages> pictures(XSSFSheet sheet, Map<String, Integer> columns) {
        var targets = new HashMap<String, Integer>();
        put(targets, "question_text", columns.getOrDefault(STEM, columns.get(PASSAGE_TEXT)));
        put(targets, "question_image", columns.getOrDefault(STEM_IMAGE, columns.get(PASSAGE_IMAGE)));
        put(targets, "explanation", columns.get(EXPLANATION));
        put(targets, "explanation_image", columns.get(EXPLANATION_IMAGE));
        for (String letter : LETTERS) {
            put(targets, "option_" + letter.toLowerCase(Locale.ROOT), columns.get(OPTION + letter));
        }
        Map<Integer, RowImages> pictures;
        try {
            pictures = WorkbookImageReader.read(sheet, targets);
        } catch (BusinessException exception) {
            throw invalid(exception.code(), "Gambar di sheet " + sheet.getSheetName() + " " + exception.details().getOrDefault("cell", "") + ": "
                    + pictureProblem(exception.code()));
        }
        pictureCount += pictures.values().stream().mapToInt(images -> images.references().size()).sum();
        if (pictureCount > MAX_PICTURES) {
            throw invalid("WORKBOOK_LIMIT", "Satu file menampung paling banyak " + MAX_PICTURES + " gambar.");
        }
        return pictures;
    }

    private static String pictureProblem(String code) {
        return switch (code) {
            case "UNSUPPORTED_DRAWING" -> "ada bentuk, kotak teks, atau grafik Excel. Ganti dengan gambar PNG atau JPG.";
            case "IMAGE_ANCHOR_INVALID" -> "letakkan di kolom gambar, soal, pilihan, atau pembahasan pada baris soalnya.";
            case "IMAGE_FORMAT" -> "pakai format PNG atau JPG.";
            case "IMAGE_LIMIT" -> "ukurannya lebih dari 4 MB, perkecil dulu.";
            case "INVALID_IMAGE" -> "file gambar rusak atau resolusinya terlalu besar.";
            default -> "jumlah gambarnya terlalu banyak.";
        };
    }

    private static void put(Map<String, Integer> targets, String key, Integer column) {
        if (column != null) {
            targets.put(key, column);
        }
    }

    private Map<String, Passage> passages() {
        var sheet = workbook.getSheet(PASSAGES);
        if (sheet == null) {
            return Map.of();
        }
        var columns = header(sheet, PASSAGE_COLUMNS, List.of(PASSAGE, PASSAGE_TEXT));
        var pictures = pictures(sheet, columns);
        var files = pictures.values().stream()
                .flatMap(images -> images.files().stream())
                .collect(Collectors.toMap(ParsedImage::id, image -> image));
        var result = new HashMap<String, Passage>();
        for (Row row : sheet) {
            if (row.getRowNum() == 0) {
                continue;
            }
            var content = rowText(row, columns);
            String code = SkdContentRules.normalize(content.get(PASSAGE));
            if (code.isEmpty()) {
                continue;
            }
            var images = pictures.containsKey(row.getRowNum()) ? pictures.get(row.getRowNum()).references() : List.<QuestionImage>of();
            var passage = new Passage(withoutMarker(content.get(PASSAGE_TEXT)), images, files, passageErrors(content, images));
            var duplicate = result.putIfAbsent(code, passage);
            if (duplicate != null) {
                duplicate.errors().add("PASSAGE_CODE_DUPLICATE");
            }
        }
        return result;
    }

    private static List<String> passageErrors(RowText content, List<QuestionImage> images) {
        String text = content.get(PASSAGE_TEXT);
        var errors = new ArrayList<String>();
        if (!content.errors().isEmpty()) {
            errors.add("PASSAGE_CELL_INVALID");
        }
        if (text.isEmpty() && images.isEmpty()) {
            errors.add("PASSAGE_EMPTY");
        }
        if (SkdContentRules.hasScanSymbol(text)) {
            errors.add("PASSAGE_SCAN_SYMBOLS");
        }
        if (hasMarker(text) && images.isEmpty()) {
            errors.add("PASSAGE_IMAGE_MISSING");
        }
        if (!hasMarker(text) && !images.isEmpty()) {
            errors.add("PASSAGE_IMAGE_MARKER_MISSING");
        }
        return errors;
    }

    private List<ParsedRow> questions(XSSFSheet sheet, Map<String, String> topics, Map<String, Passage> passages) {
        var kind = WorkbookSheetKind.of(sheet.getSheetName());
        var template = WorkbookV3Layout.columns(sheet.getSheetName());
        var known = new LinkedHashSet<>(template);
        known.add(SYSTEM_NOTE);
        var columns = header(sheet, known, template.stream()
                .filter(column -> !IGNORED_COLUMNS.contains(column) && !column.equals(STEM_IMAGE) && !column.equals(EXPLANATION_IMAGE))
                .toList());
        var pictures = pictures(sheet, columns);
        var texts = new LinkedHashMap<Integer, RowText>();
        for (Row row : sheet) {
            if (row.getRowNum() == 0) {
                continue;
            }
            var content = rowText(row, columns);
            boolean filled = !content.errors().isEmpty() || content.values().entrySet().stream()
                    .anyMatch(entry -> !entry.getKey().equals(NUMBER) && !entry.getValue().isEmpty());
            if (filled) {
                texts.put(row.getRowNum(), content);
            }
        }
        // Gambar yang meleset ke baris kosong tetap dilaporkan sebagai baris bermasalah.
        pictures.keySet().stream().sorted().forEach(row -> texts.computeIfAbsent(row, key -> new RowText(Map.of(), new LinkedHashSet<>())));
        rowCount += texts.size();
        if (rowCount > MAX_ROWS) {
            throw invalid("WORKBOOK_LIMIT", "Satu file menampung paling banyak " + MAX_ROWS + " soal.");
        }
        var occurrences = texts.values().stream().collect(Collectors.groupingBy(WorkbookV3Reader::identity, Collectors.counting()));
        return texts.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(entry -> {
            var content = entry.getValue();
            if (occurrences.get(identity(content)) > 1 && comparable(content)) {
                content.errors().add("DUPLICATE_QUESTION_TEXT");
            }
            return question(entry.getKey(), content, pictures.get(entry.getKey()), kind, topics, passages);
        }).toList();
    }

    private ParsedRow question(int rowIndex, RowText content, RowImages pictures, WorkbookSheetKind kind,
            Map<String, String> topics, Map<String, Passage> passages) {
        var errors = new LinkedHashSet<String>();
        List<QuestionImage> images = pictures == null ? List.of() : pictures.references();
        var files = new ArrayList<ParsedImage>(pictures == null ? List.of() : pictures.files());

        String code = content.get(NUMBER);
        if (!code.matches("[A-Za-z0-9][A-Za-z0-9_.-]{0,79}")) {
            errors.add("INVALID_QUESTION_CODE");
            code = code.substring(0, Math.min(80, code.length()));
        }
        String topicCode = topics.get(SkdContentRules.normalize(content.get(TOPIC)));
        boolean hasTopic = !content.get(TOPIC).isEmpty();
        if (hasTopic && topicCode == null) {
            errors.add("TOPIC_UNKNOWN");
        }
        String difficulty = fromLabel(DIFFICULTIES, content.get(DIFFICULTY));
        if (difficulty.isEmpty()) {
            errors.add("INVALID_DIFFICULTY");
            difficulty = null;
        }
        errors.addAll(content.errors());

        String rawStem = content.get(STEM);
        checkImages(content, images, errors);
        var answer = answer(content, images, kind, errors);
        var question = new QuestionContent(withoutMarker(rawStem), options(content, images, kind, answer),
                withoutMarker(content.get(EXPLANATION)), false, images, answer.type(), answer.payload());
        errors.addAll(kind.errors(question.toDomain(), hasTopic));

        String passageCode = SkdContentRules.normalize(content.get(PASSAGE));
        if (!passageCode.isEmpty()) {
            var passage = passages.get(passageCode);
            if (passage == null) {
                errors.add("PASSAGE_UNKNOWN");
            } else {
                errors.addAll(passage.errors());
                question = withPassage(question, passage, errors);
                attachPassageFiles(passage, files);
            }
        } else if (kind.mentionsMissingPassage(rawStem)) {
            errors.add("PASSAGE_REQUIRED");
        }
        return new ParsedRow(rowIndex + 1, code, null, topicCode, difficulty, question, List.copyOf(errors), List.copyOf(files));
    }

    private static void checkImages(RowText content, List<QuestionImage> images, Set<String> errors) {
        String stem = content.get(STEM);
        boolean stemImage = images.stream().anyMatch(image -> image.target().equals("STEM"));
        if (hasMarker(stem) && !stemImage) {
            errors.add("STEM_IMAGE_MISSING");
        }
        boolean mentioned = content.get(PASSAGE).isEmpty() && SkdContentRules.mentionsImage(stem);
        if (!hasMarker(stem) && (stemImage || mentioned)) {
            errors.add("STEM_IMAGE_MARKER_MISSING");
        }
        for (String letter : LETTERS) {
            boolean marked = hasMarker(content.get(OPTION + letter));
            boolean placed = hasOptionImage(images, letter);
            if (marked && !placed) {
                errors.add("OPTION_IMAGE_MISSING");
            }
            if (!marked && placed) {
                errors.add("OPTION_IMAGE_MARKER_MISSING");
            }
        }
        if (hasMarker(content.get(EXPLANATION)) && images.stream().noneMatch(image -> image.target().equals("EXPLANATION"))) {
            errors.add("EXPLANATION_IMAGE_MISSING");
        }
    }

    private static Answer answer(RowText content, List<QuestionImage> images, WorkbookSheetKind kind, Set<String> errors) {
        String key = content.get(KEY);
        if (!kind.choosesType()) {
            return new Answer("SINGLE_CHOICE", Set.of(key.toUpperCase(Locale.ROOT)), null);
        }
        String type = fromLabel(questionTypes(kind), content.get(TYPE));
        if (type.isEmpty()) {
            errors.add("QUESTION_TYPE_REQUIRED");
            type = "SINGLE_CHOICE";
        }
        var filled = LETTERS.stream().filter(letter -> hasOption(content, images, letter)).toList();
        return switch (type) {
            case "TRUE_FALSE_MATRIX" -> new Answer(type, Set.of(), statementKey(filled, SnbtContentRules.truths(key)));
            case "NUMERIC_SHORT_ANSWER" -> new Answer(type, Set.of(), numericKey(key));
            default -> {
                var letters = SnbtContentRules.letters(key);
                if (!filled.containsAll(letters)) {
                    errors.add("KEY_OPTION_EMPTY");
                }
                yield new Answer(type, letters, null);
            }
        };
    }

    /** Jumlah Benar/Salah harus sama dengan jumlah pernyataan. */
    private static JsonNode statementKey(List<String> statements, List<Boolean> truths) {
        if (truths.size() != statements.size()) {
            return null;
        }
        var payload = JsonNodeFactory.instance.objectNode();
        for (int index = 0; index < truths.size(); index++) {
            payload.put(statements.get(index), truths.get(index));
        }
        return payload;
    }

    private static JsonNode numericKey(String key) {
        var value = SnbtContentRules.number(key);
        return value.isEmpty() ? null : JsonNodeFactory.instance.objectNode().put("value", value.get()).put("tolerance", BigDecimal.ZERO);
    }

    private static boolean hasOption(RowText content, List<QuestionImage> images, String letter) {
        return !content.get(OPTION + letter).isEmpty() || hasOptionImage(images, letter);
    }

    private static List<OptionDraft> options(RowText content, List<QuestionImage> images, WorkbookSheetKind kind, Answer answer) {
        var options = new ArrayList<OptionDraft>();
        for (String letter : LETTERS) {
            if (!hasOption(content, images, letter)) {
                continue;
            }
            String raw = content.get(OPTION + letter);
            boolean image = hasOptionImage(images, letter);
            String text = hasMarker(raw) && !image ? "[Gambar pilihan " + letter + " belum ada]" : withoutMarker(raw);
            BigDecimal weight;
            boolean correct;
            if (kind == WorkbookSheetKind.SCORED) {
                String score = content.get(SCORE + letter);
                weight = score.matches("[1-5]") ? new BigDecimal(score) : BigDecimal.ZERO;
                correct = score.equals("5");
            } else {
                correct = answer.payload() == null ? answer.letters().contains(letter) : answer.payload().path(letter).asBoolean(false);
                BigDecimal key = kind == WorkbookSheetKind.SINGLE_KEY ? SkdContentRules.KEY_SCORE : BigDecimal.ONE;
                weight = correct ? key : BigDecimal.ZERO;
            }
            options.add(new OptionDraft(letter, text, correct, weight));
        }
        return options;
    }

    private static boolean hasOptionImage(List<QuestionImage> images, String letter) {
        return images.stream().anyMatch(image -> image.target().equals("OPTION") && letter.equals(image.optionCode()));
    }

    /** Bacaan disalin ke setiap soal supaya soal tetap utuh saat diacak atau dipakai di paket lain. */
    private static QuestionContent withPassage(QuestionContent question, Passage passage, Set<String> errors) {
        String stem = (passage.text() + "\n\n" + question.stemText()).strip();
        if (stem.length() > MAX_TEXT) {
            errors.add("STEM_TOO_LONG");
        }
        var images = new ArrayList<QuestionImage>();
        for (var image : passage.images()) {
            images.add(new QuestionImage(image.fileId(), image.target(), image.optionCode(), images.size()));
        }
        for (var image : question.images()) {
            images.add(new QuestionImage(image.fileId(), image.target(), image.optionCode(), images.size()));
        }
        if (images.size() > MAX_QUESTION_IMAGES) {
            errors.add("IMAGE_LIMIT");
        }
        return new QuestionContent(stem, question.options(), question.explanation(), question.shuffleAllowed(),
                images.subList(0, Math.min(MAX_QUESTION_IMAGES, images.size())), question.answerType(), question.answerPayload(),
                passage.text().strip());
    }

    /** Satu file gambar hanya disimpan sekali walaupun bacaannya dipakai banyak soal. */
    private void attachPassageFiles(Passage passage, List<ParsedImage> files) {
        for (var image : passage.images()) {
            if (attachedPassageImages.add(image.fileId())) {
                files.add(passage.files().get(image.fileId()));
            }
        }
    }

    private static boolean comparable(RowText content) {
        return !content.get(STEM).isEmpty() && content.values().values().stream().noneMatch(WorkbookV3Layout::hasMarker);
    }

    private static List<String> identity(RowText content) {
        var parts = new ArrayList<String>();
        parts.add(SkdContentRules.normalize(content.get(STEM)));
        parts.add(SkdContentRules.normalize(content.get(PASSAGE)));
        LETTERS.forEach(letter -> parts.add(content.get(OPTION + letter)));
        return parts;
    }

    private RowText rowText(Row row, Map<String, Integer> columns) {
        var names = new HashMap<Integer, String>();
        columns.forEach((name, index) -> names.put(index, name));
        var values = new HashMap<String, String>();
        var errors = new LinkedHashSet<String>();
        for (Cell cell : row) {
            String column = names.get(cell.getColumnIndex());
            if (column != null && IGNORED_COLUMNS.contains(column)) {
                continue;
            }
            var issues = cellIssues(cell);
            if (cell.getCellType() == CellType.FORMULA || cell.getCellType() == CellType.ERROR) {
                errors.addAll(issues);
                continue;
            }
            String value = KEY.equals(column) ? keyText(cell) : text(cell);
            if (value.isEmpty()) {
                continue;
            }
            if (column == null) {
                errors.add("UNMAPPED_CELL");
                continue;
            }
            errors.addAll(issues);
            if (value.length() > MAX_TEXT) {
                errors.add("CELL_TOO_LONG");
                value = value.substring(0, MAX_TEXT);
            }
            values.put(column, value);
        }
        return new RowText(values, errors);
    }

    /** Kunci yang tersimpan sebagai angka Excel ditulis dengan koma desimal, sama seperti yang dilihat staff. */
    private String keyText(Cell cell) {
        if (cell.getCellType() != CellType.NUMERIC || DateUtil.isCellDateFormatted(cell)) {
            return text(cell);
        }
        return NumberToTextConverter.toText(cell.getNumericCellValue()).replace('.', ',');
    }

    private String text(Cell cell) {
        return cell == null ? "" : formatter.formatCellValue(cell).replace("\r\n", "\n").replace('\u00A0', ' ').strip();
    }

    private static String withoutMarker(String text) {
        return text.replaceAll("(?i)[ \\t]*\\[GAMBAR][ \\t]*", " ").strip();
    }

    private static BusinessException invalid(String code, String message) {
        return new BusinessException(400, code, message);
    }
}
