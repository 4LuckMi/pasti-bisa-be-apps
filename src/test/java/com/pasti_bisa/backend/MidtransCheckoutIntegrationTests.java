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
import java.security.MessageDigest;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import com.pasti_bisa.backend.modules.commerce.application.CommerceService;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentMethod;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MidtransCheckoutIntegrationTests {
    private static final String SERVER_KEY = "midtrans-test-only";
    private static final String SIGNATURE_KEY = "webhook-test-only";
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Map<String, Map<String, String>> STATUSES = new ConcurrentHashMap<>();
    private static final List<String> SNAP_CALLS = new CopyOnWriteArrayList<>();
    private static final Map<String, String> SNAP_NOTIFICATION_URLS = new ConcurrentHashMap<>();
    private static final Map<String, String> SNAP_FINISH_URLS = new ConcurrentHashMap<>();
    private static final Map<String, String> SNAP_PAYMENT_METHODS = new ConcurrentHashMap<>();
    private static final AtomicBoolean FAIL_SNAP = new AtomicBoolean();
    private static volatile CountDownLatch snapEntered;
    private static volatile CountDownLatch releaseSnap;
    private static final HttpServer MIDTRANS = startMidtrans();

    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired CommerceService commerce;
    @Autowired PaymentProvider paymentProvider;

    @DynamicPropertySource
    static void configureMidtrans(DynamicPropertyRegistry registry) {
        String base = "http://127.0.0.1:" + MIDTRANS.getAddress().getPort();
        registry.add("pastisiap.payment.midtrans.enabled", () -> true);
        registry.add("pastisiap.payment.midtrans.server-key", () -> SERVER_KEY);
        registry.add("pastisiap.payment.midtrans.signature-secret-key", () -> SIGNATURE_KEY);
        registry.add("pastisiap.payment.midtrans.snap-url", () -> base + "/snap");
        registry.add("pastisiap.payment.midtrans.api-url", () -> base + "/v2");
        registry.add("pastisiap.payment.midtrans.notification-url", () -> "https://api-staging.example.test/api/v1/payments/webhooks/midtrans");
        registry.add("pastisiap.payment.midtrans.finish-redirect-url", () -> "https://staging.example.test/payment/status");
        registry.add("pastisiap.payment.method-selection.enabled", () -> true);
        registry.add("pastisiap.payment.midtrans.allowed-methods", () -> "QRIS,BCA_VA");
    }

    @AfterAll
    static void stopMidtrans() {
        MIDTRANS.stop(0);
    }

    @Test
    void checkoutSurvivesProviderFailureAndConcurrentRetryUsesOneOrder() throws Exception {
        var student = new Student();
        UUID plan = plan();
        String key = UUID.randomUUID().toString();
        FAIL_SNAP.set(true);
        assertStatus(student.checkout(plan, key), 502);
        UUID id = jdbc.queryForObject("SELECT id FROM purchase_order WHERE idempotency_key=?", UUID.class, key);
        assertThat(jdbc.queryForObject("SELECT provider_order_id FROM purchase_order WHERE id=?", String.class, id))
            .isEqualTo(id.toString());
        assertThat(jdbc.queryForObject("SELECT checkout_claim_until FROM purchase_order WHERE id=?",
            OffsetDateTime.class, id)).isNull();

        snapEntered = new CountDownLatch(1);
        releaseSnap = new CountDownLatch(1);
        try {
            var retry = student.client.sendAsync(student.checkoutRequest(plan, key), HttpResponse.BodyHandlers.ofString());
            assertThat(snapEntered.await(5, TimeUnit.SECONDS)).isTrue();
            assertStatus(student.checkout(plan, key), 409);
            releaseSnap.countDown();
            var checkout = assertStatus(retry.get(10, TimeUnit.SECONDS), 201);
            assertThat(checkout.path("id").asString()).isEqualTo(id.toString());
            assertThat(checkout.path("paymentMethod").asString()).isEqualTo("QRIS");
            assertThat(checkout.path("redirectUrl").asString()).endsWith(id.toString());
            assertThat(jdbc.queryForObject("SELECT selected_payment_method FROM purchase_order WHERE id=?", String.class, id))
                .isEqualTo("QRIS");
            assertThat(SNAP_PAYMENT_METHODS.get(id.toString())).isEqualTo("qris");
            assertThat(SNAP_NOTIFICATION_URLS.get(id.toString()))
                .isEqualTo("https://api-staging.example.test/api/v1/payments/webhooks/midtrans");
            assertThat(SNAP_FINISH_URLS.get(id.toString()))
                .isEqualTo("https://staging.example.test/payment/status");
            assertThat(assertStatus(student.checkout(plan, key), 201)).isEqualTo(checkout);
            assertThat(SNAP_CALLS.stream().filter(id.toString()::equals)).hasSize(2);
            assertThat(assertStatus(student.checkout(plan, key, PaymentMethod.BCA_VA), 409).path("code").asString())
                .isEqualTo("IDEMPOTENCY_CONFLICT");
            assertThat(assertStatus(student.checkout(plan(), key), 409).path("code").asString()).isEqualTo("IDEMPOTENCY_CONFLICT");
        } finally {
            releaseSnap.countDown();
            snapEntered = null;
            releaseSnap = null;
        }
    }

    @Test
    void paymentMethodAvailabilityAndValidationMatchSnapPayload() throws Exception {
        var student = new Student();
        var methods = student.get("/payment-methods");
        assertThat(methods.path("selectionEnabled").asBoolean()).isTrue();
        assertThat(method(methods, "QRIS").path("enabled").asBoolean()).isTrue();
        assertThat(method(methods, "BCA_VA").path("enabled").asBoolean()).isTrue();
        assertThat(method(methods, "SHOPEEPAY").path("enabled").asBoolean()).isFalse();

        UUID legacyOrder = UUID.randomUUID();
        paymentProvider.create(legacyOrder, 50000, "legacy@example.com", "Legacy", null,
            PaymentFlow.SNAP_REDIRECT, Instant.now().plusSeconds(86400));
        assertThat(SNAP_PAYMENT_METHODS.get(legacyOrder.toString())).isEmpty();

        UUID plan = plan();
        assertThat(assertStatus(student.checkoutWithoutMethod(plan, UUID.randomUUID().toString()), 400)
            .path("code").asString()).isEqualTo("PAYMENT_METHOD_REQUIRED");
        assertThat(assertStatus(student.checkout(plan, UUID.randomUUID().toString(), PaymentMethod.SHOPEEPAY), 422)
            .path("code").asString()).isEqualTo("PAYMENT_METHOD_NOT_AVAILABLE");

        var checkout = assertStatus(student.checkout(plan, UUID.randomUUID().toString(), PaymentMethod.BCA_VA), 201);
        String id = checkout.path("id").asString();
        assertThat(checkout.path("paymentMethod").asString()).isEqualTo("BCA_VA");
        assertThat(SNAP_PAYMENT_METHODS.get(id)).isEqualTo("bca_va");
    }

    @Test
    void paymentStatusIsReadableBeforeActivationAndEnforcesOwnership() throws Exception {
        var owner = new Student();
        var otherStudent = new Student();
        UUID id = owner.newOrder(plan());

        var pending = owner.paymentDetails(id);
        assertThat(pending.path("status").asString()).isEqualTo("PENDING");
        assertThat(pending.path("accessGrant").isNull()).isTrue();
        assertThat(assertStatus(otherStudent.send(request("/payments/" + id).GET().build()), 404)
            .path("code").asString()).isEqualTo("ORDER_NOT_FOUND");
    }

    @Test
    void activationUsesAuthoritativeStatusAndGrantsPremiumExactlyOnce() throws Exception {
        var student = new Student();
        UUID plan = plan();
        UUID id = student.newOrder(plan);
        String transaction = UUID.randomUUID().toString();

        status(id, transaction, "settlement", "200", "50000.00", "accept", "qris");
        assertThat(assertStatus(webhook(id, transaction, "settlement", false), 200).path("accepted").asBoolean()).isFalse();
        status(id, transaction, "settlement", "200", "49999.00", "accept", "qris");
        assertThat(assertStatus(webhook(id, transaction, "settlement", true), 200).path("verified").asBoolean()).isFalse();
        status(id, transaction, "capture", "200", "50000.00", "challenge", "credit_card");
        assertThat(assertStatus(webhook(id, transaction, "settlement", true), 200).path("orderStatus").asString()).isEqualTo("PENDING");
        assertThat(grants(id)).isZero();
        assertThat(student.membership().path("tier").asString()).isEqualTo("FREE");

        status(id, transaction, "settlement", "200", "50000.00", "accept", "qris");
        var first = student.client.sendAsync(notification(id, transaction, "settlement", true), HttpResponse.BodyHandlers.ofString());
        var second = student.client.sendAsync(notification(id, transaction, "pending", true), HttpResponse.BodyHandlers.ofString());
        assertThat(assertStatus(first.get(10, TimeUnit.SECONDS), 200).path("orderStatus").asString()).isEqualTo("PAID");
        assertThat(assertStatus(second.get(10, TimeUnit.SECONDS), 200).path("orderStatus").asString()).isEqualTo("PAID");

        status(id, transaction, "pending", "201", "50000.00", "accept", "qris");
        assertThat(assertStatus(webhook(id, transaction, "pending", true), 200).path("orderStatus").asString()).isEqualTo("PAID");
        var paid = student.paymentDetails(id);
        assertThat(paid.path("status").asString()).isEqualTo("PAID");
        assertThat(Instant.parse(paid.path("accessGrant").path("startsAt").asString())).isBefore(
            Instant.parse(paid.path("accessGrant").path("endsAt").asString()));
        assertThat(student.membership().path("tier").asString()).isEqualTo("PREMIUM");
        assertThat(grants(id)).isOne();

        UUID renewal = student.newOrder(plan);
        UUID secondRenewal = student.newOrder(plan);
        String nextTransaction = UUID.randomUUID().toString();
        String secondTransaction = UUID.randomUUID().toString();
        status(renewal, nextTransaction, "settlement", "200", "50000.00", "accept", "qris");
        status(secondRenewal, secondTransaction, "settlement", "200", "50000.00", "accept", "qris");
        var renewOne = student.client.sendAsync(notification(renewal, nextTransaction, "settlement", true), HttpResponse.BodyHandlers.ofString());
        var renewTwo = student.client.sendAsync(notification(secondRenewal, secondTransaction, "settlement", true), HttpResponse.BodyHandlers.ofString());
        assertStatus(renewOne.get(10, TimeUnit.SECONDS), 200);
        assertStatus(renewTwo.get(10, TimeUnit.SECONDS), 200);
        var periods = jdbc.query("""
            SELECT starts_at,ends_at FROM entitlement_grant WHERE order_id IN (?,?,?) ORDER BY starts_at
            """, (rs, n) -> List.of(rs.getObject("starts_at", OffsetDateTime.class), rs.getObject("ends_at", OffsetDateTime.class)),
            id, renewal, secondRenewal);
        assertThat(periods).hasSize(3);
        assertThat(periods.get(1).getFirst()).isEqualTo(periods.get(0).getLast());
        assertThat(periods.get(2).getFirst()).isEqualTo(periods.get(1).getLast());
        var firstRenewalStatus = student.paymentDetails(renewal);
        var secondRenewalStatus = student.paymentDetails(secondRenewal);
        var firstRenewalStart = jdbc.queryForObject(
            "SELECT starts_at FROM entitlement_grant WHERE order_id=?", OffsetDateTime.class, renewal);
        var secondRenewalStart = jdbc.queryForObject(
            "SELECT starts_at FROM entitlement_grant WHERE order_id=?", OffsetDateTime.class, secondRenewal);
        assertThat(Instant.parse(firstRenewalStatus.path("accessGrant").path("startsAt").asString()))
            .isEqualTo(firstRenewalStart.toInstant());
        assertThat(Instant.parse(secondRenewalStatus.path("accessGrant").path("startsAt").asString()))
            .isEqualTo(secondRenewalStart.toInstant());
        var membership = student.membership();
        assertThat(Instant.parse(membership.path("endsAt").asString())).isEqualTo(periods.get(0).getLast().toInstant());
        assertThat(Instant.parse(membership.path("accessEndsAt").asString())).isEqualTo(periods.get(2).getLast().toInstant());
        assertThat(membership.path("scheduledRenewals")).hasSize(2);
    }

    @Test
    void workerConfirmsMissedNotificationAndHandlesUnstartedSnapCheckout() throws Exception {
        var student = new Student();
        UUID plan = plan();
        UUID paid = student.newOrder(plan);
        UUID expired = student.newOrder(plan);
        UUID unstarted = student.newOrder(plan);
        UUID unstartedExpired = student.newOrder(plan);
        status(paid, UUID.randomUUID().toString(), "settlement", "200", "50000.00", "accept", "qris");
        status(expired, UUID.randomUUID().toString(), "expire", "202", "50000.00", "accept", "bank_transfer");
        jdbc.update("""
            UPDATE purchase_order SET reconcile_after=now()-interval '1 day' WHERE id IN (?,?,?,?)
            """, paid, expired, unstarted, unstartedExpired);
        jdbc.update("UPDATE purchase_order SET expires_at=now()-interval '6 minutes' WHERE id=?", unstartedExpired);
        commerce.reconcilePendingPayments();

        assertThat(student.payment(paid)).isEqualTo("PAID");
        assertThat(grants(paid)).isOne();
        assertThat(student.payment(expired)).isEqualTo("EXPIRED");
        assertThat(grants(expired)).isZero();
        assertThat(student.payment(unstarted)).isEqualTo("PENDING");
        assertThat(student.payment(unstartedExpired)).isEqualTo("EXPIRED");
        assertThat(grants(unstartedExpired)).isZero();
    }

    private UUID plan() {
        UUID id = UUID.randomUUID();
        String code = "SNAP-" + id;
        jdbc.update("""
            INSERT INTO plan(id,code,name,months,amount_minor,currency,benefits,active,family_code,revision)
            VALUES(?,?,'Premium',1,50000,'IDR','{}',true,?,1)
            """, id, code, code);
        return id;
    }

    private Integer grants(UUID id) {
        return jdbc.queryForObject("SELECT count(*) FROM entitlement_grant WHERE order_id=?", Integer.class, id);
    }

    private static void status(UUID order, String transaction, String status, String code, String amount, String fraud, String channel) {
        STATUSES.put(order.toString(), Map.of("order_id", order.toString(), "transaction_id", transaction,
            "transaction_status", status, "status_code", code, "gross_amount", amount,
            "fraud_status", fraud, "currency", "IDR", "payment_type", channel));
    }

    private HttpResponse<String> webhook(UUID id, String transaction, String status, boolean valid) throws Exception {
        return HttpClient.newHttpClient().send(notification(id, transaction, status, valid), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest notification(UUID id, String transaction, String status, boolean valid) throws Exception {
        String source = id + "20050000.00" + SIGNATURE_KEY;
        String signature = valid ? HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512")
            .digest(source.getBytes(StandardCharsets.UTF_8))) : "invalid";
        return request("/payments/webhooks/midtrans").header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(Map.of("order_id", id.toString(),
                "transaction_id", transaction, "transaction_status", status, "gross_amount", "50000.00",
                "status_code", "200", "signature_key", signature)))).build();
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path));
    }

    private static JsonNode assertStatus(HttpResponse<String> response, int expected) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(expected);
        return JSON.readTree(response.body());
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
            var initial = get("/csrf").path("token").asString();
            var details = Map.of("email", "snap-" + UUID.randomUUID() + "@example.com", "displayName", "Snap Test",
                "password", "Integration123!");
            assertStatus(send(request("/auth/register").header("Content-Type", "application/json").header("X-CSRF-TOKEN", initial)
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(details))).build()), 201);
            csrf = get("/csrf").path("token").asString();
        }

        HttpRequest checkoutRequest(UUID plan, String key) {
            return checkoutRequest(plan, key, PaymentMethod.QRIS);
        }

        HttpRequest checkoutRequest(UUID plan, String key, PaymentMethod paymentMethod) {
            return request("/checkout-sessions").header("X-CSRF-TOKEN", csrf).header("Idempotency-Key", key)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(Map.of(
                    "planId", plan, "paymentMethod", paymentMethod)))).build();
        }

        HttpResponse<String> checkout(UUID plan, String key) throws Exception {
            return send(checkoutRequest(plan, key));
        }

        HttpResponse<String> checkout(UUID plan, String key, PaymentMethod paymentMethod) throws Exception {
            return send(checkoutRequest(plan, key, paymentMethod));
        }

        HttpResponse<String> checkoutWithoutMethod(UUID plan, String key) throws Exception {
            return send(request("/checkout-sessions").header("X-CSRF-TOKEN", csrf).header("Idempotency-Key", key)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(Map.of("planId", plan)))).build());
        }

        UUID newOrder(UUID plan) throws Exception {
            return UUID.fromString(assertStatus(checkout(plan, UUID.randomUUID().toString()), 201).path("id").asString());
        }

        String payment(UUID id) throws Exception {
            return paymentDetails(id).path("status").asString();
        }

        JsonNode paymentDetails(UUID id) throws Exception {
            return get("/payments/" + id);
        }

        JsonNode membership() throws Exception {
            return get("/users/current/membership");
        }

        JsonNode get(String path) throws Exception {
            return assertStatus(send(request(path).GET().build()), 200);
        }

        HttpResponse<String> send(HttpRequest request) throws Exception {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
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
                    JsonNode requestBody = JSON.readTree(exchange.getRequestBody());
                    String id = requestBody.path("transaction_details").path("order_id").asString();
                    SNAP_CALLS.add(id);
                    SNAP_NOTIFICATION_URLS.put(id, exchange.getRequestHeaders().getFirst("X-Override-Notification"));
                    SNAP_FINISH_URLS.put(id, requestBody.path("callbacks").path("finish").asString());
                    SNAP_PAYMENT_METHODS.put(id, requestBody.path("enabled_payments").path(0).asString());
                    if (FAIL_SNAP.getAndSet(false)) {
                        exchange.close();
                        return;
                    }
                    var entered = snapEntered;
                    var release = releaseSnap;
                    if (entered != null && release != null) {
                        entered.countDown();
                        try {
                            if (!release.await(6, TimeUnit.SECONDS)) {
                                reply(exchange, 503, Map.of());
                                return;
                            }
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                    }
                    reply(exchange, 201, Map.of("token", "test-" + id,
                        "redirect_url", "https://app.sandbox.midtrans.com/snap/v3/redirection/" + id));
                }
            });
            server.createContext("/v2", exchange -> {
                try (exchange) {
                    if (!authorized(exchange)) {
                        reply(exchange, 401, Map.of());
                        return;
                    }
                    String id = exchange.getRequestURI().getPath().split("/")[2];
                    reply(exchange, 200, STATUSES.getOrDefault(id, Map.of("status_code", "404")));
                }
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean authorized(HttpExchange exchange) {
        String encoded = Base64.getEncoder().encodeToString((SERVER_KEY + ":").getBytes(StandardCharsets.UTF_8));
        return ("Basic " + encoded).equals(exchange.getRequestHeaders().getFirst("Authorization"));
    }

    private static void reply(HttpExchange exchange, int code, Map<?, ?> object) throws IOException {
        byte[] data = JSON.writeValueAsBytes(object);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(code, data.length);
        exchange.getResponseBody().write(data);
    }
}
