package com.pasti_bisa.backend.modules.commerce.adapter.out.persistence;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.commerce.application.CommerceRepository;
import com.pasti_bisa.backend.modules.commerce.application.VoucherRepository;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider.*;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.*;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentMethod;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentPresentationType;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Repository
public class JdbcCommerceRepository implements CommerceRepository {
    private static final String ORDER_SELECT = """
        SELECT o.*, p.name AS plan_name, u.email_canonical,
            pp.bank AS presentation_bank,pp.account_number AS presentation_account_number,
            pp.biller_code AS presentation_biller_code,pp.bill_key AS presentation_bill_key,
            pp.qr_action_url AS presentation_qr_action_url,pp.deeplink_url AS presentation_deeplink_url,
            pp.fallback_url AS presentation_fallback_url,pp.expires_at AS presentation_expires_at,
            vr.code_snapshot AS voucher_code,vr.original_amount_minor,vr.discount_minor
        FROM purchase_order o
        JOIN plan p ON p.id=o.plan_id JOIN app_user u ON u.id=o.user_id
        LEFT JOIN payment_presentation pp ON pp.order_id=o.id
        LEFT JOIN voucher_redemption vr ON vr.order_id=o.id
        """;
    private static final String PAYMENT_STATUS_SELECT = """
        SELECT o.id,o.status,o.provider,o.provider_order_id,o.amount_minor,o.currency,o.updated_at,
            eg.starts_at AS grant_starts_at,eg.ends_at AS grant_ends_at
        FROM purchase_order o
        JOIN app_user u ON u.id=o.user_id
        LEFT JOIN entitlement_grant eg ON eg.order_id=o.id
        """;
    private final NamedParameterJdbcTemplate jdbc;
    private final VoucherRepository vouchers;

    public JdbcCommerceRepository(NamedParameterJdbcTemplate jdbc, VoucherRepository vouchers) {
        this.jdbc = jdbc;
        this.vouchers = vouchers;
    }

    @Override
    @Transactional
    public CheckoutDraft prepare(String email, UUID planId, PaymentMethod paymentMethod, PaymentFlow paymentFlow,
            String key, String hash, String voucherCode, Instant now, Instant expiresAt) {
        var lookup = params("email", email).addValue("key", key);
        var prior = findCheckout(lookup);
        if (prior.isPresent()) {
            return replay(prior.get(), planId, hash, voucherCode);
        }

        var plan = jdbc.query("""
            SELECT code,months,amount_minor,currency,benefits FROM plan WHERE id=:id AND active
            """, params("id", planId), (r, n) -> new Plan(r.getString("code"), r.getInt("months"),
                r.getLong("amount_minor"), r.getString("currency"), r.getString("benefits"))).stream().findFirst()
            .orElseThrow(() -> new BusinessException(404, "PLAN_NOT_FOUND", "Plan is not available"));
        if (!"IDR".equals(plan.currency()) || plan.amount() <= 0) {
            throw new BusinessException(422, "PLAN_NOT_PAYABLE", "Midtrans checkout requires a positive IDR price");
        }

        var id = UUID.randomUUID();
        var values = params("id", id).addValue("email", email).addValue("plan", planId).addValue("code", plan.code())
            .addValue("months", plan.months()).addValue("amount", plan.amount()).addValue("currency", plan.currency())
            .addValue("benefits", plan.benefits()).addValue("key", key).addValue("hash", hash)
            .addValue("paymentMethod", paymentMethod == null ? null : paymentMethod.name())
            .addValue("paymentFlow", paymentFlow.name())
            .addValue("providerOrder", id.toString()).addValue("expires", utc(expiresAt));
        int inserted = jdbc.update("""
            INSERT INTO purchase_order(id,user_id,plan_id,amount_minor,currency,status,idempotency_key,plan_code_snapshot,
                months_snapshot,benefits_snapshot,provider,provider_order_id,expires_at,request_hash,
                selected_payment_method,payment_flow)
            VALUES(:id,(SELECT id FROM app_user WHERE email_canonical=:email),:plan,:amount,:currency,'PENDING',:key,
                :code,:months,:benefits::jsonb,'MIDTRANS',:providerOrder,:expires,:hash,:paymentMethod,:paymentFlow)
            ON CONFLICT (user_id,idempotency_key) DO NOTHING
            """, values);
        if (inserted == 1 && voucherCode != null) {
            long payable = vouchers.reserve(id, voucherCode, planId, plan.amount(), now);
            jdbc.update("UPDATE purchase_order SET amount_minor=:amount WHERE id=:id",
                params("id", id).addValue("amount", payable));
        }
        return replay(findCheckout(lookup).orElseThrow(), planId, hash, voucherCode);
    }

    private Optional<StoredCheckout> findCheckout(MapSqlParameterSource lookup) {
        return jdbc.query(ORDER_SELECT + " WHERE u.email_canonical=:email AND o.idempotency_key=:key", lookup,
            (r, n) -> new StoredCheckout(session(r, n), r.getString("email_canonical"), r.getString("plan_name"),
                r.getString("request_hash"))).stream().findFirst();
    }

    private static CheckoutDraft replay(StoredCheckout prior, UUID planId, String hash, String voucherCode) {
        var voucher = prior.session().voucher();
        if (!"MIDTRANS".equals(prior.session().provider()) || !planId.equals(prior.session().planId())
                || !Objects.equals(voucherCode, voucher == null ? null : voucher.code())
                || (prior.hash() != null && !hash.equals(prior.hash()))) {
            throw new BusinessException(409, "IDEMPOTENCY_CONFLICT", "Key was used for another checkout request");
        }
        return new CheckoutDraft(prior.session(), prior.email(), prior.planName());
    }

    @Override
    public Optional<Instant> claimCheckout(UUID id, Instant now) {
        return jdbc.query("""
            UPDATE purchase_order SET checkout_claim_until=:now + interval '30 seconds'
            WHERE id=:id AND status='PENDING' AND expires_at > :now
                AND ((payment_flow='SNAP_REDIRECT' AND checkout_redirect_url IS NULL)
                    OR (payment_flow='CORE_API' AND presentation_type IS NULL))
                AND (checkout_claim_until IS NULL OR checkout_claim_until <= :now)
            RETURNING checkout_claim_until
            """, params("id", id).addValue("now", utc(now)), (r, n) -> time(r, "checkout_claim_until")).stream().findFirst();
    }

    @Override
    public void releaseCheckoutClaim(UUID id, Instant claimUntil) {
        jdbc.update("""
            UPDATE purchase_order SET checkout_claim_until=NULL
            WHERE id=:id AND checkout_claim_until=:claim
                AND ((payment_flow='SNAP_REDIRECT' AND checkout_redirect_url IS NULL)
                    OR (payment_flow='CORE_API' AND presentation_type IS NULL))
            """, params("id", id).addValue("claim", utc(claimUntil)));
    }

    @Override
    @Transactional
    public CheckoutSession attachProvider(UUID id, Instant claimUntil, CheckoutResult result) {
        var lookup = params("id", id).addValue("claim", utc(claimUntil)).addValue("reference", result.reference())
            .addValue("transaction", result.transactionId()).addValue("token", result.token())
            .addValue("url", result.redirectUrl()).addValue("flow", result.paymentFlow().name())
            .addValue("presentationType", result.presentation() == null ? null : result.presentation().type().name())
            .addValue("expires", utc(result.expiresAt()));
        int updated = jdbc.update("""
            UPDATE purchase_order SET provider_order_id=:reference,checkout_token=:token,checkout_redirect_url=:url,
                provider_transaction_id=:transaction,presentation_type=:presentationType,expires_at=:expires,
                checkout_claim_until=NULL,updated_at=now(),revision=revision+1
            WHERE id=:id AND status='PENDING' AND checkout_claim_until=:claim AND payment_flow=:flow
            """, lookup);
        if (updated != 1) {
            throw new BusinessException(409, "CHECKOUT_IN_PROGRESS", "Retry checkout with the same Idempotency-Key");
        }
        if (result.presentation() != null) {
            savePresentation(id, result.presentation(), result.expiresAt());
        }
        return jdbc.queryForObject(ORDER_SELECT + " WHERE o.id=:id", lookup, this::session);
    }

    private void savePresentation(UUID id, ProviderPresentation presentation, Instant expiresAt) {
        var values = params("id", id).addValue("type", presentation.type().name()).addValue("bank", presentation.bank())
            .addValue("account", presentation.accountNumber()).addValue("biller", presentation.billerCode())
            .addValue("billKey", presentation.billKey()).addValue("qr", presentation.qrActionUrl())
            .addValue("deeplink", presentation.deeplinkUrl()).addValue("fallback", presentation.fallbackUrl())
            .addValue("expires", utc(expiresAt));
        jdbc.update("""
            INSERT INTO payment_presentation(order_id,presentation_type,bank,account_number,biller_code,bill_key,
                qr_action_url,deeplink_url,fallback_url,expires_at)
            VALUES(:id,:type,:bank,:account,:biller,:billKey,:qr,:deeplink,:fallback,:expires)
            ON CONFLICT(order_id) DO UPDATE SET presentation_type=excluded.presentation_type,bank=excluded.bank,
                account_number=excluded.account_number,biller_code=excluded.biller_code,bill_key=excluded.bill_key,
                qr_action_url=excluded.qr_action_url,deeplink_url=excluded.deeplink_url,
                fallback_url=excluded.fallback_url,expires_at=excluded.expires_at,updated_at=now()
            """, values);
    }

    @Override
    public CheckoutSession checkout(String email, UUID id) {
        return jdbc.query(ORDER_SELECT + " WHERE o.id=:id AND u.email_canonical=:email",
            params("id", id).addValue("email", email), this::session).stream().findFirst()
            .orElseThrow(JdbcCommerceRepository::orderNotFound);
    }

    @Override
    public PaymentStatus payment(String email, UUID id) {
        return jdbc.query(PAYMENT_STATUS_SELECT + " WHERE o.id=:id AND u.email_canonical=:email",
            params("id", id).addValue("email", email), (r, n) -> new PaymentStatus(r.getObject("id", UUID.class),
                r.getString("status"), r.getString("provider"), r.getString("provider_order_id"), r.getLong("amount_minor"),
                r.getString("currency"), time(r, "updated_at"), accessGrant(r))).stream().findFirst()
            .orElseThrow(JdbcCommerceRepository::orderNotFound);
    }

    private AccessGrant accessGrant(ResultSet r) throws SQLException {
        Instant startsAt = time(r, "grant_starts_at");
        Instant endsAt = time(r, "grant_ends_at");
        return startsAt == null || endsAt == null ? null : new AccessGrant(startsAt, endsAt);
    }

    @Override
    public Optional<Instant> claimPaymentRefresh(String email, UUID id, Instant now) {
        return jdbc.query("""
            UPDATE purchase_order o SET checkout_claim_until=:now + interval '10 seconds'
            FROM app_user u
            WHERE o.id=:id AND o.user_id=u.id AND u.email_canonical=:email
                AND o.provider='MIDTRANS' AND o.provider_order_id=o.id::text AND o.status='PENDING'
                AND ((o.payment_flow='SNAP_REDIRECT' AND o.checkout_redirect_url IS NOT NULL)
                    OR (o.payment_flow='CORE_API' AND o.presentation_type IS NOT NULL))
                AND (o.checkout_claim_until IS NULL OR o.checkout_claim_until <= :now)
            RETURNING o.checkout_claim_until
            """, params("id", id).addValue("email", email).addValue("now", utc(now)),
            (r, n) -> time(r, "checkout_claim_until")).stream().findFirst();
    }

    @Override
    public void completePaymentRefresh(UUID id, Instant claimUntil, Instant nextAllowedAt) {
        jdbc.update("""
            UPDATE purchase_order SET checkout_claim_until=:next
            WHERE id=:id AND checkout_claim_until=:claim
            """, params("id", id).addValue("claim", utc(claimUntil)).addValue("next", utc(nextAllowedAt)));
    }

    @Override
    public String qrActionUrl(String email, UUID id) {
        return jdbc.query("""
            SELECT pp.qr_action_url FROM payment_presentation pp
            JOIN purchase_order o ON o.id=pp.order_id JOIN app_user u ON u.id=o.user_id
            WHERE o.id=:id AND u.email_canonical=:email AND o.payment_flow='CORE_API'
                AND pp.presentation_type='QR_CODE' AND o.status='PENDING' AND o.expires_at > now()
            """, params("id", id).addValue("email", email), (r, n) -> r.getString("qr_action_url")).stream().findFirst()
            .orElseThrow(JdbcCommerceRepository::orderNotFound);
    }

    @Override
    public boolean isMidtransOrder(UUID id) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM purchase_order WHERE id=:id AND provider='MIDTRANS' AND provider_order_id=:reference)
            """, orderKey(id), Boolean.class));
    }

    @Override
    @Transactional
    public WebhookResponse process(UUID id, TransactionStatus status, Instant now) {
        var order = jdbc.query("""
            SELECT user_id,amount_minor,currency,status,months_snapshot,provider_status,provider_transaction_id
            FROM purchase_order
            WHERE id=:id AND provider='MIDTRANS' AND provider_order_id=:reference FOR UPDATE
            """, orderKey(id), (r, n) -> new Order(r.getObject("user_id", UUID.class), r.getLong("amount_minor"),
                r.getString("currency"), r.getString("status"), r.getInt("months_snapshot"), r.getString("provider_status"),
                r.getString("provider_transaction_id")))
            .stream().findFirst();
        if (order.isEmpty()) {
            return new WebhookResponse(false, false, "UNKNOWN");
        }

        var current = order.get();
        if (!id.toString().equals(status.orderId()) || status.amount().compareTo(BigDecimal.valueOf(current.amount())) != 0
                || (status.currency() != null && !status.currency().equals(current.currency()))
                || (current.providerTransactionId() != null
                    && !current.providerTransactionId().equals(status.transactionId()))) {
            return new WebhookResponse(false, false, current.status());
        }

        recordEvent(id, status, current.amount(), now);
        String next = nextStatus(current.status(), status);
        if (!next.equals(current.status()) || ("PENDING".equals(next) && !status.status().equals(current.providerStatus()))) {
            jdbc.update("""
                UPDATE purchase_order SET status=:status,provider_status=:providerStatus,last_status_at=:at,
                    provider_transaction_id=:transaction,updated_at=now(),revision=revision+1 WHERE id=:id
                """, params("id", id).addValue("status", next).addValue("providerStatus", status.status())
                    .addValue("transaction", status.transactionId()).addValue("at", utc(now)));
            if ("PAID".equals(next)) {
                vouchers.use(id, now);
                activate(id, current.userId(), current.months(), now);
            } else if (!"PENDING".equals(next)) {
                vouchers.release(id, now);
            }
        }
        return new WebhookResponse(true, true, next);
    }

    private static String nextStatus(String current, TransactionStatus status) {
        return switch (current) {
            case "PENDING" -> status.paid() ? "PAID" : switch (status.status()) {
                case "expire" -> "EXPIRED";
                case "cancel" -> "CANCELLED";
                case "deny", "failure" -> "FAILED";
                default -> current;
            };
            case "EXPIRED", "CANCELLED", "FAILED" -> status.paid() ? "PAID" : current;
            default -> current;
        };
    }

    private void recordEvent(UUID id, TransactionStatus status, long amount, Instant now) {
        var key = status.transactionId() + ":" + status.status() + ":" + status.statusCode() + ":" + status.fraudStatus();
        jdbc.update("""
            INSERT INTO payment_event(id,provider,provider_event_id,order_id,amount_minor,verified,signature_status,
                transaction_status,status_code,fraud_status,processed_at)
            VALUES(:event,'MIDTRANS',:key,:order,:amount,true,'STATUS_API',:status,:code,:fraud,:at)
            ON CONFLICT(provider,provider_event_id) DO NOTHING
            """, params("event", UUID.randomUUID()).addValue("key", key).addValue("order", id).addValue("amount", amount)
                .addValue("status", status.status()).addValue("code", status.statusCode()).addValue("fraud", status.fraudStatus())
                .addValue("at", utc(now)));
    }

    @Override
    public List<UUID> claimPendingPayments(Instant now) {
        return jdbc.query("""
            WITH due AS (
                SELECT id FROM purchase_order
                WHERE provider='MIDTRANS' AND status='PENDING' AND provider_order_id=id::text AND reconcile_after <= :now
                ORDER BY reconcile_after,id LIMIT 4 FOR UPDATE SKIP LOCKED
            )
            UPDATE purchase_order o SET reconcile_after=:now + interval '1 minute'
            FROM due WHERE o.id=due.id RETURNING o.id
            """, params("now", utc(now)), (r, n) -> r.getObject("id", UUID.class));
    }

    @Override
    @Transactional
    public void expireUnstartedOrder(UUID id, Instant now) {
        int expired = jdbc.update("""
            UPDATE purchase_order SET status='EXPIRED',updated_at=now(),revision=revision+1
            WHERE id=:id AND status='PENDING' AND provider_status IS NULL AND expires_at + interval '5 minutes' <= :now
            """, params("id", id).addValue("now", utc(now)));
        if (expired == 1) {
            vouchers.release(id, now);
        }
    }

    private void activate(UUID orderId, UUID userId, int months, Instant now) {
        // Serialize renewals for different paid orders belonging to the same student.
        jdbc.queryForObject("SELECT id FROM app_user WHERE id=:id FOR NO KEY UPDATE", params("id", userId), UUID.class);
        if (Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM entitlement_grant WHERE order_id=:id)",
                params("id", orderId), Boolean.class))) {
            return;
        }
        Instant latest = jdbc.query("SELECT max(ends_at) AS latest FROM subscription WHERE user_id=:id AND status='ACTIVE'",
            params("id", userId), (r, n) -> time(r, "latest")).getFirst();
        Instant start = latest != null && latest.isAfter(now) ? latest : now;
        var end = utc(start).plusMonths(months);
        var values = params("subscription", UUID.randomUUID()).addValue("user", userId)
            .addValue("start", utc(start)).addValue("end", end).addValue("order", orderId).addValue("grant", UUID.randomUUID());
        jdbc.update("INSERT INTO subscription(id,user_id,starts_at,ends_at,status) VALUES(:subscription,:user,:start,:end,'ACTIVE')",
            values);
        jdbc.update("""
            INSERT INTO entitlement_grant(id,user_id,order_id,subscription_id,starts_at,ends_at)
            VALUES(:grant,:user,:order,:subscription,:start,:end)
            """, values);
    }

    private CheckoutSession session(ResultSet r, int row) throws SQLException {
        UUID id = r.getObject("id", UUID.class);
        PaymentMethod method = paymentMethod(r.getString("selected_payment_method"));
        PaymentFlow flow = PaymentFlow.valueOf(r.getString("payment_flow"));
        return new CheckoutSession(r.getObject("id", UUID.class), r.getString("status"), r.getObject("plan_id", UUID.class),
            r.getString("plan_code_snapshot"), r.getString("plan_name"),
            r.getInt("months_snapshot"), method, flow, r.getLong("amount_minor"), r.getString("currency"), r.getString("provider"),
            r.getString("provider_order_id"), r.getString("checkout_token"), r.getString("checkout_redirect_url"),
            time(r, "expires_at"), presentation(r, id, method), time(r, "created_at"), voucher(r));
    }

    private static VoucherDiscount voucher(ResultSet r) throws SQLException {
        String code = r.getString("voucher_code");
        return code == null ? null : new VoucherDiscount(code, r.getLong("original_amount_minor"), r.getLong("discount_minor"));
    }

    private PaymentPresentation presentation(ResultSet r, UUID id, PaymentMethod method) throws SQLException {
        String value = r.getString("presentation_type");
        if (value == null) {
            return null;
        }
        PaymentPresentationType type = PaymentPresentationType.valueOf(value);
        List<PaymentInstruction> instructions = List.of();
        return switch (type) {
            case QR_CODE -> new QrCodePresentation(type, "/api/v1/checkout-sessions/" + id + "/qr",
                "/api/v1/checkout-sessions/" + id + "/qr?download=true", instructions);
            case VIRTUAL_ACCOUNT -> new VirtualAccountPresentation(type, r.getString("presentation_bank"),
                r.getString("presentation_account_number"), instructions);
            case BILL_PAYMENT -> new BillPaymentPresentation(type, r.getString("presentation_biller_code"),
                r.getString("presentation_bill_key"), instructions);
            case E_WALLET -> new EWalletPresentation(type, method == null ? null : method.name(),
                r.getString("presentation_deeplink_url"), r.getString("presentation_fallback_url"), instructions);
        };
    }

    private static PaymentMethod paymentMethod(String value) {
        return value == null ? null : PaymentMethod.valueOf(value);
    }

    private static MapSqlParameterSource orderKey(UUID id) {
        return params("id", id).addValue("reference", id.toString());
    }

    private static MapSqlParameterSource params(String key, Object value) {
        return new MapSqlParameterSource(key, value);
    }

    private static Instant time(ResultSet r, String key) throws SQLException {
        var value = r.getObject(key, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }

    private static BusinessException orderNotFound() {
        return new BusinessException(404, "ORDER_NOT_FOUND", "Order was not found");
    }

    private record Plan(String code, int months, long amount, String currency, String benefits) {}
    private record StoredCheckout(CheckoutSession session, String email, String planName, String hash) {}
    private record Order(UUID userId,long amount,String currency,String status,int months,String providerStatus,
            String providerTransactionId) {}
}
