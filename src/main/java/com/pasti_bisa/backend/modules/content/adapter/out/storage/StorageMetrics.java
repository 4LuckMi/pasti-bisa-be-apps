package com.pasti_bisa.backend.modules.content.adapter.out.storage;

import java.time.Duration;
import org.springframework.stereotype.Component;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import com.pasti_bisa.backend.modules.content.application.StorageProvider;

@Component
class StorageMetrics {
    private final MeterRegistry registry;

    StorageMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    void record(StorageProvider provider, String operation, String outcome, long startedAt, long bytes) {
        Timer.builder("pastisiap.storage.operation")
                .tag("provider", provider.name())
                .tag("operation", operation)
                .tag("outcome", outcome)
                .register(registry)
                .record(Duration.ofNanos(System.nanoTime() - startedAt));
        if (bytes >= 0) {
            DistributionSummary.builder("pastisiap.storage.bytes")
                    .baseUnit("bytes")
                    .tag("provider", provider.name())
                    .tag("operation", operation)
                    .register(registry)
                    .record(bytes);
        }
    }
}
