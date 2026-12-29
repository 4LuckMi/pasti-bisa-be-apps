package com.pasti_bisa.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class TkaTemplateV3IntegrationTests extends WorkbookV3TestSupport {
    private static final String TOPIC = "Bilangan Real";
    private static final String[] SUBJECTS = {"BAHASA_INDONESIA", "MATEMATIKA", "BAHASA_INGGRIS"};

    TkaTemplateV3IntegrationTests() {
        super("SEKOLAH", "TKA_SMA");
    }

    private static List<String> column(XSSFSheet sheet, String title) {
        var values = new ArrayList<String>();
        for (var cell : sheet.getRow(0)) {
            if (cell.getStringCellValue().equals(title)) {
                for (int row = 1; sheet.getRow(row) != null && sheet.getRow(row).getCell(cell.getColumnIndex()) != null; row++) {
                    values.add(sheet.getRow(row).getCell(cell.getColumnIndex()).getStringCellValue());
                }
            }
        }
        return values;
    }

    @Test
    void templateHasThreeCompulsorySubjectsAndNoNumericType() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        assertThat(template(staff).get("schemaVersion").asInt()).isEqualTo(3);
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(fill(staff, "Paket TKA", ignored -> {})))) {
            var names = new ArrayList<String>();
            workbook.forEach(sheet -> names.add(sheet.getSheetName()));
            assertThat(names).containsExactly("PETUNJUK", "INFO_PAKET", "CONTOH", "BAHASA_INDONESIA", "MATEMATIKA", "BAHASA_INGGRIS", "BACAAN", "DAFTAR_PILIHAN");
            assertThat(workbook.getSheet("INFO_PAKET").getRow(2).getCell(1).getStringCellValue()).isEqualTo("SEKOLAH - TKA_SMA");
            var choices = workbook.getSheet("DAFTAR_PILIHAN");
            assertThat(column(choices, "Tipe Soal")).containsExactly("Pilihan Ganda", "Pilihan Ganda Kompleks", "Benar/Salah");
            assertThat(column(choices, "Topik MATEMATIKA")).hasSize(10).contains("Barisan dan Deret", "Perbandingan Trigonometri");
            assertThat(column(choices, "Topik BAHASA_INGGRIS")).containsExactlyInAnyOrder("Pemahaman Tekstual", "Pemahaman Inferensial", "Evaluasi dan Apresiasi");
            for (String subject : SUBJECTS) {
                assertThat(workbook.getSheet(subject).getRow(0).getCell(3).getStringCellValue()).isEqualTo("Tipe Soal");
                // Excel menolak rumus yang lebih panjang dari 8.192 karakter.
                assertThat(workbook.getSheet(subject).getRow(200).getCell(1).getCellFormula().length()).isLessThan(8000);
            }
            for (String sheet : List.of("PETUNJUK", "CONTOH")) {
                workbook.getSheet(sheet).forEach(row -> row.forEach(cell -> assertThat(cell.getStringCellValue()).doesNotContain("Isian Angka")));
            }
        }
    }

    @Test
    void oneSubjectCanBeUploadedPublishedAndScored() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        String title = title("Paket TKA");
        var batch = staff.process(title, fill(staff, title, workbook -> {
            typedQuestion(workbook, "MATEMATIKA", 2, TOPIC, "Pilihan Ganda", "Bilangan genap di antara pilihan ini adalah ....", List.of("1", "3", "5", "8", "9"), "D");
            typedQuestion(workbook, "MATEMATIKA", 3, TOPIC, "Pilihan Ganda Kompleks", "Bilangan ganjil di antara pilihan ini adalah ....", List.of("1", "2", "3", "4"), "A,C");
            typedQuestion(workbook, "MATEMATIKA", 4, TOPIC, "Benar/Salah", "Tentukan Benar atau Salah untuk setiap pernyataan.",
                    List.of("Tujuh adalah bilangan prima.", "Sembilan adalah bilangan prima.", "Empat adalah bilangan genap."), "Benar,Salah,Benar");
        }));
        var candidates = staff.candidates(batch);
        assertThat(batch.get("status").asString()).as(candidates.toString()).isEqualTo("READY");
        assertThat(batch.get("sheets")).hasSize(1);
        publish(staff, batch);

        String topic = candidates.getFirst().get("topicId").asString();
        assertThat(practice(topic, 3, question -> answer(question, true))).isEqualTo(100);
        assertThat(practice(topic, 3, question -> answer(question, false))).isEqualTo(0);
    }

    private static Map<String, Object> answer(JsonNode question, boolean right) {
        return switch (question.get("answerType").asString()) {
            case "SINGLE_CHOICE" -> Map.of("selectedOptionId", optionIds(question, right ? "D" : "A").getFirst());
            case "MULTIPLE_CHOICE_EXACT" -> Map.of("selectedOptionIds", right ? optionIds(question, "A", "C") : optionIds(question, "A", "B"));
            default -> Map.of("response", Map.of("A", right, "B", false, "C", true));
        };
    }

    @Test
    void numericQuestionsAreRefusedInTheFileAndOnTheWeb() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        String title = title("Paket TKA salah");
        var batch = staff.process(title, fill(staff, title, workbook -> {
            typedQuestion(workbook, "MATEMATIKA", 2, TOPIC, "Isian Angka", "Hasil dari 150 dibagi 4 adalah ....", List.of(), "37,5");
            typedQuestion(workbook, "BAHASA_INDONESIA", 2, "Pemahaman Tekstual", "Pilihan Ganda", "Gagasan utama teks tersebut adalah ....",
                    List.of("satu", "dua", "tiga", "empat", "lima"), "D");
            typedQuestion(workbook, "BAHASA_INGGRIS", 2, "Pemahaman Tekstual", "Pilihan Ganda", "Which word has the closest meaning to quick?",
                    List.of("slow", "late", "calm", "fast", "weak"), "D");
        }));
        var byRow = new HashMap<String, JsonNode>();
        staff.candidates(batch).forEach(row -> byRow.put(row.get("sheetName").asString(), row));
        assertThat(codes(byRow.get("MATEMATIKA"))).contains("QUESTION_TYPE_REQUIRED");
        assertThat(codes(byRow.get("BAHASA_INDONESIA"))).containsExactly("PASSAGE_REQUIRED");
        assertThat(codes(byRow.get("BAHASA_INGGRIS"))).isEmpty();

        var valid = byRow.get("BAHASA_INGGRIS");
        var numeric = Map.of("stemText", "How many players are in a football team?", "options", List.of(), "shuffleAllowed", false, "images", List.of(),
                "explanation", "Jawaban: 11. A football team has eleven players on the field.",
                "answerType", "NUMERIC_SHORT_ANSWER", "answerPayload", Map.of("value", 11, "tolerance", 0));
        var correction = Map.of("sourceItemCode", "1", "topicId", valid.get("topicId").asString(), "difficulty", "EASY", "content", numeric);
        String path = "/staff/workbook-imports/" + batch.get("id").asString() + "/candidates/" + valid.get("id").asString();
        assertThat(codes(staff.send("PATCH", path, correction, 200))).containsExactly("QUESTION_TYPE_REQUIRED");
    }

    @Test
    void unusedOldSchoolExamIsHidden() {
        assertThat(jdbc.queryForObject("""
            SELECT e.active FROM exam_type e JOIN exam_category c ON c.id=e.category_id WHERE c.code='SEKOLAH' AND e.code='SMA_XII'
            """, Boolean.class)).isFalse();
    }
}
