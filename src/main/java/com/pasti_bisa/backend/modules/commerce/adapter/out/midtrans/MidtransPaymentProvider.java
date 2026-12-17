package com.pasti_bisa.backend.modules.commerce.adapter.out.midtrans;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.MidtransNotification;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Component
public class MidtransPaymentProvider implements PaymentProvider {
    private static final DateTimeFormatter SNAP_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss Z", Locale.ROOT)
        .withZone(ZoneId.of("Asia/Jakarta"));
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final JsonMapper json;
    private final boolean enabled;
    private final String serverKey;
    private final String signatureSecretKey;
    private final String snapUrl;
    private final String apiUrl;
    private final String notificationUrl;
    private final String finishRedirectUrl;

    public MidtransPaymentProvider(JsonMapper json,
            @Value("${pastisiap.payment.midtrans.enabled:false}") boolean enabled,
            @Value("${pastisiap.payment.midtrans.server-key:}") String serverKey,
            @Value("${pastisiap.payment.midtrans.signature-secret-key:}") String signatureSecretKey,
            @Value("${pastisiap.payment.midtrans.snap-url}") String snapUrl,
            @Value("${pastisiap.payment.midtrans.api-url}") String apiUrl,
            @Value("${pastisiap.payment.midtrans.notification-url:}") String notificationUrl,
            @Value("${pastisiap.payment.midtrans.finish-redirect-url:}") String finishRedirectUrl) {
        this.json = json;
        this.enabled = enabled;
        this.serverKey = serverKey;
        this.signatureSecretKey = signatureSecretKey.isBlank() ? serverKey : signatureSecretKey;
        this.snapUrl = snapUrl;
        this.apiUrl = apiUrl.strip().replaceFirst("/+$", "");
        this.notificationUrl = notificationUrl.strip();
        this.finishRedirectUrl = finishRedirectUrl.strip();
    }

    @Override
    public boolean configured() {
        return enabled && !serverKey.isBlank() && !snapUrl.isBlank() && !apiUrl.isBlank();
    }

    @Override
    public CheckoutResult create(UUID orderId, long amount, String email, String itemName, Instant expiresAt) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("transaction_details", Map.of("order_id", orderId.toString(), "gross_amount", amount));
        payload.put("customer_details", Map.of("email", email));
        payload.put("item_details",
                List.of(Map.of("id", orderId.toString(), "price", amount, "quantity", 1, "name", itemName)));
        payload.put("expiry", Map.of("start_time", SNAP_TIME.format(expiresAt.minus(Duration.ofHours(24))),
                "unit", "hour", "duration", 24));
        if (!finishRedirectUrl.isBlank()) {
            payload.put("callbacks", Map.of("finish", finishRedirectUrl));
        }

        var request = request(snapUrl).header("Content-Type", "application/json");
        if (!notificationUrl.isBlank()) {
            request.header("X-Override-Notification", notificationUrl);
        }
        var response = send(request.POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload))).build());
        if (response.statusCode() != 201) {
            throw providerError("Midtrans rejected checkout creation");
        }

        var body = readBody(response);
        var token = field(body, "token");
        var redirect = field(body, "redirect_url");
        if (token == null || token.length() > 255 || redirect == null || redirect.length() > 500) {
            throw providerError("Midtrans returned an incomplete checkout");
        }
        return new CheckoutResult(orderId.toString(), token, redirect);
    }

    @Override
    public Optional<TransactionStatus> status(UUID orderId) {
        var response = send(request(apiUrl + "/" + orderId + "/status").GET().build());
        if (response.statusCode() != 200 && response.statusCode() != 404) {
            throw providerError("Midtrans transaction status is temporarily unavailable");
        }

        var body = readBody(response);
        var code = field(body, "status_code");
        if ((response.statusCode() == 404 && code == null) || "404".equals(code)) {
            // Snap has no Core API status until the customer selects a payment method.
            return Optional.empty();
        }
        var id = field(body, "order_id");
        var transaction = field(body, "transaction_id");
        var status = field(body, "transaction_status");
        var amount = field(body, "gross_amount");
        var fraud = field(body, "fraud_status");
        if (!orderId.toString().equals(id) || transaction == null || transaction.length() > 80
                || status == null || status.length() > 48 || code == null || !code.matches("[1-5][0-9]{2}")
                || amount == null || (fraud != null && fraud.length() > 32)) {
            throw providerError("Midtrans returned an incomplete transaction status");
        }
        try {
            return Optional.of(new TransactionStatus(id, transaction, new BigDecimal(amount), field(body, "currency"),
                status, code, fraud, field(body, "payment_type")));
        } catch (NumberFormatException e) {
            throw providerError("Midtrans returned an invalid transaction amount");
        }
    }

    @Override
    public boolean verify(MidtransNotification n) {
        if (!configured() || n.order_id() == null || n.status_code() == null || n.gross_amount() == null
                || n.signature_key() == null || !n.signature_key().matches("[0-9a-fA-F]{128}")) {
            return false;
        }
        try {
            var source = n.order_id() + n.status_code() + n.gross_amount() + signatureSecretKey;
            byte[] expected = MessageDigest.getInstance("SHA-512").digest(source.getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(expected, HexFormat.of().parseHex(n.signature_key()));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private HttpRequest.Builder request(String url) {
        var auth = Base64.getEncoder().encodeToString((serverKey + ":").getBytes(StandardCharsets.UTF_8));
        return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8))
            .header("Authorization", "Basic " + auth).header("Accept", "application/json");
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw providerError("Midtrans request was interrupted");
        } catch (IOException e) {
            throw providerError("Midtrans is temporarily unavailable");
        }
    }

    private JsonNode readBody(HttpResponse<String> response) {
        try {
            return json.readTree(response.body());
        } catch (tools.jackson.core.JacksonException e) {
            throw providerError("Midtrans returned an invalid response");
        }
    }

    private static String field(JsonNode body, String key) {
        var node = body.path(key);
        if (node.isNumber() && ("gross_amount".equals(key) || "status_code".equals(key))) {
            return node.asString();
        }
        return node.isString() && !node.asString().isBlank() ? node.asString() : null;
    }

    private static BusinessException providerError(String message) {
        return new BusinessException(502, "PAYMENT_PROVIDER_ERROR", message);
    }
}
