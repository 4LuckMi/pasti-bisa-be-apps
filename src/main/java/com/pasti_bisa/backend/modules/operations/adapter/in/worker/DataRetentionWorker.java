package com.pasti_bisa.backend.modules.operations.adapter.in.worker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "pastisiap.worker.enabled", havingValue = "true")
public class DataRetentionWorker {
    private static final Logger log = LoggerFactory.getLogger(DataRetentionWorker.class);
    private static final int MAX_BATCHES_PER_RUN = 20;
    private final NamedParameterJdbcTemplate jdbc;
    private final int visitorRetentionDays;
    private final int batchSize;

    public DataRetentionWorker(NamedParameterJdbcTemplate jdbc,
            @Value("${pastisiap.maintenance.visitor-retention-days:395}") int visitorRetentionDays,
            @Value("${pastisiap.maintenance.delete-batch-size:5000}") int batchSize) {
        if (visitorRetentionDays < 1 || visitorRetentionDays > 3650) {
            throw new IllegalArgumentException("Visitor retention must be between 1 and 3650 days");
        }
        if (batchSize < 100 || batchSize > 50000) {
            throw new IllegalArgumentException("Retention delete batch size must be between 100 and 50000");
        }
        this.jdbc = jdbc;
        this.visitorRetentionDays = visitorRetentionDays;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = "${pastisiap.maintenance.retention-interval:PT6H}", initialDelayString = "PT1M")
    public void purge() {
        int visitorEvents = deleteVisitorEvents();
        int rateLimits = deleteExpiredRateLimits();
        if (visitorEvents > 0 || rateLimits > 0) {
            log.info("Retention cleanup completed visitorEvents={} rateLimitWindows={}", visitorEvents, rateLimits);
        }
    }

    private int deleteVisitorEvents() {
        var params = new MapSqlParameterSource("days", visitorRetentionDays).addValue("batch", batchSize);
        return deleteInBatches("""
                WITH doomed AS (
                  SELECT id FROM visitor_event
                  WHERE occurred_at < now() - make_interval(days => CAST(:days AS integer))
                  ORDER BY occurred_at,id LIMIT :batch
                )
                DELETE FROM visitor_event v USING doomed d WHERE v.id=d.id
                """, params);
    }

    private int deleteExpiredRateLimits() {
        var params = new MapSqlParameterSource("batch", batchSize);
        return deleteInBatches("""
                WITH doomed AS (
                  SELECT ctid FROM request_rate_limit WHERE expires_at < now()
                  ORDER BY expires_at LIMIT :batch
                )
                DELETE FROM request_rate_limit r USING doomed d WHERE r.ctid=d.ctid
                """, params);
    }

    private int deleteInBatches(String sql, MapSqlParameterSource params) {
        int total = 0;
        for (int batch = 0; batch < MAX_BATCHES_PER_RUN; batch++) {
            int deleted = jdbc.update(sql, params);
            total += deleted;
            if (deleted < batchSize) break;
        }
        return total;
    }
}
