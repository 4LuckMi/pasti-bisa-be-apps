package com.pasti_bisa.backend;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.pasti_bisa.backend.modules.identity.adapter.out.bootstrap.InternalAccessBootstrapSeeder;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "pastisiap.deployment-environment=test",
        "pastisiap.internal-access-bootstrap.enabled=true",
        "pastisiap.internal-access-bootstrap.admin-email=admin.staging@example.com",
        "pastisiap.internal-access-bootstrap.admin-password=AdminStagingTest-strong123!",
        "pastisiap.internal-access-bootstrap.staff-email=staff.staging@example.com",
        "pastisiap.internal-access-bootstrap.staff-password=StaffStagingTest-strong456!"
})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class InternalAccessBootstrapIntegrationTests {
    private static final String ADMIN_EMAIL = "admin.staging@example.com";
    private static final String ADMIN_PASSWORD = "AdminStagingTest-strong123!";
    private static final String STAFF_EMAIL = "staff.staging@example.com";
    private static final String STAFF_PASSWORD = "StaffStagingTest-strong456!";
    private final UUID rogueAdmin = UUID.randomUUID();
    private final UUID rogueStaff = UUID.randomUUID();

    @Autowired InternalAccessBootstrapSeeder seeder;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;

    @Test
    @Order(1)
    void startupCreatesExactlyOneAccountForEachPrivilegedRole() {
        assertThat(roleEmails("PLATFORM_ADMIN")).containsExactly(ADMIN_EMAIL);
        assertThat(roleEmails("QUESTION_STAFF")).containsExactly(STAFF_EMAIL);
        assertAccount(ADMIN_EMAIL, ADMIN_PASSWORD, "PLATFORM_ADMIN");
        assertAccount(STAFF_EMAIL, STAFF_PASSWORD, "QUESTION_STAFF");
    }

    @Test
    @Order(2)
    void repeatedSeedRevokesPrivilegedRolesFromEveryOtherAccount() {
        insertAccount(rogueAdmin, "old-admin@example.com");
        insertAccount(rogueStaff, "old-staff@example.com");
        jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'CUSTOMER'),(?,'PLATFORM_ADMIN'),(?,'QUESTION_STAFF')",
                rogueAdmin, rogueAdmin, rogueStaff);

        var result = seeder.seed(ADMIN_EMAIL, ADMIN_PASSWORD, STAFF_EMAIL, STAFF_PASSWORD);

        assertThat(result.revokedRoles()).isEqualTo(2);
        assertThat(roleEmails("PLATFORM_ADMIN")).containsExactly(ADMIN_EMAIL);
        assertThat(roleEmails("QUESTION_STAFF")).containsExactly(STAFF_EMAIL);
        assertThat(jdbc.queryForList("SELECT role_code FROM user_role WHERE user_id=? ORDER BY role_code",
                String.class, rogueAdmin)).containsExactly("CUSTOMER");
        assertThat(jdbc.queryForList("SELECT role_code FROM user_role WHERE user_id=?", String.class, rogueStaff))
                .isEmpty();
    }

    @Test
    @Order(3)
    void unchangedSeedPreservesHashesAndRevisionsWhileChangedPasswordRotatesCredential() {
        var before = accountSecurity(ADMIN_EMAIL);
        assertThat(seeder.seed(ADMIN_EMAIL, ADMIN_PASSWORD, STAFF_EMAIL, STAFF_PASSWORD).changed()).isFalse();
        assertThat(accountSecurity(ADMIN_EMAIL)).isEqualTo(before);

        String rotated = "AdminStagingTest-rotated789!";
        String previousHash = jdbc.queryForObject("SELECT password_hash FROM app_user WHERE email_canonical=?",
                String.class, ADMIN_EMAIL);
        assertThat(encoder.matches(rotated, previousHash)).isFalse();
        var rotatedResult = seeder.seed(ADMIN_EMAIL, rotated, STAFF_EMAIL, STAFF_PASSWORD);
        assertThat(rotatedResult.admin().changed()).isTrue();
        assertThat(rotatedResult.changed()).isTrue();
        String hash = jdbc.queryForObject("SELECT password_hash FROM app_user WHERE email_canonical=?",
                String.class, ADMIN_EMAIL);
        assertThat(encoder.matches(rotated, hash)).isTrue();
        assertThat(encoder.matches(ADMIN_PASSWORD, hash)).isFalse();
    }

    private List<String> roleEmails(String role) {
        return jdbc.queryForList("""
                SELECT u.email_canonical FROM app_user u JOIN user_role r ON r.user_id=u.id
                WHERE r.role_code=? ORDER BY u.email_canonical
                """, String.class, role);
    }

    private void assertAccount(String email, String password, String role) {
        var row = jdbc.queryForMap("SELECT id,password_hash,user_type,status FROM app_user WHERE email_canonical=?", email);
        assertThat(row.get("user_type")).isEqualTo("INTERNAL");
        assertThat(row.get("status")).isEqualTo("ACTIVE");
        assertThat(encoder.matches(password, (String) row.get("password_hash"))).isTrue();
        assertThat(jdbc.queryForList("SELECT role_code FROM user_role WHERE user_id=?", String.class, row.get("id")))
                .containsExactly(role);
    }

    private void insertAccount(UUID id, String email) {
        jdbc.update("""
                INSERT INTO app_user(id,email,email_canonical,password_hash,display_name,user_type,status)
                VALUES(?,?,?,?,?,'INTERNAL','ACTIVE')
                """, id, email, email, encoder.encode("TemporaryAccessTest-123!"), "Previous privileged account");
    }

    private List<?> accountSecurity(String email) {
        return jdbc.queryForList("SELECT password_hash,auth_revision FROM app_user WHERE email_canonical=?", email);
    }

    @AfterAll
    void cleanup() {
        var ids = jdbc.queryForList("SELECT id FROM app_user WHERE email_canonical IN (?,?)", UUID.class,
                ADMIN_EMAIL, STAFF_EMAIL);
        ids.add(rogueAdmin);
        ids.add(rogueStaff);
        for (UUID id : ids) {
            jdbc.update("DELETE FROM audit_event WHERE actor_id=? OR entity_id=?", id, id);
            jdbc.update("DELETE FROM user_role WHERE user_id=?", id);
            jdbc.update("DELETE FROM user_profile WHERE user_id=?", id);
            jdbc.update("DELETE FROM app_user WHERE id=?", id);
        }
        jdbc.update("DELETE FROM audit_event WHERE action='INTERNAL_ACCESS_BOOTSTRAPPED'");
    }
}
