package com.pasti_bisa.backend.modules.commerce.adapter.out.midtrans;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider.QrCodeAsset;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.MidtransNotification;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Component
class MidtransApiClient {
    private static final Logger log = LoggerFactory.getLogger(MidtransApiClient.class);
    private static final int MAX_QR_BYTES = 1024 * 1024;
    private static final int MAX_JSON_BYTES = 256 * 1024;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final JsonMapper json;
    private final boolean enabled;
    private final String serverKey;
    private final String signatureSecretKey;
    private final String snapUrl;
    private final String apiUrl;
    private final String notificationUrl;
    private final String finishRedirectUrl;
    private final MidtransActionUrlPolicy actionUrlPolicy;

    MidtransApiClient(JsonMapper json,
            @Value("${pastisiap.payment.midtrans.enabled:false}") boolean enabled,
            @Value("${pastisiap.payment.midtrans.server-key:}") String serverKey,
            @Value("${pastisiap.payment.midtrans.signature-secret-key:}") String signatureSecretKey,
            @Value("${pastisiap.payment.midtrans.snap-url}") String snapUrl,
            @Value("${pastisiap.payment.midtrans.api-url}") String apiUrl,
            @Value("${pastisiap.payment.midtrans.notification-url:}") String notificationUrl,
            @Value("${pastisiap.payment.midtrans.finish-redirect-url:}") String finishRedirectUrl,
            MidtransActionUrlPolicy actionUrlPolicy) {
        this.json = json;
        this.enabled = enabled;
        this.serverKey = serverKey;
        this.signatureSecretKey = signatureSecretKey.isBlank() ? serverKey : signatureSecretKey;
        this.snapUrl = snapUrl.strip();
        this.apiUrl = apiUrl.strip().replaceFirst("/+$", "");
        this.notificationUrl = notificationUrl.strip();
        this.finishRedirectUrl = finishRedirectUrl.strip();
        this.actionUrlPolicy = actionUrlPolicy;
    }

    boolean configured() {
        return enabled && !serverKey.isBlank() && !snapUrl.isBlank() && !apiUrl.isBlank();
    }

    JsonNode createSnap(Map<String, Object> payload) {
        ProviderResponse<String> response;
        try {
            response = sendJson(snapUrl, payload);
        } catch (TransportFailure e) {
            throw providerError(e.getMessage());
        }
        if (response.statusCode() != 201) {
            throw providerError("Midtrans rejected checkout creation");
        }
        return readBody(response);
    }

    JsonNode createCharge(Map<String, Object> payload, UUID orderId) {
        ProviderResponse<String> response;
        try {
            response = sendJson(apiUrl + "/charge", payload);
        } catch (TransportFailure e) {
            return recoverCharge(orderId, providerError(e.getMessage()), "TRANSPORT");
        }

        JsonNode body;
        try {
            body = readBody(response);
        } catch (BusinessException e) {
            log.warn("Midtrans charge rejected orderId={} httpStatus={} providerCode=UNKNOWN {}", orderId,
                response.statusCode(), MidtransRejection.describe(response.headers(), null));
            throw e;
        }
        String providerCode = field(body, "status_code");
        if ((response.statusCode() == 200 || response.statusCode() == 201) && semanticSuccess(providerCode)) {
            return body;
        }
        if (response.statusCode() == 406 || "406".equals(providerCode)) {
            return recoverCharge(orderId, providerError("Midtrans rejected charge creation"), "DUPLICATE_ORDER");
        }
        log.warn("Midtrans charge rejected orderId={} httpStatus={} providerCode={} {}", orderId,
            response.statusCode(), safeCode(providerCode), MidtransRejection.describe(response.headers(), body));
        throw providerError("Midtrans rejected charge creation");
    }

    ProviderResponse<String> statusResponse(UUID orderId) {
        try {
            return sendText(request(apiUrl + "/" + orderId + "/status").GET().build());
        } catch (TransportFailure e) {
            throw providerError(e.getMessage());
        }
    }

    QrCodeAsset qrCode(String providerUrl) {
        URI uri = actionUrlPolicy.requireAllowed(providerUrl);
        ProviderResponse<byte[]> response;
        try {
            response = sendBytes(request(uri.toString()).GET().build(), MAX_QR_BYTES);
        } catch (TransportFailure e) {
            throw providerError(e.getMessage());
        }
        String contentType = response.headers().firstValue("Content-Type").orElse("").split(";", 2)[0].strip();
        if (response.statusCode() != 200 || !"image/png".equalsIgnoreCase(contentType)
                || response.body().length == 0 || response.body().length > MAX_QR_BYTES) {
            throw providerError("Midtrans returned an invalid QR image");
        }
        return new QrCodeAsset(response.body(), "image/png");
    }

    boolean verify(MidtransNotification notification) {
        if (!configured() || notification.order_id() == null || notification.status_code() == null
                || notification.gross_amount() == null || notification.signature_key() == null
                || !notification.signature_key().matches("[0-9a-fA-F]{128}")) {
            return false;
        }
        try {
            var source = notification.order_id() + notification.status_code() + notification.gross_amount()
                + signatureSecretKey;
            byte[] expected = MessageDigest.getInstance("SHA-512").digest(source.getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(expected, HexFormat.of().parseHex(notification.signature_key()));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    String notificationUrl() {
        return notificationUrl;
    }

    String finishRedirectUrl() {
        return finishRedirectUrl;
    }

    URI requireAllowedAction(String value) {
        return actionUrlPolicy.requireAllowed(value);
    }

    private ProviderResponse<String> sendJson(String url, Map<String, Object> payload) {
        var builder = request(url).header("Content-Type", "application/json");
        if (!notificationUrl.isBlank()) {
            builder.header("X-Override-Notification", notificationUrl);
        }
        return sendText(builder.POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload))).build());
    }

    private HttpRequest.Builder request(String url) {
        var auth = Base64.getEncoder().encodeToString((serverKey + ":").getBytes(StandardCharsets.UTF_8));
        return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8))
            .header("Authorization", "Basic " + auth).header("Accept", "application/json");
    }

    private <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler) {
        try {
            return http.send(request, handler);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TransportFailure("Midtrans request was interrupted");
        } catch (IOException e) {
            throw new TransportFailure("Midtrans is temporarily unavailable");
        }
    }

    private ProviderResponse<String> sendText(HttpRequest request) {
        var response = send(request, HttpResponse.BodyHandlers.ofInputStream());
        return new ProviderResponse<>(response.statusCode(), response.headers(),
                new String(readBounded(response.body(), MAX_JSON_BYTES), StandardCharsets.UTF_8));
    }

    private ProviderResponse<byte[]> sendBytes(HttpRequest request, int maximumBytes) {
        var response = send(request, HttpResponse.BodyHandlers.ofInputStream());
        return new ProviderResponse<>(response.statusCode(), response.headers(), readBounded(response.body(), maximumBytes));
    }

    private byte[] readBounded(InputStream input, int maximumBytes) {
        try (input) {
            byte[] body = input.readNBytes(maximumBytes + 1);
            if (body.length > maximumBytes) throw new TransportFailure("Midtrans response exceeded the allowed size");
            return body;
        } catch (IOException exception) {
            throw new TransportFailure("Midtrans response could not be read");
        }
    }

    private JsonNode recoverCharge(UUID orderId, BusinessException original, String category) {
        ProviderResponse<String> recovered;
        try {
            recovered = sendText(request(apiUrl + "/" + orderId + "/status").GET().build());
        } catch (TransportFailure e) {
            log.warn("Midtrans charge recovery failed orderId={} category={} reason=STATUS_UNAVAILABLE", orderId, category);
            throw original;
        }
        JsonNode body = readBody(recovered);
        String providerCode = field(body, "status_code");
        if (recovered.statusCode() == 200 && semanticSuccess(providerCode)
                && field(body, "order_id") != null && field(body, "transaction_id") != null) {
            log.info("Midtrans charge recovered orderId={} category={} providerCode={}", orderId, category,
                safeCode(providerCode));
            return body;
        }
        String result = recovered.statusCode() == 404 || "404".equals(providerCode) ? "NOT_FOUND" : "INVALID_STATUS";
        log.warn("Midtrans charge recovery failed orderId={} category={} result={} httpStatus={} providerCode={}",
            orderId, category, result, recovered.statusCode(), safeCode(providerCode));
        throw original;
    }

    private static boolean semanticSuccess(String providerCode) {
        return providerCode != null && providerCode.matches("20[0-2]");
    }

    private static String safeCode(String providerCode) {
        return providerCode != null && providerCode.matches("[0-9]{3}") ? providerCode : "UNKNOWN";
    }

    JsonNode readBody(ProviderResponse<String> response) {
        try {
            return json.readTree(response.body());
        } catch (tools.jackson.core.JacksonException e) {
            throw providerError("Midtrans returned an invalid response");
        }
    }

    static String field(JsonNode body, String key) {
        var node = body.path(key);
        if (node.isNumber() && ("gross_amount".equals(key) || "status_code".equals(key))) {
            return node.asString();
        }
        return node.isString() && !node.asString().isBlank() ? node.asString() : null;
    }

    static BusinessException providerError(String message) {
        return new BusinessException(502, "PAYMENT_PROVIDER_ERROR", message);
    }

    record ProviderResponse<T>(int statusCode, java.net.http.HttpHeaders headers, T body) {}

    private static final class TransportFailure extends RuntimeException {
        private TransportFailure(String message) {
            super(message);
        }
    }
}
