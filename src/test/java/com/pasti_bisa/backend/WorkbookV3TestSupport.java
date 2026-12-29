package com.pasti_bisa.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import javax.imageio.ImageIO;
import org.apache.poi.ss.usermodel.Row.MissingCellPolicy;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.content.application.WorkbookImportService;
import com.pasti_bisa.backend.modules.exam.application.ExamService;
import com.pasti_bisa.backend.modules.operations.application.JobQueue;
import com.pasti_bisa.backend.shared.web.BusinessException;

/** Alat bantu test template V3: login, unduh, isi, unggah, dan jalankan worker. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class WorkbookV3TestSupport {
    static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    static final String REASON = "Verify template V3";
    static final String PASSWORD = "TemplateVerify123!";

    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired WorkbookImportService workbooks;
    @Autowired JobQueue jobs;
    @Autowired ExamService exams;

    private final String category;
    private String examCode;

    WorkbookV3TestSupport(String category, String examCode) {
        this.category = category;
        this.examCode = examCode;
    }

    /** Untuk kelas test yang memeriksa beberapa jenis ujian. */
    void useExam(String examCode) {
        this.examCode = examCode;
    }

    interface Edit {
        void apply(XSSFWorkbook workbook) throws Exception;
    }

    class Browser {
        final HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();
        String csrf;
        String idempotencyKey;

        HttpResponse<byte[]> request(String method, String path, byte[] body, String type, int expected) throws Exception {
            var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path));
            if (csrf != null) {
                request.header("X-CSRF-TOKEN", csrf);
            }
            if (idempotencyKey != null) {
                request.header("Idempotency-Key", idempotencyKey);
            }
            if (type != null) {
                request.header("Content-Type", type);
            }
            var publisher = body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(body);
            var response = client.send(request.method(method, publisher).build(), HttpResponse.BodyHandlers.ofByteArray());
            assertThat(response.statusCode()).as(method + " " + path + " " + text(response)).isEqualTo(expected);
            return response;
        }

        JsonNode send(String method, String path, Object body, int expected) throws Exception {
            var bytes = body == null ? null : json.writeValueAsBytes(body);
            return json.readTree(request(method, path, bytes, body == null ? null : "application/json", expected).body());
        }

        JsonNode send(String method, String path, Object body, int expected, String key) throws Exception {
            idempotencyKey = key;
            try {
                return send(method, path, body, expected);
            } finally {
                idempotencyKey = null;
            }
        }

        Browser login(String role) throws Exception {
            csrf = send("GET", "/csrf", null, 200).get("token").asString();
            String email = "skd-v3-" + UUID.randomUUID() + "@example.com";
            var user = send("POST", "/auth/register", Map.of("email", email, "displayName", "Template Test", "password", PASSWORD), 201);
            if (role != null) {
                jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,?)", UUID.fromString(user.get("user").get("id").asString()), role);
                send("POST", "/auth/login", Map.of("email", email, "password", PASSWORD), 200);
            }
            return this;
        }

        JsonNode upload(String title, byte[] file, int expected) throws Exception {
            var template = template(this);
            var metadata = Map.of("examTypeId", examType(), "sourceYear", 2027, "sourceTitle", title, "usageScope", "BOTH",
                    "templateVersionId", template.get("id").asString());
            String boundary = "skd" + UUID.randomUUID();
            var body = new ByteArrayOutputStream();
            body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"metadata\"\r\nContent-Type: application/json\r\n\r\n"
                    + json.writeValueAsString(metadata) + "\r\n--" + boundary
                    + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"paket.xlsx\"\r\nContent-Type: " + XLSX + "\r\n\r\n")
                    .getBytes(StandardCharsets.UTF_8));
            body.write(file);
            body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.US_ASCII));
            return json.readTree(request("POST", "/staff/workbook-imports", body.toByteArray(),
                    "multipart/form-data; boundary=" + boundary, expected).body());
        }

        /** Mengunggah lalu menjalankan worker, kemudian membaca hasilnya. */
        JsonNode process(String title, byte[] file) throws Exception {
            String id = upload(title, file, 202).get("id").asString();
            drain();
            return send("GET", "/staff/workbook-imports/" + id, null, 200);
        }

        List<JsonNode> candidates(JsonNode batch) throws Exception {
            var items = new ArrayList<JsonNode>();
            send("GET", "/staff/workbook-imports/" + batch.get("id").asString() + "/candidates?limit=100", null, 200).get("items").forEach(items::add);
            return items;
        }
    }

    static String text(HttpResponse<byte[]> response) {
        return new String(response.body(), 0, Math.min(500, response.body().length), StandardCharsets.UTF_8);
    }

    UUID examType() {
        return jdbc.queryForObject("""
            SELECT e.id FROM exam_type e JOIN exam_category c ON c.id=e.category_id WHERE c.code=? AND e.code=?
            """, UUID.class, category, examCode);
    }

    JsonNode template(Browser staff) throws Exception {
        return staff.send("GET", "/staff/workbook-templates?examTypeId=" + examType(), null, 200).get(0);
    }

    byte[] fill(Browser staff, String title, Edit edit) throws Exception {
        String path = "/staff/workbook-templates/" + template(staff).get("id").asString() + "/download?sourceYear=2027&usageScope=BOTH&sourceTitle="
                + java.net.URLEncoder.encode(title, StandardCharsets.UTF_8);
        return edit(staff.request("GET", path, null, null, 200).body(), edit);
    }

    static byte[] edit(byte[] file, Edit edit) throws Exception {
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(file)); var output = new ByteArrayOutputStream()) {
            edit.apply(workbook);
            workbook.write(output);
            return output.toByteArray();
        }
    }

    static void put(Workbook workbook, String sheet, int row, String... values) {
        var line = workbook.getSheet(sheet).getRow(row - 1);
        for (int column = 0; column < values.length; column++) {
            if (values[column] != null) {
                line.getCell(column, MissingCellPolicy.CREATE_NULL_AS_BLANK).setCellValue(values[column]);
            }
        }
    }

    static void set(Workbook workbook, String sheet, String address, String value) {
        var reference = new org.apache.poi.ss.util.CellReference(address);
        workbook.getSheet(sheet).getRow(reference.getRow()).getCell(reference.getCol(), MissingCellPolicy.CREATE_NULL_AS_BLANK).setCellValue(value);
    }

    static void picture(XSSFWorkbook workbook, String sheet, int row, int column) throws Exception {
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB), "png", bytes);
        int index = workbook.addPicture(bytes.toByteArray(), Workbook.PICTURE_TYPE_PNG);
        workbook.getSheet(sheet).createDrawingPatriarch()
                .createPicture(new XSSFClientAnchor(0, 0, 0, 0, column, row - 1, column + 1, row), index);
    }

    void drain() throws Exception {
        for (var claim = jobs.claim(); claim.isPresent(); claim = jobs.claim()) {
            try {
                workbooks.process(claim.get());
                jobs.succeeded(claim.get());
            } catch (BusinessException exception) {
                jobs.failed(claim.get(), exception);
            }
        }
    }

    /** Mengirim paket ke admin, menyetujuinya, lalu menayangkannya ke siswa. */
    void publish(Browser staff, JsonNode batch) throws Exception {
        var release = staff.send("POST", "/staff/workbook-imports/" + batch.get("id").asString() + "/submit", Map.of("reason", REASON), 200);
        var admin = new Browser().login("PLATFORM_ADMIN");
        admin.send("POST", "/admin/question-set-releases/" + release.get("id").asString() + "/approve",
                Map.of("expectedRevision", release.get("revision").asLong(), "reason", REASON), 200);
        String source = release.get("questionSetId").asString();
        long revision = jdbc.queryForObject("SELECT revision FROM question_set WHERE id=?", Long.class, UUID.fromString(source));
        admin.send("PATCH", "/admin/question-sets/" + source + "/publication",
                Map.of("published", true, "expectedRevision", revision, "reason", REASON), 200);
    }

    /** Mengerjakan latihan sebagai siswa baru, lalu mengembalikan nilainya. */
    double practice(String topic, int count, Function<JsonNode, Map<String, Object>> answer) throws Exception {
        var student = new Browser().login(null);
        var attempt = student.send("POST", "/practice/attempts", Map.of("topicId", topic, "questionCount", count), 200, UUID.randomUUID().toString());
        String path = "/users/current/attempts/" + attempt.get("attemptId").asString();
        for (int position = 1; position <= count; position++) {
            var question = student.send("GET", path + "/questions/" + position, null, 200);
            var body = new HashMap<String, Object>(Map.of("expectedRevision", question.get("revision").asInt(), "flagged", false));
            body.putAll(answer.apply(question));
            student.send("PUT", path + "/answers/" + position, body, 200);
        }
        student.send("POST", path + "/finalize", Map.of(), 200);
        for (var claim = jobs.claim(); claim.isPresent(); claim = jobs.claim()) {
            exams.score(UUID.fromString(claim.get().payload().get("attemptId").asString()));
            jobs.succeeded(claim.get());
        }
        return student.send("GET", path + "/result", null, 200).get("totalScore").asDouble();
    }

    static List<String> optionIds(JsonNode question, String... codes) {
        var ids = new ArrayList<String>();
        question.get("options").forEach(option -> {
            if (List.of(codes).contains(option.get("code").asString())) {
                ids.add(option.get("id").asString());
            }
        });
        return ids;
    }

    /** Nomor sudah terisi di template, jadi kolom No dan Cek Otomatis dibiarkan. */
    static void choice(Workbook workbook, String sheet, int row, String topic, String passage, String stem) {
        put(workbook, sheet, row, null, null, topic, passage, stem, null, "Pilihan satu", "Pilihan dua", "Pilihan tiga", "Pilihan empat", "Pilihan lima",
                "D", "Jawaban: D. Pembahasan ini menjelaskan alasan jawabannya.", null, "Sedang");
    }

    static void scored(Workbook workbook, int row, String stem) {
        put(workbook, "TKP", row, null, null, "Pelayanan Publik", stem, null, "Sikap satu", "Sikap dua", "Sikap tiga", "Sikap empat", "Sikap lima",
                "1", "2", "3", "4", "5", "Jawaban: E. Sikap kelima paling menunjukkan tanggung jawab.", "Mudah");
    }

    /** Baris sheet dengan Tipe Soal: No, Cek, Topik, Tipe, Bacaan, Soal, Gambar, A sampai E, Kunci, Pembahasan, Gambar, Kesulitan. */
    static void typedQuestion(Workbook workbook, String sheet, int row, String topic, String type, String stem, List<String> options, String key) {
        var values = new ArrayList<String>(Arrays.asList(null, null, topic, type, null, stem, null));
        for (int index = 0; index < 5; index++) {
            values.add(index < options.size() ? options.get(index) : null);
        }
        values.addAll(Arrays.asList(key, "Jawaban: " + key + ". Penjelasan ini cukup panjang untuk dibaca siswa.", null, "Sedang"));
        put(workbook, sheet, row, values.toArray(String[]::new));
    }

    static List<String> codes(JsonNode candidate) {
        var codes = new ArrayList<String>();
        candidate.get("validationErrors").forEach(code -> codes.add(code.asString()));
        return codes;
    }

    static String title(String name) {
        return name + " " + UUID.randomUUID();
    }

    static String fill(XSSFCell cell) {
        var color = cell.getCellStyle().getFillForegroundColorColor();
        return color == null ? null : color.getARGBHex();
    }
}
