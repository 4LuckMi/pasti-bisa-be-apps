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
    private static final Map<String, Long> SNAP_AMOUNTS = new ConcurrentHashMap<>();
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

    @Test
    void voucherCrudPreservesPendingOrderDiscountAndConsumesOnceOnPayment() throws Exception {
        var admin = new Student().asAdmin();
        var buyer = new Student();
        UUID plan = plan();
        String code = voucherCode();
        assertStatus(buyer.voucherAdmin("POST", "/admin/vouchers", voucherBody(plan, code, 2, 1)), 403);
        var voucher = assertStatus(admin.voucherAdmin("POST", "/admin/vouchers", voucherBody(plan, code, 2, 1)), 201);
        String path = "/admin/vouchers/" + voucher.path("id").asString();
        assertThat(admin.get(path).path("available").asInt()).isEqualTo(2);
        assertThat(assertStatus(admin.voucherAdmin("POST", "/admin/vouchers", voucherBody(plan, code, 2, 1)), 409)
            .path("code").asString()).isEqualTo("VOUCHER_CODE_EXISTS");

        String key = UUID.randomUUID().toString();
        var checkout = assertStatus(buyer.voucherCheckout(plan, key, code.toLowerCase(java.util.Locale.ROOT)), 201);
        UUID order = UUID.fromString(checkout.path("id").asString());
        assertThat(checkout.path("amountMinor").asLong()).isEqualTo(40000);
        assertThat(checkout.path("voucher").path("code").asString()).isEqualTo(code);
        assertThat(checkout.path("voucher").path("originalAmountMinor").asLong()).isEqualTo(50000);
        assertThat(checkout.path("voucher").path("discountMinor").asLong()).isEqualTo(10000);
        assertThat(SNAP_AMOUNTS.get(order.toString())).isEqualTo(40000);
        assertThat(admin.get(path).path("reserved").asLong()).isOne();
        assertThat(assertStatus(buyer.voucherCheckout(plan, UUID.randomUUID().toString(), code), 409)
            .path("code").asString()).isEqualTo("VOUCHER_ACCOUNT_LIMIT_REACHED");
        assertThat(assertStatus(buyer.checkout(plan, key), 409).path("code").asString()).isEqualTo("IDEMPOTENCY_CONFLICT");

        var updated = assertStatus(admin.voucherAdmin("PATCH", path, Map.of("discountMinor", 15000, "reason", "Update offer")), 200);
        assertThat(updated.path("discountMinor").asLong()).isEqualTo(15000);
        assertThat(admin.voucherAdmin("DELETE", path, null).statusCode()).isEqualTo(204);
        assertThat(admin.get(path).path("active").asBoolean()).isFalse();

        var existing = assertStatus(buyer.voucherCheckout(plan, key, code), 201);
        assertThat(existing).isEqualTo(checkout);
        assertThat(assertStatus(new Student().voucherCheckout(plan, UUID.randomUUID().toString(), code), 422)
            .path("code").asString()).isEqualTo("VOUCHER_NOT_AVAILABLE");

        String transaction = UUID.randomUUID().toString();
        status(order, transaction, "settlement", "200", "50000.00", "accept", "qris");
        var notification = notification(order, transaction, "settlement", "40000.00", true);
        assertThat(assertStatus(buyer.send(notification), 200).path("verified").asBoolean()).isFalse();
        assertThat(grants(order)).isZero();

        status(order, transaction, "settlement", "200", "40000.00", "accept", "qris");
        assertThat(assertStatus(buyer.send(notification), 200).path("orderStatus").asString()).isEqualTo("PAID");
        assertStatus(buyer.send(notification), 200);
        var paid = admin.get(path);
        assertThat(paid.path("reserved").asLong()).isZero();
        assertThat(paid.path("used").asLong()).isOne();
        assertThat(grants(order)).isOne();
        assertThat(admin.get("/admin/vouchers?includeArchived=true").path("total").asInt())
            .isGreaterThan(admin.get("/admin/vouchers").path("total").asInt());
    }

    @Test
    void voucherQuotaIsReleasedForTerminalPaymentsAndUnstartedCheckoutExpiry() throws Exception {
        var admin = new Student().asAdmin();
        var buyer = new Student();
        UUID plan = plan();
        String code = voucherCode();
        var voucher = assertStatus(admin.voucherAdmin("POST", "/admin/vouchers", voucherBody(plan, code, 1, 1)), 201);
        String path = "/admin/vouchers/" + voucher.path("id").asString();

        Map<String, String> terminal = Map.of("deny", "FAILED", "cancel", "CANCELLED", "expire", "EXPIRED");
        for (var result : terminal.entrySet()) {
            var checkout = assertStatus(buyer.voucherCheckout(plan, UUID.randomUUID().toString(), code), 201);
            UUID order = UUID.fromString(checkout.path("id").asString());
            String transaction = UUID.randomUUID().toString();
            status(order, transaction, result.getKey(), "202", "40000.00", "accept", "qris");
            var webhook = notification(order, transaction, result.getKey(), "40000.00", true);
            assertThat(assertStatus(buyer.send(webhook), 200).path("orderStatus").asString()).isEqualTo(result.getValue());
            assertStatus(buyer.send(webhook), 200);
            assertThat(admin.get(path).path("available").asLong()).isOne();
            assertThat(grants(order)).isZero();
        }

        String key = UUID.randomUUID().toString();
        FAIL_SNAP.set(true);
        assertStatus(buyer.voucherCheckout(plan, key, code), 502);
        assertThat(admin.get(path).path("reserved").asLong()).isOne();
        UUID abandoned = jdbc.queryForObject("SELECT id FROM purchase_order WHERE idempotency_key=?", UUID.class, key);
        jdbc.update("""
            UPDATE purchase_order SET reconcile_after=now()-interval '1 day', expires_at=now()-interval '6 minutes'
            WHERE id=?
            """, abandoned);
        commerce.reconcilePendingPayments();
        assertThat(buyer.payment(abandoned)).isEqualTo("EXPIRED");
        assertThat(admin.get(path).path("available").asLong()).isOne();

        String transaction = UUID.randomUUID().toString();
        status(abandoned, transaction, "settlement", "200", "40000.00", "accept", "qris");
        var late = notification(abandoned, transaction, "settlement", "40000.00", true);
        assertThat(assertStatus(buyer.send(late), 200).path("orderStatus").asString()).isEqualTo("PAID");
        assertThat(admin.get(path).path("used").asLong()).isOne();
        assertThat(admin.get(path).path("available").asLong()).isZero();
        assertThat(grants(abandoned)).isOne();
    }

    @Test
    void concurrentCheckoutsCannotReserveTheSameLastVoucherSlot() throws Exception {
        var admin = new Student().asAdmin();
        var first = new Student();
        var second = new Student();
        UUID plan = plan();
        String code = voucherCode();
        var voucher = assertStatus(admin.voucherAdmin("POST", "/admin/vouchers", voucherBody(plan, code, 1, 1)), 201);
        var firstCall = first.client.sendAsync(first.voucherCheckoutRequest(plan, UUID.randomUUID().toString(), code),
            HttpResponse.BodyHandlers.ofString());
        var secondCall = second.client.sendAsync(second.voucherCheckoutRequest(plan, UUID.randomUUID().toString(), code),
            HttpResponse.BodyHandlers.ofString());
        var a = firstCall.get(10, TimeUnit.SECONDS);
        var b = secondCall.get(10, TimeUnit.SECONDS);
        assertThat(List.of(a.statusCode(), b.statusCode())).containsExactlyInAnyOrder(201, 409);
        assertThat(assertStatus(a.statusCode() == 409 ? a : b, 409).path("code").asString())
            .isEqualTo("VOUCHER_QUOTA_EXHAUSTED");
        assertThat(admin.get("/admin/vouchers/" + voucher.path("id").asString()).path("reserved").asLong()).isOne();
    }

    private static List<String> offerCodes(Student student) throws Exception {
        var codes = new java.util.ArrayList<String>();
        student.get("/users/current/voucher-offers").path("items").forEach(offer -> codes.add(offer.path("code").asString()));
        return codes;
    }

    @Test
    void studentsSeeOnlyUsableVouchersThatAdminChoseToShow() throws Exception {
        var admin = new Student().asAdmin();
        var buyer = new Student();
        var other = new Student();
        UUID plan = plan();
        String code = voucherCode();
        var voucher = assertStatus(admin.voucherAdmin("POST", "/admin/vouchers", voucherBody(plan, code, 2, 1)), 201);
        String path = "/admin/vouchers/" + voucher.path("id").asString();
        assertThat(voucher.path("showToStudents").asBoolean()).isFalse();
        assertThat(voucher.path("repeatAfterDays").asInt()).isEqualTo(3);
        assertThat(offerCodes(buyer)).doesNotContain(code);

        var hiddenEverywhere = Map.of("showToStudents", true, "showBanner", false, "showPopup", false, "reason", "Show offer");
        assertThat(assertStatus(admin.voucherAdmin("PATCH", path, hiddenEverywhere), 422).path("code").asString())
            .isEqualTo("INVALID_VOUCHER_DISPLAY");
        assertStatus(admin.voucherAdmin("PATCH", path, Map.of("repeatAfterDays", 0, "reason", "Show offer")), 400);
        var once = new java.util.HashMap<String, Object>(Map.of("showToStudents", true, "showBanner", false, "reason", "Show offer"));
        once.put("repeatAfterDays", null);
        assertThat(assertStatus(admin.voucherAdmin("PATCH", path, once), 200).path("repeatAfterDays").isNull()).isTrue();
        assertThat(assertStatus(admin.voucherAdmin("PATCH", path, Map.of("discountMinor", 12000, "reason", "Update offer")), 200)
            .path("repeatAfterDays").isNull()).isTrue();

        var offer = buyer.get("/users/current/voucher-offers").path("items").valueStream()
            .filter(item -> item.path("code").asString().equals(code)).findFirst().orElseThrow();
        assertThat(offer.path("discountMinor").asLong()).isEqualTo(12000);
        assertThat(offer.path("showBanner").asBoolean()).isFalse();
        assertThat(offer.path("showPopup").asBoolean()).isTrue();
        assertThat(offer.path("plan").path("id").asString()).isEqualTo(plan.toString());
        assertThat(offer.path("plan").path("amountMinor").asLong()).isEqualTo(50000);

        var checkout = assertStatus(buyer.voucherCheckout(plan, UUID.randomUUID().toString(), code), 201);
        assertThat(checkout.path("planName").asString()).isEqualTo("Premium");
        assertThat(checkout.path("planMonths").asInt()).isEqualTo(1);
        // Batas per akun sudah terpakai untuk pembeli, tetapi kuota masih ada untuk siswa lain.
        assertThat(offerCodes(buyer)).doesNotContain(code);
        assertThat(offerCodes(other)).contains(code);
        assertStatus(other.voucherCheckout(plan, UUID.randomUUID().toString(), code), 201);
        assertThat(offerCodes(new Student())).doesNotContain(code);

        var second = new java.util.HashMap<>(voucherBody(plan, voucherCode(), 5, 1));
        second.put("showToStudents", true);
        assertStatus(admin.voucherAdmin("POST", "/admin/vouchers", second), 201);
        assertThat(offerCodes(buyer)).contains((String) second.get("code"));
        UUID order = UUID.fromString(checkout.path("id").asString());
        String transaction = UUID.randomUUID().toString();
        status(order, transaction, "settlement", "200", "38000.00", "accept", "qris");
        assertThat(assertStatus(buyer.send(notification(order, transaction, "settlement", "38000.00", true)), 200)
            .path("orderStatus").asString()).isEqualTo("PAID");
        assertThat(offerCodes(buyer)).isEmpty();
    }

    private static String voucherCode() {
        return "V-" + UUID.randomUUID().toString().toUpperCase(java.util.Locale.ROOT);
    }

    private static Map<String, Object> voucherBody(UUID plan, String code, int quota, int perAccount) {
        var now = Instant.now();
        return Map.of("code", code, "planId", plan, "discountMinor", 10000, "startsAt", now.minusSeconds(60),
            "endsAt", now.plusSeconds(3600), "totalQuota", quota, "perAccountLimit", perAccount,
            "active", true, "reason", "Voucher integration test");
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
        return notification(id, transaction, status, "50000.00", valid);
    }

    private HttpRequest notification(UUID id, String transaction, String status, String amount, boolean valid) throws Exception {
        String source = id + "200" + amount + SIGNATURE_KEY;
        String signature = valid ? HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512")
            .digest(source.getBytes(StandardCharsets.UTF_8))) : "0".repeat(128);
        return request("/payments/webhooks/midtrans").header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(Map.of("order_id", id.toString(),
                "transaction_id", transaction, "transaction_status", status, "gross_amount", amount,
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
        final String email;
        final UUID id;

        Student() throws Exception {
            var initial = get("/csrf").path("token").asString();
            email = "snap-" + UUID.randomUUID() + "@example.com";
            var details = Map.of("email", email, "displayName", "Snap Test",
                "password", "Integration123!");
            var registered = assertStatus(send(request("/auth/register").header("Content-Type", "application/json").header("X-CSRF-TOKEN", initial)
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(details))).build()), 201);
            id = UUID.fromString(registered.path("user").path("id").asString());
            csrf = get("/csrf").path("token").asString();
        }

        Student asAdmin() throws Exception {
            jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'PLATFORM_ADMIN')", id);
            var loginBody = Map.of("email", email, "password", "Integration123!");
            assertStatus(send(request("/auth/login").header("Content-Type", "application/json").header("X-CSRF-TOKEN", csrf)
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(loginBody))).build()), 200);
            return this;
        }

        HttpResponse<String> voucherAdmin(String method, String path, Object body) throws Exception {
            String token = get("/csrf").path("token").asString();
            var builder = request(path).header("X-CSRF-TOKEN", token);
            var publisher = body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body));
            if (body != null) {
                builder.header("Content-Type", "application/json");
            }
            return send(builder.method(method, publisher).build());
        }

        HttpRequest voucherCheckoutRequest(UUID plan, String key, String code) {
            return request("/checkout-sessions").header("X-CSRF-TOKEN", csrf).header("Idempotency-Key", key)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(Map.of(
                    "planId", plan, "paymentMethod", PaymentMethod.QRIS, "voucherCode", code)))).build();
        }

        HttpResponse<String> voucherCheckout(UUID plan, String key, String code) throws Exception {
            return send(voucherCheckoutRequest(plan, key, code));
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
                    SNAP_AMOUNTS.put(id, requestBody.path("transaction_details").path("gross_amount").asLong());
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
