package com.pasti_bisa.backend.modules.identity.adapter.out.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!worker")
@ConditionalOnProperty(name = "pastisiap.internal-access-bootstrap.enabled", havingValue = "true")
public class InternalAccessBootstrapRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(InternalAccessBootstrapRunner.class);
    private final InternalAccessBootstrapSeeder seeder;
    private final String adminEmail;
    private final String adminPassword;
    private final String staffEmail;
    private final String staffPassword;

    public InternalAccessBootstrapRunner(InternalAccessBootstrapSeeder seeder,
            @Value("${pastisiap.internal-access-bootstrap.admin-email:}") String adminEmail,
            @Value("${pastisiap.internal-access-bootstrap.admin-password:}") String adminPassword,
            @Value("${pastisiap.internal-access-bootstrap.staff-email:}") String staffEmail,
            @Value("${pastisiap.internal-access-bootstrap.staff-password:}") String staffPassword) {
        this.seeder = seeder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.staffEmail = staffEmail;
        this.staffPassword = staffPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        var result = seeder.seed(adminEmail, adminPassword, staffEmail, staffPassword);
        log.info("Internal access bootstrap ready admin={} staff={} revokedRoles={} changed={}",
                result.admin().email(), result.staff().email(), result.revokedRoles(), result.changed());
    }
}
