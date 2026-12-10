package com.pasti_bisa.backend.modules.commerce.adapter.out.persistence;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.commerce.application.CommerceRepository;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider.*;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Repository
public class JdbcCommerceRepository implements CommerceRepository {
    private static final String ORDER_SELECT = """
        SELECT o.*, p.name AS plan_name, u.email_canonical FROM purchase_order o
        JOIN plan p ON p.id=o.plan_id JOIN app_user u ON u.id=o.user_id
        """;
    private final NamedParameterJdbcTemplate jdbc;

    public JdbcCommerceRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public CheckoutDraft prepare(String email, UUID planId, String key, String hash, Instant expiresAt) {
        var lookup = params("email", email).addValue("key", key);
        var prior = findCheckout(lookup);
        if (prior.isPresent()) {
            return replay(prior.get(), planId, hash);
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
            .addValue("providerOrder", id.toString()).addValue("expires", utc(expiresAt));
        jdbc.update("""
            INSERT INTO purchase_order(id,user_id,plan_id,amount_minor,currency,status,idempotency_key,plan_code_snapshot,
                months_snapshot,benefits_snapshot,provider,provider_order_id,expires_at,request_hash)
            VALUES(:id,(SELECT id FROM app_user WHERE email_canonical=:email),:plan,:amount,:currency,'PENDING',:key,
                :code,:months,:benefits::jsonb,'MIDTRANS',:providerOrder,:expires,:hash)
            ON CONFLICT (user_id,idempotency_key) DO NOTHING
            """, values);
        return replay(findCheckout(lookup).orElseThrow(), planId, hash);
    }

    private Optional<StoredCheckout> findCheckout(MapSqlParameterSource lookup) {
        return jdbc.query(ORDER_SELECT + " WHERE u.email_canonical=:email AND o.idempotency_key=:key", lookup,
            (r, n) -> new StoredCheckout(session(r, n), r.getString("email_canonical"), r.getString("plan_name"),
                r.getString("request_hash"))).stream().findFirst();
    }

    private static CheckoutDraft replay(StoredCheckout prior, UUID planId, String hash) {
        if (!"MIDTRANS".equals(prior.session().provider()) || !planId.equals(prior.session().planId())
                || (prior.hash() != null && !hash.equals(prior.hash()))) {
            throw new BusinessException(409, "IDEMPOTENCY_CONFLICT", "Key was used for another checkout request");
        }
        return new CheckoutDraft(prior.session(), prior.email(), prior.planName());
    }

    @Override
    public Optional<Instant> claimCheckout(UUID id, Instant now) {
        return jdbc.query("""
            UPDATE purchase_order SET checkout_claim_until=:now + interval '30 seconds'
            WHERE id=:id AND status='PENDING' AND checkout_redirect_url IS NULL AND expires_at > :now
                AND (checkout_claim_until IS NULL OR checkout_claim_until <= :now)
            RETURNING checkout_claim_until
            """, params("id", id).addValue("now", utc(now)), (r, n) -> time(r, "checkout_claim_until")).stream().findFirst();
    }

    @Override
    public CheckoutSession attachProvider(UUID id, Instant claimUntil, CheckoutResult result) {
        var lookup = params("id", id).addValue("claim", utc(claimUntil)).addValue("reference", result.reference())
            .addValue("token", result.token()).addValue("url", result.redirectUrl());
        jdbc.update("""
            UPDATE purchase_order SET provider_order_id=:reference,checkout_token=:token,checkout_redirect_url=:url,
                checkout_claim_until=NULL,updated_at=now(),revision=revision+1
            WHERE id=:id AND status='PENDING' AND checkout_claim_until=:claim
            """, lookup);
        return jdbc.queryForObject(ORDER_SELECT + " WHERE o.id=:id", lookup, this::session);
    }

    @Override
    public CheckoutSession checkout(String email, UUID id) {
        return jdbc.query(ORDER_SELECT + " WHERE o.id=:id AND u.email_canonical=:email",
            params("id", id).addValue("email", email), this::session).stream().findFirst()
            .orElseThrow(JdbcCommerceRepository::orderNotFound);
    }

    @Override
    public PaymentStatus payment(String email, UUID id) {
        return jdbc.query(ORDER_SELECT + " WHERE o.id=:id AND u.email_canonical=:email",
            params("id", id).addValue("email", email), (r, n) -> new PaymentStatus(r.getObject("id", UUID.class),
                r.getString("status"), r.getString("provider"), r.getString("provider_order_id"), r.getLong("amount_minor"),
                r.getString("currency"), time(r, "updated_at"))).stream().findFirst()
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
            SELECT user_id,amount_minor,currency,status,months_snapshot,provider_status FROM purchase_order
            WHERE id=:id AND provider='MIDTRANS' AND provider_order_id=:reference FOR UPDATE
            """, orderKey(id), (r, n) -> new Order(r.getObject("user_id", UUID.class), r.getLong("amount_minor"),
                r.getString("currency"), r.getString("status"), r.getInt("months_snapshot"), r.getString("provider_status")))
            .stream().findFirst();
        if (order.isEmpty()) {
            return new WebhookResponse(false, false, "UNKNOWN");
        }

        var current = order.get();
        if (!id.toString().equals(status.orderId()) || status.amount().compareTo(BigDecimal.valueOf(current.amount())) != 0
                || (status.currency() != null && !status.currency().equals(current.currency()))) {
            return new WebhookResponse(false, false, current.status());
        }

        recordEvent(id, status, current.amount(), now);
        String next = nextStatus(current.status(), status);
        if (!next.equals(current.status()) || ("PENDING".equals(next) && !status.status().equals(current.providerStatus()))) {
            jdbc.update("""
                UPDATE purchase_order SET status=:status,provider_status=:providerStatus,last_status_at=:at,
                    updated_at=now(),revision=revision+1 WHERE id=:id
                """, params("id", id).addValue("status", next).addValue("providerStatus", status.status()).addValue("at", utc(now)));
            if ("PAID".equals(next)) {
                activate(id, current.userId(), current.months(), now);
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
    public void expireUnstartedOrder(UUID id, Instant now) {
        jdbc.update("""
            UPDATE purchase_order SET status='EXPIRED',updated_at=now(),revision=revision+1
            WHERE id=:id AND status='PENDING' AND provider_status IS NULL AND expires_at + interval '5 minutes' <= :now
            """, params("id", id).addValue("now", utc(now)));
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
        return new CheckoutSession(r.getObject("id", UUID.class), r.getString("status"), r.getObject("plan_id", UUID.class),
            r.getString("plan_code_snapshot"), r.getLong("amount_minor"), r.getString("currency"), r.getString("provider"),
            r.getString("provider_order_id"), r.getString("checkout_token"), r.getString("checkout_redirect_url"),
            time(r, "expires_at"), time(r, "created_at"));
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
    private record Order(UUID userId, long amount, String currency, String status, int months, String providerStatus) {}
}
