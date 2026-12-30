package com.pasti_bisa.backend.modules.commerce.adapter.out.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.modules.commerce.application.VoucherRepository;
import com.pasti_bisa.backend.modules.commerce.application.dto.VoucherDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;
import com.pasti_bisa.backend.shared.web.PageResponse;

@Repository
public class JdbcVoucherRepository implements VoucherRepository {
    private static final String SUMMARY = """
        SELECT v.*, counts.reserved, counts.used
        FROM voucher v
        CROSS JOIN LATERAL (
            SELECT count(*) FILTER (WHERE status='RESERVED') AS reserved,
                count(*) FILTER (WHERE status='USED') AS used
            FROM voucher_redemption
            WHERE voucher_id=v.id AND status IN ('RESERVED','USED')
        ) counts
        """;

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcVoucherRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public PageResponse<VoucherResponse> list(VoucherQuery query) {
        int offset = query.offset() == null ? 0 : query.offset();
        int limit = query.limit() == null ? 20 : query.limit();
        var values = new MapSqlParameterSource("includeArchived", Boolean.TRUE.equals(query.includeArchived()))
            .addValue("offset", offset).addValue("limit", limit);
        long total = jdbc.queryForObject("""
            SELECT count(*) FROM voucher v WHERE :includeArchived OR v.archived_at IS NULL
            """, values, Long.class);
        var items = jdbc.query(SUMMARY + """
            WHERE :includeArchived OR v.archived_at IS NULL
            ORDER BY v.created_at DESC, v.id LIMIT :limit OFFSET :offset
            """, values, JdbcVoucherRepository::map);
        return new PageResponse<>(items, total, offset, limit);
    }

    @Override
    public VoucherResponse find(UUID id) {
        return jdbc.query(SUMMARY + " WHERE v.id=:id", key(id), JdbcVoucherRepository::map).stream().findFirst()
            .orElseThrow(() -> new BusinessException(404, "VOUCHER_NOT_FOUND", "Voucher was not found"));
    }

    @Override
    public void lock(UUID id) {
        jdbc.query("SELECT id FROM voucher WHERE id=:id FOR UPDATE", key(id), (r, n) -> r.getObject("id", UUID.class))
            .stream().findFirst().orElseThrow(() -> new BusinessException(404, "VOUCHER_NOT_FOUND", "Voucher was not found"));
    }

    @Override
    public void validatePlan(UUID planId, long discount) {
        var price = jdbc.query("SELECT amount_minor FROM plan WHERE id=:id AND currency='IDR'", key(planId),
            (r, n) -> r.getLong("amount_minor")).stream().findFirst()
            .orElseThrow(() -> new BusinessException(422, "VOUCHER_PLAN_INVALID", "Voucher requires an existing IDR plan"));
        if (discount >= price) {
            throw new BusinessException(422, "VOUCHER_DISCOUNT_INVALID", "Voucher discount must leave a positive amount to pay");
        }
    }

    @Override
    public VoucherResponse create(String code, VoucherRules rules) {
        UUID id = UUID.randomUUID();
        int created = jdbc.update("""
            INSERT INTO voucher(id,code,plan_id,discount_minor,starts_at,ends_at,total_quota,per_account_limit,active,
                show_to_students,show_banner,show_popup,repeat_after_days)
            VALUES (:id,:code,:plan,:discount,:starts,:ends,:quota,:perAccount,:active,
                :showToStudents,:showBanner,:showPopup,:repeatAfterDays)
            ON CONFLICT (code) DO NOTHING
            """, values(id, rules).addValue("code", code));
        if (created == 0) {
            throw new BusinessException(409, "VOUCHER_CODE_EXISTS", "Voucher code already exists");
        }
        return find(id);
    }

    @Override
    public VoucherResponse update(UUID id, VoucherRules rules) {
        jdbc.update("""
            UPDATE voucher SET plan_id=:plan,discount_minor=:discount,starts_at=:starts,ends_at=:ends,
                total_quota=:quota,per_account_limit=:perAccount,active=:active,
                show_to_students=:showToStudents,show_banner=:showBanner,show_popup=:showPopup,
                repeat_after_days=:repeatAfterDays,updated_at=now()
            WHERE id=:id
            """, values(id, rules));
        return find(id);
    }

    @Override
    public VoucherResponse archive(UUID id, Instant now) {
        jdbc.update("UPDATE voucher SET active=false,archived_at=:now,updated_at=:now WHERE id=:id",
            key(id).addValue("now", utc(now)));
        return find(id);
    }

    @Override
    public List<VoucherOffer> offers(String email, Instant now) {
        // Same quota and per-account rules as reserve(), so an offered code is accepted at checkout.
        return jdbc.query("""
            SELECT v.code,v.discount_minor,v.ends_at,v.show_banner,v.show_popup,v.repeat_after_days,
                p.id AS plan_id,p.name AS plan_name,p.months,p.amount_minor,p.currency
            FROM voucher v
            JOIN plan p ON p.id=v.plan_id AND p.active AND p.currency='IDR' AND p.amount_minor>v.discount_minor
            CROSS JOIN LATERAL (
                SELECT count(*) AS total,count(*) FILTER (WHERE u.email_canonical=:email) AS mine
                FROM voucher_redemption r
                JOIN purchase_order o ON o.id=r.order_id
                JOIN app_user u ON u.id=o.user_id
                WHERE r.voucher_id=v.id AND r.status IN ('RESERVED','USED')
            ) uses
            WHERE v.show_to_students AND v.active AND v.archived_at IS NULL
                AND v.starts_at<=:now AND v.ends_at>:now
                AND uses.total<v.total_quota AND uses.mine<v.per_account_limit
            ORDER BY v.discount_minor DESC,v.ends_at,v.id
            """, new MapSqlParameterSource("email", email).addValue("now", utc(now)),
            (r, n) -> new VoucherOffer(r.getString("code"), r.getLong("discount_minor"), time(r, "ends_at"),
                r.getBoolean("show_banner"), r.getBoolean("show_popup"), r.getObject("repeat_after_days", Integer.class),
                new OfferPlan(r.getObject("plan_id", UUID.class), r.getString("plan_name"), r.getInt("months"),
                    r.getLong("amount_minor"), r.getString("currency"))));
    }

    @Override
    public long reserve(UUID orderId, String code, UUID planId, long originalAmount, Instant now) {
        // The lock serializes reservations, payment transitions and rule changes for this voucher.
        UUID voucherId = jdbc.query("SELECT id FROM voucher WHERE code=:code FOR UPDATE",
            new MapSqlParameterSource("code", code), (r, n) -> r.getObject("id", UUID.class)).stream().findFirst()
            .orElseThrow(JdbcVoucherRepository::unavailable);
        var voucher = find(voucherId);
        if (!voucher.active() || !voucher.planId().equals(planId) || now.isBefore(voucher.startsAt())
                || !now.isBefore(voucher.endsAt())) {
            throw unavailable();
        }
        if (voucher.discountMinor() >= originalAmount) {
            throw new BusinessException(422, "VOUCHER_DISCOUNT_INVALID", "Voucher discount must leave a positive amount to pay");
        }
        if (voucher.available() == 0) {
            throw new BusinessException(409, "VOUCHER_QUOTA_EXHAUSTED", "Voucher quota has been exhausted");
        }

        var order = new MapSqlParameterSource("voucher", voucherId).addValue("order", orderId);
        long accountUses = jdbc.queryForObject("""
            SELECT count(*) FROM voucher_redemption r
            JOIN purchase_order used_order ON used_order.id=r.order_id
            JOIN purchase_order new_order ON new_order.user_id=used_order.user_id AND new_order.id=:order
            WHERE r.voucher_id=:voucher AND r.status IN ('RESERVED','USED')
            """, order, Long.class);
        if (accountUses >= voucher.perAccountLimit()) {
            throw new BusinessException(409, "VOUCHER_ACCOUNT_LIMIT_REACHED", "Account voucher limit has been reached");
        }

        jdbc.update("""
            INSERT INTO voucher_redemption(order_id,voucher_id,code_snapshot,original_amount_minor,discount_minor,status)
            VALUES(:order,:voucher,:code,:original,:discount,'RESERVED')
            """, order.addValue("code", code).addValue("original", originalAmount).addValue("discount", voucher.discountMinor()));
        return originalAmount - voucher.discountMinor();
    }

    @Override
    public void use(UUID orderId, Instant now) {
        transition(orderId, now, "USED");
    }

    @Override
    public void release(UUID orderId, Instant now) {
        transition(orderId, now, "RELEASED");
    }

    private void transition(UUID orderId, Instant now, String next) {
        var order = new MapSqlParameterSource("order", orderId);
        boolean hasVoucher = !jdbc.query("""
            SELECT v.id FROM voucher v JOIN voucher_redemption r ON r.voucher_id=v.id
            WHERE r.order_id=:order FOR UPDATE OF v
            """, order, (r, n) -> r.getObject("id", UUID.class)).isEmpty();
        if (hasVoucher) {
            jdbc.update("""
                UPDATE voucher_redemption SET status=:next,updated_at=:now
                WHERE order_id=:order AND (status='RESERVED' OR (status='RELEASED' AND :next='USED'))
                """, order.addValue("next", next).addValue("now", utc(now)));
        }
    }

    private static VoucherResponse map(ResultSet r, int row) throws SQLException {
        long reserved = r.getLong("reserved");
        long used = r.getLong("used");
        int quota = r.getInt("total_quota");
        return new VoucherResponse(r.getObject("id", UUID.class), r.getString("code"), r.getObject("plan_id", UUID.class),
            r.getLong("discount_minor"), time(r, "starts_at"), time(r, "ends_at"), quota, r.getInt("per_account_limit"),
            r.getBoolean("active"), time(r, "archived_at"), reserved, used, Math.max(0, quota - reserved - used),
            r.getBoolean("show_to_students"), r.getBoolean("show_banner"), r.getBoolean("show_popup"),
            r.getObject("repeat_after_days", Integer.class));
    }

    private static MapSqlParameterSource key(UUID id) {
        return new MapSqlParameterSource("id", id);
    }

    private static MapSqlParameterSource values(UUID id, VoucherRules rules) {
        return key(id).addValue("plan", rules.planId()).addValue("discount", rules.discountMinor())
            .addValue("starts", utc(rules.startsAt())).addValue("ends", utc(rules.endsAt()))
            .addValue("quota", rules.totalQuota()).addValue("perAccount", rules.perAccountLimit())
            .addValue("active", rules.active())
            .addValue("showToStudents", rules.display().showToStudents())
            .addValue("showBanner", rules.display().showBanner())
            .addValue("showPopup", rules.display().showPopup())
            .addValue("repeatAfterDays", rules.display().repeatAfterDays(), Types.INTEGER);
    }

    private static Instant time(ResultSet r, String column) throws SQLException {
        var value = r.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private static OffsetDateTime utc(Instant value) {
        return value.atOffset(ZoneOffset.UTC);
    }

    private static BusinessException unavailable() {
        return new BusinessException(422, "VOUCHER_NOT_AVAILABLE", "Voucher is not available for this plan and time");
    }
}
