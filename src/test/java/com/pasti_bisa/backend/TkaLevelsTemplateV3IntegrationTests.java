package com.pasti_bisa.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.JsonNode;

/** Template TKA SMP, TKA SD, dan mata pelajaran pilihan SMA. */
class TkaLevelsTemplateV3IntegrationTests extends WorkbookV3TestSupport {
    private static final List<String> FIVE = List.of("satu", "dua", "tiga", "empat", "lima");
    private static final String STEM = "Pernyataan yang benar tentang bilangan itu adalah ....";

    TkaLevelsTemplateV3IntegrationTests() {
        super("SEKOLAH", "TKA_SD");
    }

    @ParameterizedTest
    @CsvSource({
        "TKA_SMP, BAHASA_INDONESIA_SMP:3 MATEMATIKA_SMP:10",
        "TKA_SD, BAHASA_INDONESIA_SD:3 MATEMATIKA_SD:4",
        "TKA_SMA_MIPA, MATEMATIKA_LANJUT:7 FISIKA:6 KIMIA:4 BIOLOGI:8",
        "TKA_SMA_IPS, EKONOMI:4 GEOGRAFI:5 SOSIOLOGI:5 SEJARAH:6 ANTROPOLOGI:6 PPKN:4"
    })
    void templateHasItsSubjectsTopicsAndMatchingExamples(String exam, String subjects) throws Exception {
        useExam(exam);
        var staff = new Browser().login("QUESTION_STAFF");
        assertThat(template(staff).get("schemaVersion").asInt()).isEqualTo(3);
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(fill(staff, "Paket TKA", ignored -> {})))) {
            var expected = new ArrayList<>(List.of("PETUNJUK", "INFO_PAKET", "CONTOH"));
            var topics = new HashSet<String>();
            for (String subject : subjects.split(" ")) {
                String name = subject.split(":")[0];
                expected.add(name);
                var list = column(workbook.getSheet("DAFTAR_PILIHAN"), "Topik " + name);
                assertThat(list).as(name).hasSize(Integer.parseInt(subject.split(":")[1]));
                topics.addAll(list);
                // Excel menolak rumus yang lebih panjang dari 8.192 karakter.
                assertThat(workbook.getSheet(name).getRow(200).getCell(1).getCellFormula().length()).isLessThan(8000);
            }
            expected.addAll(List.of("BACAAN", "DAFTAR_PILIHAN"));
            var names = new ArrayList<String>();
            workbook.forEach(sheet -> names.add(sheet.getSheetName()));
            assertThat(names).containsExactlyElementsOf(expected);
            assertThat(workbook.getSheet("INFO_PAKET").getRow(2).getCell(1).getStringCellValue()).isEqualTo("SEKOLAH - " + exam);
            for (int row = 3; row <= 5; row++) {
                assertThat(topics).contains(workbook.getSheet("CONTOH").getRow(row).getCell(2).getStringCellValue());
            }
            assertThat(workbook.getSheet("CONTOH").getLastRowNum()).isEqualTo(5);
        }
    }

    @ParameterizedTest
    @CsvSource({
        "TKA_SD, MATEMATIKA_SD, Bilangan Rasional, 4, 3, TKA SD, Matematika",
        "TKA_SMP, MATEMATIKA_SMP, Bilangan Real, 4, 4, TKA SMP, Matematika",
        "TKA_SMA_MIPA, FISIKA, Dinamika, 5, 4, TKA SMA Pilihan MIPA, Fisika",
        "TKA_SMA_IPS, PPKN, Pancasila, 5, 5, TKA SMA Pilihan IPS, PPKn"
    })
    void eachLevelIsPublishedScoredAndListedUnderItsOwnName(String exam, String sheet, String topicName, int single, int multiple,
            String examName, String subject) throws Exception {
        useExam(exam);
        var staff = new Browser().login("QUESTION_STAFF");
        String title = title("Paket " + exam);
        var batch = staff.process(title, fill(staff, title, workbook -> {
            typedQuestion(workbook, sheet, 2, topicName, "Pilihan Ganda", "Soal 2. " + STEM, FIVE.subList(0, single), "D");
            typedQuestion(workbook, sheet, 3, topicName, "Pilihan Ganda Kompleks", "Soal 3. " + STEM, FIVE.subList(0, multiple), "A,C");
            typedQuestion(workbook, sheet, 4, topicName, "Benar/Salah", "Soal 4. " + STEM, FIVE.subList(0, 3), "Benar,Salah,Benar");
        }));
        var candidates = staff.candidates(batch);
        assertThat(batch.get("status").asString()).as(candidates.toString()).isEqualTo("READY");
        publish(staff, batch);

        String topic = candidates.getFirst().get("topicId").asString();
        assertThat(practice(topic, 3, question -> answer(question, true))).isEqualTo(100);
        assertThat(practice(topic, 3, question -> answer(question, false))).isEqualTo(0);

        var student = new Browser().login(null);
        var sources = student.send("GET", "/catalog/question-sets?mode=PRACTICE&category=sekolah&examTypeId=" + examType(), null, 200).get("items");
        var source = find(sources, title);
        assertThat(source.get("examType").asString()).isEqualTo(examName);
        var sections = student.send("GET", "/catalog/question-sets/" + source.get("id").asString() + "?mode=PRACTICE", null, 200).get("sections");
        assertThat(sections).hasSize(1);
        assertThat(sections.get(0).get("name").asString()).isEqualTo(subject);
    }

    @Test
    void elementaryRulesFollowTheOfficialOptionCounts() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        String title = title("Paket SD salah");
        String sheet = "MATEMATIKA_SD";
        String topic = "Pengukuran";
        var batch = staff.process(title, fill(staff, title, workbook -> {
            typedQuestion(workbook, sheet, 2, topic, "Pilihan Ganda", "Soal dengan lima pilihan jawaban ....", FIVE, "D");
            typedQuestion(workbook, sheet, 3, topic, "Pilihan Ganda", "Soal dengan tiga pilihan jawaban ....", FIVE.subList(0, 3), "C");
            typedQuestion(workbook, sheet, 4, topic, "Pilihan Ganda Kompleks", "Soal kompleks dengan dua pilihan ....", FIVE.subList(0, 2), "A,B");
            typedQuestion(workbook, sheet, 5, topic, "Pilihan Ganda", "Soal dengan kunci ke pilihan kosong ....", FIVE.subList(0, 4), "E");
            typedQuestion(workbook, sheet, 6, topic, "Isian Angka", "Hasil dari 150 dibagi 4 adalah ....", List.of(), "37,5");
        }));
        var candidates = staff.candidates(batch);
        assertThat(codes(candidates.get(0))).containsExactly("FOUR_OPTIONS_REQUIRED");
        assertThat(codes(candidates.get(1))).containsExactly("FOUR_OPTIONS_REQUIRED");
        assertThat(codes(candidates.get(2))).containsExactly("THREE_OPTIONS_REQUIRED");
        assertThat(codes(candidates.get(3))).contains("KEY_OPTION_EMPTY");
        assertThat(codes(candidates.get(4))).contains("QUESTION_TYPE_REQUIRED");

        // Koreksi di web memakai aturan yang sama dengan unggahan.
        String path = "/staff/workbook-imports/" + batch.get("id").asString() + "/candidates/" + candidates.get(0).get("id").asString();
        assertThat(codes(staff.send("PATCH", path, correction(candidates.get(0), 5), 200))).containsExactly("FOUR_OPTIONS_REQUIRED");
        assertThat(codes(staff.send("PATCH", path, correction(candidates.get(0), 4), 200))).isEmpty();
    }

    @Test
    void juniorHighAndSeniorHighKeepTheirOwnMinimum() throws Exception {
        assertThat(firstErrors("TKA_SMP", "MATEMATIKA_SMP", "Peluang", "Pilihan Ganda Kompleks", 3, "A,C")).containsExactly("MULTIPLE_OPTIONS_INCOMPLETE");
        assertThat(firstErrors("TKA_SMP", "MATEMATIKA_SMP", "Peluang", "Pilihan Ganda", 5, "D")).containsExactly("FOUR_OPTIONS_REQUIRED");
        assertThat(firstErrors("TKA_SMA_MIPA", "KIMIA", "Kimia Dasar", "Pilihan Ganda", 4, "D")).containsExactly("OPTIONS_INCOMPLETE");
    }

    private List<String> firstErrors(String exam, String sheet, String topic, String type, int options, String key) throws Exception {
        useExam(exam);
        var staff = new Browser().login("QUESTION_STAFF");
        String title = title("Paket salah");
        var batch = staff.process(title, fill(staff, title,
                workbook -> typedQuestion(workbook, sheet, 2, topic, type, STEM, FIVE.subList(0, options), key)));
        return codes(staff.candidates(batch).getFirst());
    }

    private static Map<String, Object> correction(JsonNode candidate, int count) {
        var options = new ArrayList<Map<String, Object>>();
        for (int index = 0; index < count; index++) {
            boolean correct = index == 3;
            options.add(Map.of("code", String.valueOf((char) ('A' + index)), "text", FIVE.get(index), "correct", correct, "weight", correct ? 1 : 0));
        }
        var content = Map.of("stemText", "Soal yang sudah diperbaiki lewat web ....", "options", options, "shuffleAllowed", false, "images", List.of(),
                "explanation", "Jawaban: D. Penjelasan ini cukup panjang untuk dibaca siswa.", "answerType", "SINGLE_CHOICE");
        return Map.of("sourceItemCode", "1", "topicId", candidate.get("topicId").asString(), "difficulty", "EASY", "content", content);
    }

    private static JsonNode find(JsonNode items, String title) {
        for (var item : items) {
            if (item.get("title").asString().equals(title)) {
                return item;
            }
        }
        throw new AssertionError("Sumber tidak ada di katalog siswa: " + title);
    }

    private static Map<String, Object> answer(JsonNode question, boolean right) {
        return switch (question.get("answerType").asString()) {
            case "SINGLE_CHOICE" -> Map.of("selectedOptionId", optionIds(question, right ? "D" : "A").getFirst());
            case "MULTIPLE_CHOICE_EXACT" -> Map.of("selectedOptionIds", right ? optionIds(question, "A", "C") : optionIds(question, "A", "B"));
            default -> Map.of("response", Map.of("A", right, "B", false, "C", true));
        };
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
}
