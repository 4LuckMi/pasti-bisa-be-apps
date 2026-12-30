package com.pasti_bisa.backend.modules.exam.adapter.out.persistence;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.modules.exam.application.TrialResultRepository;
import com.pasti_bisa.backend.modules.exam.application.dto.TrialResultDtos.TrialItem;
import com.pasti_bisa.backend.modules.exam.application.dto.TrialResultDtos.TrialResult;
import tools.jackson.databind.json.JsonMapper;

@Repository
public class JdbcTrialResultRepository implements TrialResultRepository {
    private final NamedParameterJdbcTemplate jdbc;
    private final JsonMapper json;

    public JdbcTrialResultRepository(NamedParameterJdbcTemplate jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public Optional<TrialResult> find(String email) {
        return jdbc.query("""
            SELECT t.category,t.completed_at,t.items FROM trial_result t
            JOIN app_user u ON u.id=t.user_id
            WHERE u.email_canonical=:email
            """, new MapSqlParameterSource("email", email), (r, n) -> new TrialResult(r.getString("category"),
                r.getObject("completed_at", OffsetDateTime.class).toInstant(),
                List.of(json.readValue(r.getString("items"), TrialItem[].class)))).stream().findFirst();
    }

    @Override
    public void saveFirst(String email, TrialResult result) {
        jdbc.update("""
            INSERT INTO trial_result(user_id,category,completed_at,items)
            SELECT id,:category,:completed,:items::jsonb FROM app_user WHERE email_canonical=:email
            ON CONFLICT(user_id) DO NOTHING
            """, new MapSqlParameterSource("email", email).addValue("category", result.category())
                .addValue("completed", result.completedAt().atOffset(ZoneOffset.UTC))
                .addValue("items", json.writeValueAsString(result.items())));
    }
}
