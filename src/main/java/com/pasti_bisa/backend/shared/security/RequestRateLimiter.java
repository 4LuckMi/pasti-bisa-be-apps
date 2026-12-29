package com.pasti_bisa.backend.shared.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Component
public class RequestRateLimiter {
    private final NamedParameterJdbcTemplate jdbc;
    private final Clock clock;
    private final String salt;
    private final boolean enabled;

    public RequestRateLimiter(NamedParameterJdbcTemplate jdbc, Clock clock,
            @Value("${pastisiap.security.rate-limit.salt:local-rate-limit-only-change-me}") String salt,
            @Value("${pastisiap.security.rate-limit.enabled:true}") boolean enabled) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.salt = salt;
        this.enabled = enabled;
    }

    public Decision acquire(String scope, String subject, int limit, Duration window) {
        if (!enabled) return new Decision(true, 0);
        if (limit < 1 || window.isZero() || window.isNegative()) throw new IllegalArgumentException("Invalid rate limit rule");
        Instant now = clock.instant();
        long windowSeconds = window.toSeconds();
        Instant windowStart = Instant.ofEpochSecond(Math.floorDiv(now.getEpochSecond(), windowSeconds) * windowSeconds);
        Instant expiresAt = windowStart.plus(window).plus(Duration.ofMinutes(1));
        var params = new MapSqlParameterSource("scope", scope)
                .addValue("subject", hash(subject))
                .addValue("windowStart", OffsetDateTime.ofInstant(windowStart, ZoneOffset.UTC))
                .addValue("expiresAt", OffsetDateTime.ofInstant(expiresAt, ZoneOffset.UTC));
        int hits = jdbc.queryForObject("""
                INSERT INTO request_rate_limit(scope,subject_hash,window_start,hit_count,expires_at)
                VALUES(:scope,:subject,:windowStart,1,:expiresAt)
                ON CONFLICT(scope,subject_hash,window_start) DO UPDATE
                SET hit_count=request_rate_limit.hit_count+1,expires_at=excluded.expires_at
                RETURNING hit_count
                """, params, Integer.class);
        long retryAfter = Math.max(1, Duration.between(now, windowStart.plus(window)).toSeconds());
        return new Decision(hits <= limit, retryAfter);
    }

    public void require(String scope, String subject, int limit, Duration window) {
        Decision decision = acquire(scope, subject, limit, window);
        if (!decision.allowed()) {
            throw new BusinessException(429, "RATE_LIMITED", "Too many requests; retry later",
                    java.util.Map.of(), java.util.Map.of("retryAfterSeconds", decision.retryAfterSeconds()));
        }
    }

    private String hash(String subject) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest((salt + ":" + subject).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    public record Decision(boolean allowed, long retryAfterSeconds) {}
}
