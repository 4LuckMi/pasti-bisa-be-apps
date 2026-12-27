package com.pasti_bisa.backend;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class MidtransCoreApiIntegrationTests {
    private static final String SERVER_KEY = "core-api-test-only";
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Map<String, JsonNode> CHARGE_REQUESTS = new ConcurrentHashMap<>();
    private static final Map<String, Map<String, Object>> STATUSES = new ConcurrentHashMap<>();
    private static final Map<String, AtomicInteger> CHARGE_CALLS = new ConcurrentHashMap<>();
    private static final Map<String, AtomicInteger> STATUS_CALLS = new ConcurrentHashMap<>();
    private static final AtomicBoolean DROP_NEXT_CHARGE_RESPONSE = new AtomicBoolean();
    private static final AtomicBoolean DROP_NEXT_CHARGE_WITHOUT_CREATE = new AtomicBoolean();
    private static final AtomicBoolean REJECT_NEXT_CHARGE = new AtomicBoolean();
    private static final AtomicBoolean MALFORMED_NEXT_CHARGE_RESPONSE = new AtomicBoolean();
    private static final byte[] QR_PNG = new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 1, 2, 3};
    private static final HttpServer MIDTRANS = startMidtrans();

    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;

    @DynamicPropertySource
    static void configureMidtrans(DynamicPropertyRegistry registry) {
        String base = base();
        registry.add("pastisiap.payment.midtrans.enabled", () -> true);
        registry.add("pastisiap.payment.midtrans.server-key", () -> SERVER_KEY);
        registry.add("pastisiap.payment.midtrans.snap-url", () -> base + "/snap");
        registry.add("pastisiap.payment.midtrans.api-url", () -> base + "/v2");
        registry.add("pastisiap.payment.midtrans.notification-url", () -> "https://api.example.test/api/v1/payments/webhooks/midtrans");
        registry.add("pastisiap.payment.midtrans.finish-redirect-url", () -> "https://app.example.test/pembayaran/status");
        registry.add("pastisiap.payment.midtrans.action-allowed-hosts", () -> "127.0.0.1");
        registry.add("pastisiap.payment.method-selection.enabled", () -> true);
        registry.add("pastisiap.payment.midtrans.allowed-methods",
            () -> "QRIS,BCA_VA,BNI_VA,BRI_VA,MANDIRI_BILL,GOPAY,SHOPEEPAY,CREDIT_CARD");
        registry.add("pastisiap.payment.core-api.enabled", () -> true);
        registry.add("pastisiap.payment.midtrans.core-methods",
            () -> "QRIS,BCA_VA,BNI_VA,BRI_VA,MANDIRI_BILL,GOPAY,SHOPEEPAY");
    }

    @AfterAll
    static void stopMidtrans() {
        MIDTRANS.stop(0);
    }

    @Test
    void coreMethodsPersistRecoverablePresentationsAndCardStaysOnSnap() throws Exception {
        var student = new Student();
        var methods = student.getJson("/payment-methods");
        assertThat(method(methods, "QRIS").path("paymentFlow").asString()).isEqualTo("CORE_API");
        assertThat(method(methods, "BCA_VA").path("paymentFlow").asString()).isEqualTo("CORE_API");
        assertThat(method(methods, "CREDIT_CARD").path("paymentFlow").asString()).isEqualTo("SNAP_REDIRECT");

        var expectations = Map.of(
            "QRIS", "QR_CODE",
            "BCA_VA", "VIRTUAL_ACCOUNT",
            "BNI_VA", "VIRTUAL_ACCOUNT",
            "BRI_VA", "VIRTUAL_ACCOUNT",
            "MANDIRI_BILL", "BILL_PAYMENT",
            "GOPAY", "E_WALLET",
            "SHOPEEPAY", "E_WALLET");

        for (var expected : expectations.entrySet()) {
            UUID plan = plan();
            JsonNode checkout = student.checkout(plan, expected.getKey(), UUID.randomUUID().toString());
            String id = checkout.path("id").asString();
            assertThat(checkout.path("paymentFlow").asString()).isEqualTo("CORE_API");
            assertThat(checkout.path("redirectUrl").isNull()).isTrue();
            assertThat(checkout.path("presentation").path("type").asString()).isEqualTo(expected.getValue());
            assertThat(student.getJson("/checkout-sessions/" + id)).isEqualTo(checkout);
            assertThat(jdbc.queryForObject("SELECT payment_flow FROM purchase_order WHERE id=?", String.class,
                UUID.fromString(id))).isEqualTo("CORE_API");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM payment_presentation WHERE order_id=?", Integer.class,
                UUID.fromString(id))).isOne();
            assertPayload(CHARGE_REQUESTS.get(id), expected.getKey());

            if ("QRIS".equals(expected.getKey())) {
                var qr = student.get("/checkout-sessions/" + id + "/qr");
                assertThat(qr.statusCode()).isEqualTo(200);
                assertThat(qr.headers().firstValue("Content-Type")).contains("image/png");
                assertThat(qr.body()).isEqualTo(QR_PNG);
                var download = student.get("/checkout-sessions/" + id + "/qr?download=true");
                assertThat(download.headers().firstValue("Content-Disposition").orElseThrow()).contains("attachment");
                assertThat(new Student().get("/checkout-sessions/" + id + "/qr").statusCode()).isEqualTo(404);
            }
        }

        JsonNode card = student.checkout(plan(), "CREDIT_CARD", UUID.randomUUID().toString());
        assertThat(card.path("paymentFlow").asString()).isEqualTo("SNAP_REDIRECT");
        assertThat(card.path("presentation").isNull()).isTrue();
        assertThat(card.path("redirectUrl").asString()).contains("/snap/v3/redirection/");
    }

    @Test
    void lostCoreChargeResponseRecoversByOrderIdWithoutDuplicateCharge() throws Exception {
        var student = new Student();
        UUID plan = plan();
        String key = UUID.randomUUID().toString();
        DROP_NEXT_CHARGE_RESPONSE.set(true);

        JsonNode checkout = student.checkout(plan, "QRIS", key);
        String id = checkout.path("id").asString();
        assertThat(checkout.path("presentation").path("type").asString()).isEqualTo("QR_CODE");
        assertThat(CHARGE_CALLS.get(id).get()).isOne();
        assertThat(student.checkout(plan, "QRIS", key)).isEqualTo(checkout);
        assertThat(CHARGE_CALLS.get(id).get()).isOne();
    }

    @Test
    void semanticNotFoundDoesNotBecomeIncompleteChargeAndSameKeyCanRetryImmediately(CapturedOutput output) throws Exception {
        var student = new Student();
        UUID plan = plan();
        String key = UUID.randomUUID().toString();
        DROP_NEXT_CHARGE_WITHOUT_CREATE.set(true);

        var failed = student.checkoutResponse(plan, "BCA_VA", key);
        assertThat(failed.statusCode()).isEqualTo(502);
        JsonNode error = JSON.readTree(failed.body());
        assertThat(error.path("code").asString()).isEqualTo("PAYMENT_PROVIDER_ERROR");
        assertThat(error.path("message").asString()).doesNotContain("incomplete charge");
        UUID id = jdbc.queryForObject("SELECT id FROM purchase_order WHERE idempotency_key=?", UUID.class, key);
        assertThat(output).contains("orderId=" + id, "providerCode=404").doesNotContain(SERVER_KEY);
        assertThat(jdbc.queryForObject("SELECT checkout_claim_until FROM purchase_order WHERE id=?",
            java.time.OffsetDateTime.class, id)).isNull();

        JsonNode checkout = student.checkout(plan, "BCA_VA", key);
        assertThat(checkout.path("id").asString()).isEqualTo(id.toString());
        assertThat(checkout.path("presentation").path("type").asString()).isEqualTo("VIRTUAL_ACCOUNT");
        assertThat(CHARGE_CALLS.get(id.toString()).get()).isEqualTo(2);
    }

    @Test
    void duplicateOrderRecoversExistingTransactionWithoutChangingTheLocalOrder() throws Exception {
        var student = new Student();
        UUID plan = plan();
        String key = UUID.randomUUID().toString();
        DROP_NEXT_CHARGE_WITHOUT_CREATE.set(true);
        assertThat(student.checkoutResponse(plan, "BCA_VA", key).statusCode()).isEqualTo(502);
        UUID id = jdbc.queryForObject("SELECT id FROM purchase_order WHERE idempotency_key=?", UUID.class, key);
        STATUSES.put(id.toString(), bankTransferStatus(id.toString()));

        JsonNode checkout = student.checkout(plan, "BCA_VA", key);
        assertThat(checkout.path("id").asString()).isEqualTo(id.toString());
        assertThat(checkout.path("presentation").path("accountNumber").asString()).isEqualTo("1234567890123456");
        assertThat(CHARGE_CALLS.get(id.toString()).get()).isEqualTo(2);
        assertThat(STATUS_CALLS.get(id.toString()).get()).isEqualTo(2);
    }

    @Test
    void deterministicRejectionDoesNotRunRecoveryAndReleasesTheClaim() throws Exception {
        var student = new Student();
        UUID plan = plan();
        String key = UUID.randomUUID().toString();
        REJECT_NEXT_CHARGE.set(true);

        assertThat(student.checkoutResponse(plan, "QRIS", key).statusCode()).isEqualTo(502);
        UUID id = jdbc.queryForObject("SELECT id FROM purchase_order WHERE idempotency_key=?", UUID.class, key);
        assertThat(STATUS_CALLS.getOrDefault(id.toString(), new AtomicInteger()).get()).isZero();
        assertThat(jdbc.queryForObject("SELECT checkout_claim_until FROM purchase_order WHERE id=?",
            java.time.OffsetDateTime.class, id)).isNull();
        assertThat(student.checkout(plan, "QRIS", key).path("id").asString()).isEqualTo(id.toString());
    }

    @Test
    void malformedSuccessDoesNotPersistPresentationAndSameKeyCanRetry() throws Exception {
        var student = new Student();
        UUID plan = plan();
        String key = UUID.randomUUID().toString();
        MALFORMED_NEXT_CHARGE_RESPONSE.set(true);

        assertThat(student.checkoutResponse(plan, "BCA_VA", key).statusCode()).isEqualTo(502);
        UUID id = jdbc.queryForObject("SELECT id FROM purchase_order WHERE idempotency_key=?", UUID.class, key);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM payment_presentation WHERE order_id=?", Integer.class, id))
            .isZero();
        assertThat(jdbc.queryForObject("SELECT checkout_claim_until FROM purchase_order WHERE id=?",
            java.time.OffsetDateTime.class, id)).isNull();

        JsonNode checkout = student.checkout(plan, "BCA_VA", key);
        assertThat(checkout.path("presentation").path("type").asString()).isEqualTo("VIRTUAL_ACCOUNT");
        assertThat(CHARGE_CALLS.get(id.toString()).get()).isEqualTo(2);
    }

    @Test
    void ownerCanRefreshPaidStatusAndMembershipIsActivatedOnce() throws Exception {
        var student = new Student();
        JsonNode checkout = student.checkout(plan(), "BCA_VA", UUID.randomUUID().toString());
        String id = checkout.path("id").asString();
        var paid = new LinkedHashMap<>(STATUSES.get(id));
        paid.put("status_code", "200");
        paid.put("transaction_status", "settlement");
        paid.put("fraud_status", "accept");
        STATUSES.put(id, paid);

        JsonNode refreshed = student.postJson("/payments/" + id + "/refresh");
        assertThat(refreshed.path("status").asString()).isEqualTo("PAID");
        assertThat(student.getJson("/users/current/membership").path("tier").asString()).isEqualTo("PREMIUM");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM entitlement_grant WHERE order_id=?", Integer.class,
            UUID.fromString(id))).isOne();
        int statusCalls = STATUS_CALLS.get(id).get();
        assertThat(student.postJson("/payments/" + id + "/refresh").path("status").asString()).isEqualTo("PAID");
        assertThat(STATUS_CALLS.get(id).get()).isEqualTo(statusCalls);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM entitlement_grant WHERE order_id=?", Integer.class,
            UUID.fromString(id))).isOne();

        assertThat(new Student().post("/payments/" + id + "/refresh").statusCode()).isEqualTo(404);
    }

    @Test
    void discountedCoreChargeUsesThePayableAmountAndConsumesVoucherOnRefresh() throws Exception {
        var student = new Student();
        UUID plan = plan();
        String code = "C-" + UUID.randomUUID().toString().toUpperCase(java.util.Locale.ROOT);
        jdbc.update("""
            INSERT INTO voucher(id,code,plan_id,discount_minor,starts_at,ends_at,total_quota,per_account_limit,active)
            VALUES(?,?,?,10000,now()-interval '1 minute',now()+interval '1 hour',1,1,true)
            """, UUID.randomUUID(), code, plan);

        var response = student.checkoutResponse(plan, "BCA_VA", UUID.randomUUID().toString(), code);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        var checkout = JSON.readTree(response.body());
        String id = checkout.path("id").asString();
        assertThat(checkout.path("amountMinor").asLong()).isEqualTo(40000);
        assertThat(CHARGE_REQUESTS.get(id).path("transaction_details").path("gross_amount").asLong()).isEqualTo(40000);
        assertThat(CHARGE_REQUESTS.get(id).path("item_details").path(0).path("price").asLong()).isEqualTo(40000);
        assertThat(jdbc.queryForObject("SELECT status FROM voucher_redemption WHERE order_id=?", String.class,
            UUID.fromString(id))).isEqualTo("RESERVED");

        var paid = new LinkedHashMap<>(STATUSES.get(id));
        paid.put("status_code", "200");
        paid.put("transaction_status", "settlement");
        paid.put("fraud_status", "accept");
        STATUSES.put(id, paid);
        assertThat(student.postJson("/payments/" + id + "/refresh").path("status").asString()).isEqualTo("PAID");
        assertThat(jdbc.queryForObject("SELECT status FROM voucher_redemption WHERE order_id=?", String.class,
            UUID.fromString(id))).isEqualTo("USED");
    }

    private void assertPayload(JsonNode payload, String method) {
        assertThat(payload).isNotNull();
        assertThat(payload.path("transaction_details").path("gross_amount").asLong()).isEqualTo(50000);
        assertThat(payload.path("custom_expiry").path("expiry_duration").asInt()).isEqualTo(24);
        switch (method) {
            case "QRIS" -> assertThat(payload.path("payment_type").asString()).isEqualTo("qris");
            case "BCA_VA" -> assertBankTransfer(payload, "bca");
            case "BNI_VA" -> assertBankTransfer(payload, "bni");
            case "BRI_VA" -> assertBankTransfer(payload, "bri");
            case "MANDIRI_BILL" -> assertThat(payload.path("payment_type").asString()).isEqualTo("echannel");
            case "GOPAY" -> assertThat(payload.path("payment_type").asString()).isEqualTo("gopay");
            case "SHOPEEPAY" -> assertThat(payload.path("payment_type").asString()).isEqualTo("shopeepay");
            default -> throw new AssertionError("Unexpected method: " + method);
        }
    }

    private static void assertBankTransfer(JsonNode payload, String bank) {
        assertThat(payload.path("payment_type").asString()).isEqualTo("bank_transfer");
        assertThat(payload.path("bank_transfer").path("bank").asString()).isEqualTo(bank);
    }

    private UUID plan() {
        UUID id = UUID.randomUUID();
        String code = "CORE-" + id;
        jdbc.update("""
            INSERT INTO plan(id,code,name,months,amount_minor,currency,benefits,active,family_code,revision)
            VALUES(?,?,'Core API Premium',1,50000,'IDR','{}',true,?,1)
            """, id, code, code);
        return id;
    }

    private static JsonNode method(JsonNode response, String code) {
        for (JsonNode item : response.path("items")) {
            if (code.equals(item.path("code").asString())) {
                return item;
            }
        }
        throw new AssertionError("Payment method not found: " + code);
    }

    private class Student {
        final HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();
        final String csrf;

        Student() throws Exception {
            String initial = getJson("/csrf").path("token").asString();
            var details = Map.of("email", "core-" + UUID.randomUUID() + "@example.com", "displayName", "Core Test",
                "password", "Integration123!");
            var register = request("/auth/register").header("Content-Type", "application/json")
                .header("X-CSRF-TOKEN", initial).POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(details))).build();
            assertThat(client.send(register, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(201);
            csrf = getJson("/csrf").path("token").asString();
        }

        JsonNode checkout(UUID plan, String method, String key) throws Exception {
            var response = checkoutResponse(plan, method, key);
            assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
            return JSON.readTree(response.body());
        }

        HttpResponse<String> checkoutResponse(UUID plan, String method, String key) throws Exception {
            return checkoutResponse(plan, method, key, null);
        }

        HttpResponse<String> checkoutResponse(UUID plan, String method, String key, String voucherCode) throws Exception {
            var body = new LinkedHashMap<String, Object>(Map.of("planId", plan, "paymentMethod", method));
            if (voucherCode != null) {
                body.put("voucherCode", voucherCode);
            }
            return client.send(request("/checkout-sessions").header("Content-Type", "application/json")
                .header("X-CSRF-TOKEN", csrf).header("Idempotency-Key", key)
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build(),
                HttpResponse.BodyHandlers.ofString());
        }

        JsonNode postJson(String path) throws Exception {
            var response = post(path);
            assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
            return JSON.readTree(response.body());
        }

        HttpResponse<String> post(String path) throws Exception {
            return client.send(request(path).header("X-CSRF-TOKEN", csrf)
                .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
        }

        JsonNode getJson(String path) throws Exception {
            var response = get(path);
            assertThat(response.statusCode()).as(new String(response.body(), StandardCharsets.UTF_8)).isEqualTo(200);
            return JSON.readTree(response.body());
        }

        HttpResponse<byte[]> get(String path) throws Exception {
            return client.send(request(path).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
        }
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path));
    }

    private static HttpServer startMidtrans() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/snap", exchange -> {
                try (exchange) {
                    if (!authorized(exchange)) {
                        reply(exchange, 401, Map.of());
                        return;
                    }
                    JsonNode payload = JSON.readTree(exchange.getRequestBody());
                    String id = payload.path("transaction_details").path("order_id").asString();
                    reply(exchange, 201, Map.of("token", "snap-" + id,
                        "redirect_url", "https://app.sandbox.midtrans.com/snap/v3/redirection/" + id));
                }
            });
            server.createContext("/v2", exchange -> {
                try (exchange) {
                    if (!authorized(exchange)) {
                        reply(exchange, 401, Map.of());
                        return;
                    }
                    if ("/v2/charge".equals(exchange.getRequestURI().getPath())) {
                        charge(exchange);
                        return;
                    }
                    String[] path = exchange.getRequestURI().getPath().split("/");
                    String id = path.length > 2 ? path[2] : "";
                    STATUS_CALLS.computeIfAbsent(id, ignored -> new AtomicInteger()).incrementAndGet();
                    reply(exchange, 200, STATUSES.getOrDefault(id,
                        Map.of("status_code", "404", "status_message", "Transaction doesn't exist.")));
                }
            });
            server.createContext("/qr", exchange -> {
                try (exchange) {
                    if (!authorized(exchange)) {
                        reply(exchange, 401, Map.of());
                        return;
                    }
                    exchange.getResponseHeaders().set("Content-Type", "image/png");
                    exchange.sendResponseHeaders(200, QR_PNG.length);
                    exchange.getResponseBody().write(QR_PNG);
                }
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void charge(HttpExchange exchange) throws IOException {
        JsonNode payload = JSON.readTree(exchange.getRequestBody());
        String id = payload.path("transaction_details").path("order_id").asString();
        CHARGE_REQUESTS.put(id, payload);
        CHARGE_CALLS.computeIfAbsent(id, ignored -> new AtomicInteger()).incrementAndGet();
        if (DROP_NEXT_CHARGE_WITHOUT_CREATE.getAndSet(false)) {
            exchange.close();
            return;
        }
        if (REJECT_NEXT_CHARGE.getAndSet(false)) {
            reply(exchange, 400, Map.of("status_code", "400", "status_message", "Invalid payment request"));
            return;
        }
        if (STATUSES.containsKey(id)) {
            reply(exchange, 406, Map.of("status_code", "406", "status_message", "Order ID has been used"));
            return;
        }
        if (MALFORMED_NEXT_CHARGE_RESPONSE.getAndSet(false)) {
            reply(exchange, 201, Map.of("status_code", "201", "order_id", id));
            return;
        }

        String paymentType = payload.path("payment_type").asString();
        long amount = payload.path("transaction_details").path("gross_amount").asLong();
        var response = new LinkedHashMap<String, Object>();
        response.put("status_code", "201");
        response.put("order_id", id);
        response.put("transaction_id", "transaction-" + id);
        response.put("transaction_status", "pending");
        response.put("gross_amount", amount + ".00");
        response.put("currency", "IDR");
        response.put("payment_type", paymentType);
        switch (paymentType) {
            case "qris" -> response.put("actions", List.of(Map.of("name", "generate-qr-code", "url", base() + "/qr/" + id)));
            case "bank_transfer" -> response.put("va_numbers", List.of(Map.of(
                "bank", payload.path("bank_transfer").path("bank").asString(), "va_number", "1234567890123456")));
            case "echannel" -> {
                response.put("biller_code", "70012");
                response.put("bill_key", "123456789012");
            }
            case "gopay", "shopeepay" -> response.put("actions", List.of(
                Map.of("name", "deeplink-redirect", "url", base() + "/wallet/" + id),
                Map.of("name", "generate-qr-code", "url", base() + "/qr/" + id)));
            default -> throw new IllegalArgumentException("Unsupported payment type: " + paymentType);
        }
        STATUSES.put(id, response);
        if (DROP_NEXT_CHARGE_RESPONSE.getAndSet(false)) {
            exchange.close();
            return;
        }
        reply(exchange, 201, response);
    }

    private static Map<String, Object> bankTransferStatus(String id) {
        var response = new LinkedHashMap<String, Object>();
        response.put("status_code", "201");
        response.put("order_id", id);
        response.put("transaction_id", "transaction-" + id);
        response.put("transaction_status", "pending");
        response.put("gross_amount", "50000.00");
        response.put("currency", "IDR");
        response.put("payment_type", "bank_transfer");
        response.put("va_numbers", List.of(Map.of("bank", "bca", "va_number", "1234567890123456")));
        return response;
    }

    private static String base() {
        return "http://127.0.0.1:" + MIDTRANS.getAddress().getPort();
    }

    private static boolean authorized(HttpExchange exchange) {
        String encoded = Base64.getEncoder().encodeToString((SERVER_KEY + ":").getBytes(StandardCharsets.UTF_8));
        return ("Basic " + encoded).equals(exchange.getRequestHeaders().getFirst("Authorization"));
    }

    private static void reply(HttpExchange exchange, int code, Map<?, ?> body) throws IOException {
        byte[] data = JSON.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(code, data.length);
        exchange.getResponseBody().write(data);
    }
}
