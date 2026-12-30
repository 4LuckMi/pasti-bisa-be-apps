package com.pasti_bisa.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/** Batas pendaftaran dihitung per alamat pengunjung yang dikirim proxy, bukan per alamat proxy. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "pastisiap.security.rate-limit.enabled=true")
class VisitorAddressIntegrationTests {
    private static final int REGISTER_LIMIT = 100;

    @LocalServerPort int port;
    private final HttpClient client = HttpClient.newHttpClient();

    private int register(String forwardedFor) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/auth/register"))
                .header("Content-Type", "application/json").header("X-Forwarded-For", forwardedFor)
                .POST(HttpRequest.BodyPublishers.ofString("{}")).build();
        return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @Test
    void registrationLimitIsCountedPerVisitor() throws Exception {
        for (int n = 0; n < REGISTER_LIMIT; n++) {
            assertThat(register("203.0.113.7")).isNotEqualTo(429);
        }
        assertThat(register("203.0.113.7")).isEqualTo(429);
        assertThat(register("203.0.113.8")).isNotEqualTo(429);
        // Alamat yang ditulis sendiri oleh pengunjung berada di kiri dan tidak dipercaya.
        assertThat(register("198.51.100.1, 203.0.113.7")).isEqualTo(429);
    }
}
