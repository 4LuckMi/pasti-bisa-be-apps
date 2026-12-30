package com.pasti_bisa.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class SnbtTemplateV3IntegrationTests extends WorkbookV3TestSupport {
    private static final String TOPIC = "Penalaran Kuantitatif";

    SnbtTemplateV3IntegrationTests() {
        super("UTBK", "SNBT");
    }

    private static void fourTypes(XSSFWorkbook workbook) {
        typedQuestion(workbook, "PU", 2, TOPIC, "Pilihan Ganda", "Bilangan genap di antara pilihan ini adalah ....", List.of("1", "3", "5", "8", "9"), "D");
        typedQuestion(workbook, "PU", 3, TOPIC, "Pilihan Ganda Kompleks", "Bilangan ganjil di antara pilihan ini adalah ....", List.of("1", "2", "3", "4"), "A,C");
        typedQuestion(workbook, "PU", 4, TOPIC, "Benar/Salah", "Tentukan Benar atau Salah untuk setiap pernyataan.",
                List.of("Tujuh adalah bilangan prima.", "Sembilan adalah bilangan prima.", "Empat adalah bilangan genap."), "Benar,Salah,Benar");
        typedQuestion(workbook, "PU", 5, TOPIC, "Isian Angka", "Hasil dari 150 dibagi 4 adalah ....", List.of(), "37,5");
    }

    @Test
    void latestSnbtTemplateIsV3WithSevenSheets() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        assertThat(template(staff).get("schemaVersion").asInt()).isEqualTo(3);
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(fill(staff, "Paket SNBT", ignored -> {})))) {
            var names = new ArrayList<String>();
            workbook.forEach(sheet -> names.add(sheet.getSheetName()));
            assertThat(names).containsExactly("PETUNJUK", "INFO_PAKET", "CONTOH", "PU", "PPU", "PBM", "PK", "LBI", "LBE", "PM", "BACAAN", "DAFTAR_PILIHAN");
            assertThat(workbook.getSheet("INFO_PAKET").getRow(2).getCell(1).getStringCellValue()).isEqualTo("UTBK - SNBT");
            for (String sheet : names.subList(3, 10)) {
                assertThat(workbook.getSheet(sheet).getRow(0).getCell(3).getStringCellValue()).isEqualTo("Tipe Soal");
                // Excel menolak rumus yang lebih panjang dari 8.192 karakter.
                assertThat(workbook.getSheet(sheet).getRow(200).getCell(1).getCellFormula().length()).isLessThan(8000);
            }
        }
    }

    @Test
    void everyQuestionTypeIsPublishedAndScored() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        String title = title("Paket SNBT");
        var batch = staff.process(title, fill(staff, title, workbook -> {
            fourTypes(workbook);
            put(workbook, "BACAAN", 2, "BC-01", "A best before date tells consumers about quality, not safety.");
            typedQuestion(workbook, "LBE", 2, "Menafsirkan Isi", "Benar/Salah", "Decide whether each statement about the passage is true.",
                    List.of("The date is about safety.", "The date is about price."), "Salah,Salah");
            set(workbook, "LBE", "E2", "BC-01");
        }));
        var candidates = staff.candidates(batch);
        assertThat(batch.get("status").asString()).as(candidates.toString()).isEqualTo("READY");
        assertThat(candidates).extracting(row -> row.get("extractedContent").get("answerType").asString())
                .containsExactly("SINGLE_CHOICE", "MULTIPLE_CHOICE_EXACT", "TRUE_FALSE_MATRIX", "NUMERIC_SHORT_ANSWER", "TRUE_FALSE_MATRIX");
        // Kunci tetap ada setelah bacaan digabungkan ke soal.
        assertThat(candidates.get(4).get("extractedContent").get("answerPayload").get("B").asBoolean(true)).isFalse();
        assertThat(candidates.get(4).get("extractedContent").get("stemText").asString()).startsWith("A best before date");
        assertThat(candidates.get(4).get("extractedContent").get("passage").asString()).startsWith("A best before date");
        assertThat(candidates.get(0).get("extractedContent").get("passage").isNull()).isTrue();

        publish(staff, batch);

        String topic = candidates.getFirst().get("topicId").asString();
        assertThat(practice(topic, 4, question -> answer(question, true))).isEqualTo(100);
        assertThat(practice(topic, 4, question -> answer(question, false))).isEqualTo(0);
        // Semua pernyataan bernilai salah tetap soal yang sah.
        String allFalse = candidates.get(4).get("topicId").asString();
        assertThat(practice(allFalse, 1, question -> {
            // Siswa menerima bacaan terpisah dari pertanyaannya.
            assertThat(question.get("passage").get("text").asString()).startsWith("A best before date");
            assertThat(question.get("stem").get("text").asString()).startsWith("Decide whether");
            assertThat(question.get("stem").has("passage")).isFalse();
            return answer(question, true);
        })).isEqualTo(100);
    }

    private static Map<String, Object> answer(JsonNode question, boolean right) {
        return switch (question.get("answerType").asString()) {
            case "SINGLE_CHOICE" -> Map.of("selectedOptionId", optionIds(question, right ? "D" : "A").getFirst());
            case "MULTIPLE_CHOICE_EXACT" -> Map.of("selectedOptionIds", right ? optionIds(question, "A", "C") : optionIds(question, "A", "B"));
            case "NUMERIC_SHORT_ANSWER" -> Map.of("response", Map.of("value", right ? 37.5 : 37));
            default -> Map.of("response", question.get("options").size() == 2
                    ? Map.of("A", !right, "B", !right)
                    : Map.of("A", right, "B", false, "C", true));
        };
    }

    @Test
    void invalidRowsAreExplainedAndMarked() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        String title = title("Paket SNBT salah");
        var five = List.of("satu", "dua", "tiga", "empat", "lima");
        byte[] broken = fill(staff, title, workbook -> {
            typedQuestion(workbook, "PK", 2, "Aljabar", null, "Soal tanpa tipe yang dipilih ....", five, "D");
            typedQuestion(workbook, "PK", 3, "Aljabar", "Pilihan Ganda", "Soal pilihan ganda dengan dua kunci ....", five, "A,B");
            typedQuestion(workbook, "PK", 4, "Aljabar", "Pilihan Ganda Kompleks", "Soal kompleks dengan kunci ke pilihan kosong ....", five.subList(0, 4), "A,B,E");
            typedQuestion(workbook, "PK", 5, "Aljabar", "Benar/Salah", "Soal pernyataan dengan kunci kurang ....", five.subList(0, 3), "Benar,Salah");
            typedQuestion(workbook, "PK", 6, "Aljabar", "Isian Angka", "Soal isian dengan pemisah ribuan ....", List.of(), "1.500");
            typedQuestion(workbook, "PK", 7, "Aljabar", "Isian Angka", "Soal isian yang masih memuat pilihan ....", five.subList(0, 2), "7");
            typedQuestion(workbook, "PK", 8, "Aljabar", "Isian Angka", "Soal isian dengan sel berformat angka ....", List.of(), "37,5");
            workbook.getSheet("PK").getRow(7).getCell(12).setCellValue(37.5);
            typedQuestion(workbook, "LBE", 2, "Menafsirkan Isi", "Pilihan Ganda", "What is the main idea of the passage?", five, "D");
        });
        var batch = staff.process(title, broken);
        var candidates = staff.candidates(batch);
        assertThat(codes(candidates.get(0))).containsExactly("QUESTION_TYPE_REQUIRED");
        assertThat(codes(candidates.get(1))).containsExactly("INVALID_ANSWER_KEY");
        assertThat(codes(candidates.get(2))).contains("KEY_OPTION_EMPTY");
        assertThat(codes(candidates.get(3))).containsExactly("MATRIX_KEY_INVALID");
        assertThat(codes(candidates.get(4))).contains("NUMERIC_KEY_INVALID");
        assertThat(codes(candidates.get(5))).containsExactly("NUMERIC_OPTIONS_NOT_ALLOWED");
        assertThat(codes(candidates.get(6))).isEmpty();
        assertThat(codes(candidates.get(7))).containsExactly("PASSAGE_REQUIRED");

        String path = "/staff/workbook-imports/" + batch.get("id").asString();
        edit(staff.request("GET", path + "/correction-file", null, null, 200).body(), workbook -> {
            var sheet = workbook.getSheet("PK");
            assertThat(sheet.getRow(0).getCell(16).getStringCellValue()).isEqualTo("Catatan Sistem");
            assertThat(fill(sheet.getRow(1).getCell(3))).isEqualTo("FFFFC7CE");
            assertThat(fill(sheet.getRow(4).getCell(12))).isEqualTo("FFFFC7CE");
            assertThat(fill(sheet.getRow(6).getCell(7))).isEqualTo("FFFFC7CE");
            assertThat(fill(sheet.getRow(7).getCell(12))).isNotEqualTo("FFFFC7CE");
        });

        // Koreksi lewat web memakai aturan SNBT, bukan aturan CPNS.
        var content = candidates.get(6).get("extractedContent");
        var correction = Map.of("sourceItemCode", "7", "topicId", candidates.get(6).get("topicId").asString(), "difficulty", "HARD", "content", content);
        assertThat(codes(staff.send("PATCH", path + "/candidates/" + candidates.get(6).get("id").asString(), correction, 200))).isEmpty();
    }
}
