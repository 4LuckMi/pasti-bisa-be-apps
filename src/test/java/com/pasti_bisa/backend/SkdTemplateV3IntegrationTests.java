package com.pasti_bisa.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class SkdTemplateV3IntegrationTests extends WorkbookV3TestSupport {
    private static final String PASSAGE = "Perpustakaan Desa Mekar menambah jam layanan. Jumlah pengunjung naik dari 40 menjadi 100 orang.";

    SkdTemplateV3IntegrationTests() {
        super("CPNS", "SKD");
    }

    /** Nomor sudah terisi di template, jadi kolom No dan Cek Otomatis dibiarkan. */
    private static void choice(Workbook workbook, String sheet, int row, String topic, String passage, String stem) {
        put(workbook, sheet, row, null, null, topic, passage, stem, null, "Pilihan satu", "Pilihan dua", "Pilihan tiga", "Pilihan empat", "Pilihan lima",
                "D", "Jawaban: D. Pembahasan ini menjelaskan alasan jawabannya.", null, "Sedang");
    }

    private static void scored(Workbook workbook, int row, String stem) {
        put(workbook, "TKP", row, null, null, "Pelayanan Publik", stem, null, "Sikap satu", "Sikap dua", "Sikap tiga", "Sikap empat", "Sikap lima",
                "1", "2", "3", "4", "5", "Jawaban: E. Sikap kelima paling menunjukkan tanggung jawab.", "Mudah");
    }

    @Test
    void latestCpnsTemplateIsV3WithOfficialSheetsAndTopics() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        var template = template(staff);
        assertThat(template.get("schemaVersion").asInt()).isEqualTo(3);
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(fill(staff, "Paket Uji", ignored -> {})))) {
            var names = new ArrayList<String>();
            workbook.forEach(sheet -> names.add(sheet.getSheetName()));
            assertThat(names).containsExactly("PETUNJUK", "INFO_PAKET", "CONTOH", "TWK", "TIU", "TKP", "BACAAN", "DAFTAR_PILIHAN");
            assertThat(workbook.getSheet("INFO_PAKET").getRow(3).getCell(1).getStringCellValue()).isEqualTo("Paket Uji");
            assertThat(workbook.getSheet("DAFTAR_PILIHAN").getRow(1).getCell(0).getStringCellValue()).isNotBlank();
            assertThat(workbook.getSheet("TWK").getRow(1).getCell(1).getCellFormula()).contains("Topik belum diisi");
        }
    }

    @Test
    void validWorkbookReachesTheAdminQueueInOneStep() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        String title = title("Paket lengkap");
        var batch = staff.process(title, fill(staff, title, workbook -> {
            put(workbook, "BACAAN", 2, "BC-01", PASSAGE + " [GAMBAR]");
            picture(workbook, "BACAAN", 2, 2);
            choice(workbook, "TWK", 2, "Bahasa Indonesia", "BC-01", "Gagasan utama teks di atas adalah ....");
            choice(workbook, "TWK", 3, "Bahasa Indonesia", "bc-01", "Kenaikan pengunjung menurut teks di atas adalah ....");
            choice(workbook, "TWK", 4, "Pilar Negara", null, "Perhatikan gambar berikut. [GAMBAR] Lambang itu menunjukkan ....");
            picture(workbook, "TWK", 4, 5);
            set(workbook, "TWK", "G4", "[GAMBAR]");
            picture(workbook, "TWK", 4, 6);
            scored(workbook, 2, "Seorang warga lansia kesulitan mengisi formulir. Sikap Anda adalah ....");
        }));
        assertThat(batch.get("status").asString()).as(batch.toString()).isEqualTo("READY");
        assertThat(batch.get("sheets")).hasSize(2);
        var candidates = staff.candidates(batch);
        assertThat(candidates).hasSize(4);
        var first = candidates.get(0).get("extractedContent");
        assertThat(first.get("stemText").asString()).isEqualTo(PASSAGE + "\n\nGagasan utama teks di atas adalah ....");
        assertThat(first.get("images")).hasSize(1);
        assertThat(first.get("shuffleAllowed").asBoolean()).isFalse();
        assertThat(candidates.get(2).get("extractedContent").get("images")).hasSize(2);
        assertThat(candidates.get(3).get("extractedContent").get("options").get(4).get("weight").asInt()).isEqualTo(5);
        assertThat(candidates.get(3).get("topicId").isNull()).isFalse();

        String path = "/staff/workbook-imports/" + batch.get("id").asString();
        staff.request("GET", path + "/correction-file", null, null, 409);
        var release = staff.send("POST", path + "/submit", Map.of("reason", REASON), 200);
        assertThat(release.get("status").asString()).isEqualTo("SUBMITTED");
        assertThat(release.get("itemCount").asInt()).isEqualTo(4);
        assertThat(staff.send("POST", path + "/submit", Map.of("reason", REASON), 200).get("id").asString()).isEqualTo(release.get("id").asString());
        assertThat(staff.send("GET", path, null, 200).get("submittedReleaseId").asString()).isEqualTo(release.get("id").asString());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_event WHERE action='WORKBOOK_SUBMITTED_TO_ADMIN' AND entity_id=?", Integer.class,
                UUID.fromString(batch.get("id").asString()))).isEqualTo(1);

        var admin = new Browser().login("PLATFORM_ADMIN");
        var decision = Map.of("expectedRevision", release.get("revision").asLong(), "reason", REASON);
        var approved = admin.send("POST", "/admin/question-set-releases/" + release.get("id").asString() + "/approve", decision, 200);
        assertThat(approved.get("status").asString()).isEqualTo("APPROVED");

        // File berikutnya pada paket yang sama tidak boleh menghilangkan soal yang sudah disetujui.
        var next = staff.process(title, fill(staff, title, workbook -> choice(workbook, "TIU", 2, "Analogi", null, "Dokter berbanding rumah sakit seperti guru dengan ....")));
        var nextRelease = staff.send("POST", "/staff/workbook-imports/" + next.get("id").asString() + "/submit", Map.of("reason", REASON), 200);
        assertThat(nextRelease.get("itemCount").asInt()).isEqualTo(5);

        // Topik soal lama tidak bisa diganti lewat revisi, jadi ditandai pada barisnya.
        var changed = staff.process(title, fill(staff, title, workbook ->
                choice(workbook, "TIU", 2, "Silogisme", null, "Dokter berbanding rumah sakit seperti guru dengan ....")));
        assertThat(codes(staff.candidates(changed).getFirst())).containsExactly("TOPIC_CHANGED");
    }

    @Test
    void rejectedReleaseCanBeSubmittedAgain() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        var admin = new Browser().login("PLATFORM_ADMIN");
        String title = title("Paket ditolak");
        var batch = staff.process(title, fill(staff, title, workbook -> scored(workbook, 2, "Rekan Anda melakukan kesalahan data. Sikap Anda adalah ....")));
        String path = "/staff/workbook-imports/" + batch.get("id").asString() + "/submit";
        var release = staff.send("POST", path, Map.of("reason", REASON), 200);
        admin.send("POST", "/admin/question-set-releases/" + release.get("id").asString() + "/reject",
                Map.of("expectedRevision", release.get("revision").asLong(), "reason", REASON), 200);
        var again = staff.send("POST", path, Map.of("reason", REASON), 200);
        assertThat(again.get("id").asString()).isNotEqualTo(release.get("id").asString());
        assertThat(again.get("status").asString()).isEqualTo("SUBMITTED");
    }

    @Test
    void invalidRowsAreExplainedAndTheCorrectionFileCanBeUploadedAgain() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        String title = title("Paket salah");
        byte[] broken = fill(staff, title, workbook -> {
            choice(workbook, "TWK", 2, "Pilar Negara", null, "Soal dengan kunci yang berbeda ....");
            set(workbook, "TWK", "L2", "A");
            choice(workbook, "TWK", 3, "Topik Karangan", "BC-99", "Soal dengan topik dan bacaan salah ....");
            choice(workbook, "TWK", 4, "Pilar Negara", null, "Soal kembar yang ditulis dua kali ....");
            choice(workbook, "TWK", 5, "Pilar Negara", null, "Soal kembar yang ditulis dua kali ....");
            choice(workbook, "TWK", 6, "Pilar Negara", null, "Perhatikan gambar di bawah ini [GAMBAR] lalu jawab ....");
            choice(workbook, "TWK", 7, "Pilar Negara", null, "Soal dengan rumus di pilihan jawaban ....");
            workbook.getSheet("TWK").getRow(6).getCell(6).setCellFormula("1+1");
            scored(workbook, 2, "Soal dengan skor yang tidak lengkap ....");
            set(workbook, "TKP", "K2", "5");
        });
        var batch = staff.process(title, broken);
        assertThat(batch.get("status").asString()).isEqualTo("NEEDS_INPUT");
        var candidates = staff.candidates(batch);
        assertThat(codes(candidates.get(0))).containsExactly("EXPLANATION_KEY_MISMATCH");
        assertThat(candidates.get(0).get("validationIssues").get(0).get("message").asString()).contains("berbeda dengan kunci");
        assertThat(codes(candidates.get(1))).containsExactlyInAnyOrder("TOPIC_UNKNOWN", "PASSAGE_UNKNOWN");
        assertThat(codes(candidates.get(2))).containsExactly("DUPLICATE_QUESTION_TEXT");
        assertThat(codes(candidates.get(3))).containsExactly("DUPLICATE_QUESTION_TEXT");
        assertThat(codes(candidates.get(4))).containsExactly("STEM_IMAGE_MISSING");
        assertThat(codes(candidates.get(5))).contains("FORMULA_NOT_ALLOWED");
        assertThat(codes(candidates.get(6))).containsExactly("SCORES_INVALID");

        String path = "/staff/workbook-imports/" + batch.get("id").asString();
        assertThat(staff.send("POST", path + "/submit", Map.of("reason", REASON), 409).toString()).contains("WORKBOOK_NOT_READY");

        // Koreksi lewat web tetap memakai aturan V3.
        var content = candidates.get(0).get("extractedContent");
        var correction = Map.of("sourceItemCode", "1", "topicId", candidates.get(0).get("topicId").asString(), "difficulty", "MEDIUM", "content", content);
        var corrected = staff.send("PATCH", path + "/candidates/" + candidates.get(0).get("id").asString(), correction, 200);
        assertThat(codes(corrected)).containsExactly("EXPLANATION_KEY_MISMATCH");

        var response = staff.request("GET", path + "/correction-file", null, null, 200);
        assertThat(response.headers().firstValue("Content-Disposition").orElseThrow()).contains("paket.xlsx");
        byte[] fixed = edit(response.body(), workbook -> {
            var sheet = workbook.getSheet("TWK");
            assertThat(sheet.getRow(0).getCell(15).getStringCellValue()).isEqualTo("Catatan Sistem");
            assertThat(sheet.getRow(1).getCell(15).getStringCellValue()).contains("berbeda dengan kunci");
            assertThat(fill(sheet.getRow(1).getCell(11))).isEqualTo("FFFFC7CE");
            assertThat(fill(sheet.getRow(1).getCell(4))).isNotEqualTo("FFFFC7CE");
            assertThat(fill(sheet.getRow(6).getCell(6))).isEqualTo("FFFFC7CE");
            set(workbook, "TWK", "L2", "D");
            set(workbook, "TWK", "C3", "Integritas");
            sheet.getRow(2).getCell(3).setBlank();
            set(workbook, "TWK", "E5", "Soal yang sudah tidak kembar lagi ....");
            picture(workbook, "TWK", 6, 5);
            sheet.getRow(6).getCell(6).removeFormula();
            set(workbook, "TWK", "G7", "Pilihan satu");
            set(workbook, "TKP", "K2", "1");
        });
        var repaired = staff.process(title, fixed);
        assertThat(repaired.get("status").asString()).as(staff.candidates(repaired).toString()).isEqualTo("READY");
        assertThat(repaired.get("candidateCount").asInt()).isEqualTo(7);
    }

    @Test
    void structuralProblemsNameTheSheet() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        String title = title("Paket rusak");
        assertThat(staff.upload(title("Judul lain"), fill(staff, title, workbook -> {}), 400).toString()).contains("TEMPLATE_SCOPE_MISMATCH", "Nama Paket");

        var unknownSheet = staff.process(title, fill(staff, title, workbook -> workbook.createSheet("TWK (2)")));
        assertThat(unknownSheet.get("status").asString()).isEqualTo("FAILED");
        assertThat(unknownSheet.get("errorCode").asString()).isEqualTo("SHEET_MAPPING_MISMATCH");
        assertThat(unknownSheet.get("errorDetail").asString()).contains("TWK (2)");

        var misplaced = staff.process(title, fill(staff, title, workbook -> picture(workbook, "TWK", 4, 11)));
        assertThat(misplaced.get("errorCode").asString()).isEqualTo("IMAGE_ANCHOR_INVALID");
        assertThat(misplaced.get("errorDetail").asString()).contains("TWK L4");

        assertThat(staff.process(title, fill(staff, title, workbook -> {})).get("errorCode").asString()).isEqualTo("EMPTY_SHEET");
    }

    @Test
    void onlyQuestionStaffCanUseTheNewEndpoints() throws Exception {
        String path = "/staff/workbook-imports/" + UUID.randomUUID();
        for (String role : new String[] {null, "PLATFORM_ADMIN"}) {
            var user = new Browser().login(role);
            user.request("GET", path + "/correction-file", null, null, 403);
            user.send("POST", path + "/submit", Map.of("reason", REASON), 403);
        }
        new Browser().request("GET", path + "/correction-file", null, null, 401);
        var staff = new Browser().login("QUESTION_STAFF");
        staff.request("GET", path + "/correction-file", null, null, 404);
        staff.send("POST", path + "/submit", Map.of("reason", REASON), 404);
        staff.send("POST", path + "/submit", Map.of("reason", " "), 400);
    }

    @Test
    void fullWorkbookFitsTheUploadAndSubmitLimits() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        String title = title("Paket penuh");
        byte[] file = fill(staff, title, workbook -> {
            for (int row = 2; row <= 301; row++) {
                choice(workbook, "TWK", row, "Nasionalisme", null, "Soal wawasan kebangsaan nomor " + row + " adalah ....");
                choice(workbook, "TIU", row, "Berhitung", null, "Soal intelegensia umum nomor " + row + " adalah ....");
                scored(workbook, row, "Soal karakteristik pribadi nomor " + row + ". Sikap Anda adalah ....");
            }
        });
        var batch = staff.process(title, file);
        assertThat(batch.get("status").asString()).as(batch.toString()).isEqualTo("READY");
        assertThat(batch.get("validCount").asInt()).isEqualTo(900);
        long started = System.nanoTime();
        var release = staff.send("POST", "/staff/workbook-imports/" + batch.get("id").asString() + "/submit", Map.of("reason", REASON), 200);
        long seconds = (System.nanoTime() - started) / 1_000_000_000;
        System.out.println("V3_SUBMIT_900_SECONDS=" + seconds);
        assertThat(release.get("itemCount").asInt()).isEqualTo(900);
    }
}
