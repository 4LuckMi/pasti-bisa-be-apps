package com.pasti_bisa.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;
import com.pasti_bisa.backend.modules.exam.application.ExamService;

class SnbtTemplateV3IntegrationTests extends WorkbookV3TestSupport {
    private static final String TOPIC = "Penalaran Kuantitatif";
    private static final String REASONING = " Penjelasan ini cukup panjang untuk dibaca siswa.";

    @Autowired ExamService exams;

    SnbtTemplateV3IntegrationTests() {
        super("UTBK", "SNBT");
    }

    /** Kolom: No, Cek, Topik, Tipe, Bacaan, Soal, Gambar, A sampai E, Kunci, Pembahasan, Gambar, Kesulitan. */
    private static void question(Workbook workbook, String sheet, int row, String topic, String type, String stem, List<String> options, String key) {
        var values = new ArrayList<String>(java.util.Arrays.asList(null, null, topic, type, null, stem, null));
        for (int index = 0; index < 5; index++) {
            values.add(index < options.size() ? options.get(index) : null);
        }
        values.addAll(java.util.Arrays.asList(key, "Jawaban: " + key + "." + REASONING, null, "Sedang"));
        put(workbook, sheet, row, values.toArray(String[]::new));
    }

    private static void fourTypes(XSSFWorkbook workbook) {
        question(workbook, "PU", 2, TOPIC, "Pilihan Ganda", "Bilangan genap di antara pilihan ini adalah ....", List.of("1", "3", "5", "8", "9"), "D");
        question(workbook, "PU", 3, TOPIC, "Pilihan Ganda Kompleks", "Bilangan ganjil di antara pilihan ini adalah ....", List.of("1", "2", "3", "4"), "A,C");
        question(workbook, "PU", 4, TOPIC, "Benar/Salah", "Tentukan Benar atau Salah untuk setiap pernyataan.",
                List.of("Tujuh adalah bilangan prima.", "Sembilan adalah bilangan prima.", "Empat adalah bilangan genap."), "Benar,Salah,Benar");
        question(workbook, "PU", 5, TOPIC, "Isian Angka", "Hasil dari 150 dibagi 4 adalah ....", List.of(), "37,5");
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
            question(workbook, "LBE", 2, "Menafsirkan Isi", "Benar/Salah", "Decide whether each statement about the passage is true.",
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

        var release = staff.send("POST", "/staff/workbook-imports/" + batch.get("id").asString() + "/submit", Map.of("reason", REASON), 200);
        var admin = new Browser().login("PLATFORM_ADMIN");
        admin.send("POST", "/admin/question-set-releases/" + release.get("id").asString() + "/approve",
                Map.of("expectedRevision", release.get("revision").asLong(), "reason", REASON), 200);
        String source = release.get("questionSetId").asString();
        long revision = jdbc.queryForObject("SELECT revision FROM question_set WHERE id=?", Long.class, UUID.fromString(source));
        admin.send("PATCH", "/admin/question-sets/" + source + "/publication",
                Map.of("published", true, "expectedRevision", revision, "reason", REASON), 200);

        String topic = candidates.getFirst().get("topicId").asString();
        assertThat(practice(topic, true).get("totalScore").asDouble()).isEqualTo(100);
        assertThat(practice(topic, false).get("totalScore").asDouble()).isEqualTo(0);
        // Semua pernyataan bernilai salah tetap soal yang sah.
        String allFalse = candidates.get(4).get("topicId").asString();
        assertThat(practice(allFalse, true, 1).get("totalScore").asDouble()).isEqualTo(100);
    }

    private JsonNode practice(String topic, boolean right) throws Exception {
        return practice(topic, right, 4);
    }

    /** Mengerjakan latihan sebagai siswa baru, lalu mengembalikan hasilnya. */
    private JsonNode practice(String topic, boolean right, int count) throws Exception {
        var student = new Browser().login(null);
        var attempt = student.send("POST", "/practice/attempts", Map.of("topicId", topic, "questionCount", count), 200, UUID.randomUUID().toString());
        String path = "/users/current/attempts/" + attempt.get("attemptId").asString();
        for (int position = 1; position <= count; position++) {
            var question = student.send("GET", path + "/questions/" + position, null, 200);
            student.send("PUT", path + "/answers/" + position, answer(question, right), 200);
        }
        student.send("POST", path + "/finalize", Map.of(), 200);
        for (var claim = jobs.claim(); claim.isPresent(); claim = jobs.claim()) {
            exams.score(UUID.fromString(claim.get().payload().get("attemptId").asString()));
            jobs.succeeded(claim.get());
        }
        return student.send("GET", path + "/result", null, 200);
    }

    private static Map<String, Object> answer(JsonNode question, boolean right) {
        var body = new HashMap<String, Object>(Map.of("expectedRevision", question.get("revision").asInt(), "flagged", false));
        switch (question.get("answerType").asString()) {
            case "SINGLE_CHOICE" -> body.put("selectedOptionId", optionIds(question, right ? "D" : "A").getFirst());
            case "MULTIPLE_CHOICE_EXACT" -> body.put("selectedOptionIds", right ? optionIds(question, "A", "C") : optionIds(question, "A", "B"));
            case "NUMERIC_SHORT_ANSWER" -> body.put("response", Map.of("value", right ? 37.5 : 37));
            default -> body.put("response", question.get("options").size() == 2
                    ? Map.of("A", !right, "B", !right)
                    : Map.of("A", right, "B", false, "C", true));
        }
        return body;
    }

    private static List<String> optionIds(JsonNode question, String... codes) {
        var ids = new ArrayList<String>();
        question.get("options").forEach(option -> {
            if (List.of(codes).contains(option.get("code").asString())) {
                ids.add(option.get("id").asString());
            }
        });
        return ids;
    }

    @Test
    void invalidRowsAreExplainedAndMarked() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        String title = title("Paket SNBT salah");
        var five = List.of("satu", "dua", "tiga", "empat", "lima");
        byte[] broken = fill(staff, title, workbook -> {
            question(workbook, "PK", 2, "Aljabar", null, "Soal tanpa tipe yang dipilih ....", five, "D");
            question(workbook, "PK", 3, "Aljabar", "Pilihan Ganda", "Soal pilihan ganda dengan dua kunci ....", five, "A,B");
            question(workbook, "PK", 4, "Aljabar", "Pilihan Ganda Kompleks", "Soal kompleks dengan kunci ke pilihan kosong ....", five.subList(0, 4), "A,B,E");
            question(workbook, "PK", 5, "Aljabar", "Benar/Salah", "Soal pernyataan dengan kunci kurang ....", five.subList(0, 3), "Benar,Salah");
            question(workbook, "PK", 6, "Aljabar", "Isian Angka", "Soal isian dengan pemisah ribuan ....", List.of(), "1.500");
            question(workbook, "PK", 7, "Aljabar", "Isian Angka", "Soal isian yang masih memuat pilihan ....", five.subList(0, 2), "7");
            question(workbook, "PK", 8, "Aljabar", "Isian Angka", "Soal isian dengan sel berformat angka ....", List.of(), "37,5");
            workbook.getSheet("PK").getRow(7).getCell(12).setCellValue(37.5);
            question(workbook, "LBE", 2, "Menafsirkan Isi", "Pilihan Ganda", "What is the main idea of the passage?", five, "D");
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
