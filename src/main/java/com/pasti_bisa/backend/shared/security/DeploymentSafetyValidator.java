package com.pasti_bisa.backend.shared.security;

import java.util.Set;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DeploymentSafetyValidator implements InitializingBean {
    private static final Set<String> ENVIRONMENTS = Set.of("local", "test", "staging", "production");
    private final String environment;
    private final String visitorSalt;
    private final String rateLimitSalt;
    private final boolean bootstrapEnabled;
    private final boolean apiDocsEnabled;

    public DeploymentSafetyValidator(
            @Value("${pastisiap.deployment-environment:local}") String environment,
            @Value("${pastisiap.analytics.visitor-salt:local-development-only-change-me}") String visitorSalt,
            @Value("${pastisiap.security.rate-limit.salt:local-rate-limit-only-change-me}") String rateLimitSalt,
            @Value("${pastisiap.internal-access-bootstrap.enabled:false}") boolean bootstrapEnabled,
            @Value("${springdoc.api-docs.enabled:true}") boolean apiDocsEnabled) {
        this.environment = environment.strip().toLowerCase(java.util.Locale.ROOT);
        this.visitorSalt = visitorSalt;
        this.rateLimitSalt = rateLimitSalt;
        this.bootstrapEnabled = bootstrapEnabled;
        this.apiDocsEnabled = apiDocsEnabled;
    }

    @Override
    public void afterPropertiesSet() {
        if (!ENVIRONMENTS.contains(environment)) {
            throw new IllegalStateException("DEPLOYMENT_ENV must be local, test, staging, or production");
        }
        if (bootstrapEnabled && !Set.of("staging", "test").contains(environment)) {
            throw new IllegalStateException("Internal access bootstrap is restricted to staging or test");
        }
        if (Set.of("staging", "production").contains(environment)) {
            requireSecret(visitorSalt, "VISITOR_ANALYTICS_SALT", "local-development-only-change-me");
            requireSecret(rateLimitSalt, "RATE_LIMIT_SALT", "local-rate-limit-only-change-me");
            if (visitorSalt.strip().equals(rateLimitSalt.strip())) {
                throw new IllegalStateException("VISITOR_ANALYTICS_SALT and RATE_LIMIT_SALT must be different");
            }
        }
        if (environment.equals("production") && apiDocsEnabled) {
            throw new IllegalStateException("API documentation must be disabled in production");
        }
    }

    private static void requireSecret(String value, String name, String knownDefault) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isBlank() || normalized.equals(knownDefault) || normalized.length() < 32) {
            throw new IllegalStateException(name + " must contain at least 32 non-default characters");
        }
    }
}
