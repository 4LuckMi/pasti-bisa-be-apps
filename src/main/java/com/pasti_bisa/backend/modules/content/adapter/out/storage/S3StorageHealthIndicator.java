package com.pasti_bisa.backend.modules.content.adapter.out.storage;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component("objectStorage")
@ConditionalOnProperty(name = {"pastisiap.storage.s3.enabled", "pastisiap.storage.s3.health-enabled"}, havingValue = "true")
class S3StorageHealthIndicator implements HealthIndicator {
    private final S3ImportFileStorage storage;

    S3StorageHealthIndicator(S3ImportFileStorage storage) {
        this.storage = storage;
    }

    @Override
    public Health health() {
        try {
            storage.probe();
            return Health.up().withDetail("provider", "S3").build();
        } catch (RuntimeException exception) {
            return Health.down().withDetail("provider", "S3")
                    .withDetail("error", exception.getClass().getSimpleName()).build();
        }
    }
}
