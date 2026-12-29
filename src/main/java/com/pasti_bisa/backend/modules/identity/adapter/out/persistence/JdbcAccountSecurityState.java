package com.pasti_bisa.backend.modules.identity.adapter.out.persistence;

import java.util.Optional;
import java.util.Arrays;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.shared.security.AccountSecurityState;

@Repository
public class JdbcAccountSecurityState implements AccountSecurityState {
    private final NamedParameterJdbcTemplate jdbc;

    public JdbcAccountSecurityState(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<State> find(String email) {
        return jdbc.query("""
                SELECT u.status,u.auth_revision,
                  coalesce(array_agg(r.role_code ORDER BY r.role_code) FILTER(WHERE r.role_code IS NOT NULL),ARRAY[]::varchar[]) roles
                FROM app_user u LEFT JOIN user_role r ON r.user_id=u.id
                WHERE u.email_canonical=:email
                GROUP BY u.id,u.status,u.auth_revision
                """,
                new MapSqlParameterSource("email", email.toLowerCase(java.util.Locale.ROOT)),
                (rs, row) -> new State(rs.getString("status"), rs.getLong("auth_revision"),
                        Arrays.asList((String[]) rs.getArray("roles").getArray())))
                .stream().findFirst();
    }
}
