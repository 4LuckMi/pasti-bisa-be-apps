package com.pasti_bisa.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class KedinasanTemplateV3IntegrationTests extends WorkbookV3TestSupport {
    KedinasanTemplateV3IntegrationTests() {
        super("KEDINASAN", "SKD");
    }

    @Test
    void templateHasOnlySkdSubtests() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        assertThat(template(staff).get("schemaVersion").asInt()).isEqualTo(3);
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(fill(staff, "Paket Kedinasan", ignored -> {})))) {
            var names = new ArrayList<String>();
            workbook.forEach(sheet -> names.add(sheet.getSheetName()));
            assertThat(names).containsExactly("PETUNJUK", "INFO_PAKET", "CONTOH", "TWK", "TIU", "TKP", "BACAAN", "DAFTAR_PILIHAN");
            assertThat(workbook.getSheet("INFO_PAKET").getRow(2).getCell(1).getStringCellValue()).isEqualTo("KEDINASAN - SKD");
            for (int topicList = 0; topicList < 3; topicList++) {
                assertThat(workbook.getSheet("DAFTAR_PILIHAN").getRow(1).getCell(topicList).getStringCellValue()).isNotBlank();
            }
        }
    }

    @Test
    void uploadedQuestionsArePublishedAndScored() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        String title = title("Paket Kedinasan");
        var batch = staff.process(title, fill(staff, title, workbook -> {
            choice(workbook, "TWK", 2, "Pilar Negara", null, "Sila keempat Pancasila dilambangkan dengan ....");
            choice(workbook, "TIU", 2, "Analogi", null, "Dokter berbanding rumah sakit seperti guru dengan ....");
            scored(workbook, 2, "Seorang warga lansia kesulitan mengisi formulir. Sikap Anda adalah ....");
        }));
        var candidates = staff.candidates(batch);
        assertThat(batch.get("status").asString()).as(candidates.toString()).isEqualTo("READY");
        assertThat(candidates).extracting(row -> row.get("sheetName").asString()).isEqualTo(List.of("TWK", "TIU", "TKP"));
        publish(staff, batch);

        String choice = candidates.getFirst().get("topicId").asString();
        assertThat(practice(choice, 1, question -> Map.of("selectedOptionId", optionIds(question, "D").getFirst()))).isEqualTo(100);
        assertThat(practice(choice, 1, question -> Map.of("selectedOptionId", optionIds(question, "A").getFirst()))).isEqualTo(0);
        String attitude = candidates.getLast().get("topicId").asString();
        assertThat(practice(attitude, 1, question -> Map.of("selectedOptionId", optionIds(question, "E").getFirst()))).isEqualTo(100);
        assertThat(practice(attitude, 1, question -> Map.of("selectedOptionId", optionIds(question, "D").getFirst()))).isEqualTo(80);
    }

    @Test
    void cpnsFileIsRefused() throws Exception {
        var staff = new Browser().login("QUESTION_STAFF");
        String title = title("Paket tertukar");
        byte[] file = fill(staff, title, workbook -> {
            set(workbook, "INFO_PAKET", "B3", "CPNS - SKD");
            choice(workbook, "TWK", 2, "Pilar Negara", null, "Sila keempat Pancasila dilambangkan dengan ....");
        });
        assertThat(staff.upload(title, file, 400).toString()).contains("TEMPLATE_METADATA_MISMATCH", "KEDINASAN - SKD");
    }
}
