package com.pasti_bisa.backend.modules.identity.adapter.out.bootstrap;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InternalAccessBootstrapSeeder {
    private static final List<String> PRIVILEGED_ROLES = List.of("PLATFORM_ADMIN", "QUESTION_STAFF");
    private final NamedParameterJdbcTemplate jdbc;
    private final PasswordEncoder encoder;

    public InternalAccessBootstrapSeeder(NamedParameterJdbcTemplate jdbc, PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.encoder = encoder;
    }

    public record Account(UUID id, String email, String role, boolean created, boolean changed) {}
    public record Result(Account admin, Account staff, int revokedRoles, boolean changed) {}
    private record Existing(UUID id, String email, String passwordHash, String displayName, String userType,
            String status) {}

    @Transactional
    public Result seed(String adminEmail, String adminPassword, String staffEmail, String staffPassword) {
        String canonicalAdminEmail = validateEmail(adminEmail, "admin");
        String canonicalStaffEmail = validateEmail(staffEmail, "staff");
        validatePassword(adminPassword, "admin");
        validatePassword(staffPassword, "staff");
        if (canonicalAdminEmail.equals(canonicalStaffEmail)) {
            throw new IllegalArgumentException("Admin and question staff must use different email addresses");
        }
        if (adminPassword.equals(staffPassword)) {
            throw new IllegalArgumentException("Admin and question staff must use different passwords");
        }

        jdbc.queryForObject("SELECT pg_advisory_xact_lock(149243)", new MapSqlParameterSource(), Object.class);
        Account admin = ensureAccount(canonicalAdminEmail, "Staging Platform Admin", "PLATFORM_ADMIN", adminPassword);
        Account staff = ensureAccount(canonicalStaffEmail, "Staging Question Staff", "QUESTION_STAFF", staffPassword);

        var keepers = new MapSqlParameterSource("roles", PRIVILEGED_ROLES)
                .addValue("adminId", admin.id()).addValue("staffId", staff.id());
        int revoked = jdbc.update("""
                DELETE FROM user_role
                WHERE role_code IN (:roles) AND user_id NOT IN (:adminId, :staffId)
                """, keepers);
        boolean changed = admin.changed() || staff.changed() || revoked > 0;
        if (changed) {
            jdbc.update("""
                    INSERT INTO audit_event(id,action,entity_type,reason,after_redacted)
                    VALUES(gen_random_uuid(),'INTERNAL_ACCESS_BOOTSTRAPPED','ACCESS_CONTROL',
                           'AUTOMATED_STARTUP_BOOTSTRAP',
                           jsonb_build_object('adminId',CAST(:adminId AS text),'staffId',CAST(:staffId AS text),
                                              'revokedRoleCount',:revoked))
                    """, keepers.addValue("revoked", revoked));
        }
        return new Result(admin, staff, revoked, changed);
    }

    private Account ensureAccount(String email, String displayName, String role, String password) {
        var emailParams = new MapSqlParameterSource("email", email);
        var matches = jdbc.query("""
                SELECT id,email,password_hash,display_name,user_type,status
                FROM app_user WHERE email_canonical=:email FOR UPDATE
                """, emailParams, (row, number) -> new Existing(row.getObject("id", UUID.class),
                        row.getString("email"), row.getString("password_hash"), row.getString("display_name"),
                        row.getString("user_type"), row.getString("status")));

        boolean created = matches.isEmpty();
        Existing existing = created ? null : matches.getFirst();
        UUID id = created ? UUID.randomUUID() : existing.id();
        boolean passwordChanged = created || existing.passwordHash() == null
                || !encoder.matches(password, existing.passwordHash());
        boolean accountChanged = created || passwordChanged || !email.equals(existing.email())
                || !displayName.equals(existing.displayName()) || !"INTERNAL".equals(existing.userType())
                || !"ACTIVE".equals(existing.status());
        var params = new MapSqlParameterSource("id", id).addValue("email", email).addValue("name", displayName)
                .addValue("role", role).addValue("hash", passwordChanged ? encoder.encode(password) : existing.passwordHash());

        if (created) {
            jdbc.update("""
                    INSERT INTO app_user(id,email,email_canonical,password_hash,display_name,user_type,status)
                    VALUES(:id,:email,:email,:hash,:name,'INTERNAL','ACTIVE')
                    """, params);
        } else if (accountChanged) {
            jdbc.update("""
                    UPDATE app_user SET email=:email,email_canonical=:email,password_hash=:hash,
                        display_name=:name,user_type='INTERNAL',status='ACTIVE',updated_at=now()
                    WHERE id=:id
                    """, params);
        }

        int removedRoles = jdbc.update("DELETE FROM user_role WHERE user_id=:id AND role_code<>:role", params);
        int addedRole = jdbc.update("""
                INSERT INTO user_role(user_id,role_code) VALUES(:id,:role)
                ON CONFLICT(user_id,role_code) DO NOTHING
                """, params);
        return new Account(id, email, role, created, accountChanged || removedRoles > 0 || addedRole > 0);
    }

    private static String validateEmail(String email, String accountName) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (normalized.isBlank() || normalized.length() > 320 || !normalized.matches("^[^\\s@]+@[^\\s@]+$")) {
            throw new IllegalArgumentException("Configure a valid " + accountName + " bootstrap email");
        }
        return normalized;
    }

    private static void validatePassword(String password, String accountName) {
        int bytes = password == null ? 0 : password.getBytes(StandardCharsets.UTF_8).length;
        if (password == null || password.isBlank() || password.length() < 12 || bytes > 72) {
            throw new IllegalArgumentException(
                    "Configure the " + accountName + " bootstrap password with 12 to 72 UTF-8 bytes");
        }
    }
}
