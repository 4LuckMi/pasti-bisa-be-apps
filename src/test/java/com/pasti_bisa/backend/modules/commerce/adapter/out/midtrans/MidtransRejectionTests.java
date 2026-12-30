package com.pasti_bisa.backend.modules.commerce.adapter.out.midtrans;

import java.net.http.HttpHeaders;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class MidtransRejectionTests {
    private static final HttpHeaders JSON = headers("application/json");
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void keepsTheReasonAndFieldNamesButNotTheirValues() {
        var body = json.readTree("""
                {"status_message":"Payment channel is not activated.","id":"rahasia-1","customer_name":"Budi"}
                """);
        assertThat(MidtransRejection.describe(JSON, body))
                .contains("message=\"Payment channel is not activated.\"", "fields=[status_message,id,customer_name]")
                .doesNotContain("rahasia-1", "Budi");
    }

    @Test
    void masksPersonalDataTokensAndLineBreaksInTheMessage() {
        var body = json.readTree("""
                {"error_messages":["siswa@example.com ditolak\nINFO palsu","0812 3456 7890","SB-Mid-server-abcdefghijklmnop"]}
                """.replace("ditolak\n", "ditolak\\n"));
        assertThat(MidtransRejection.describe(JSON, body))
                .contains("[email]", "[angka]", "[token]")
                .doesNotContain("siswa@example.com", "3456", "abcdefghijklmnop", "\n");
    }

    @Test
    void reportsRepliesWithoutAReasonOrWithoutJson() {
        assertThat(MidtransRejection.describe(JSON, json.readTree("{}"))).contains("message=\"NONE\"", "fields=[]");
        assertThat(MidtransRejection.describe(headers("text/html"), null)).isEqualTo("contentType=text/html body=NOT_JSON");
    }

    private static HttpHeaders headers(String contentType) {
        return HttpHeaders.of(Map.of("Content-Type", List.of(contentType)), (name, value) -> true);
    }
}
