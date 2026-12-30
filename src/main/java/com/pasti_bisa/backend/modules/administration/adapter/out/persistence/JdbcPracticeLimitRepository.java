package com.pasti_bisa.backend.modules.administration.adapter.out.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.modules.administration.application.PracticeLimitRepository;
import com.pasti_bisa.backend.modules.administration.application.dto.PracticeLimitDtos.PracticeLimit;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Repository
public class JdbcPracticeLimitRepository implements PracticeLimitRepository {
    private static final String SELECT = """
        SELECT e.id,c.code AS category,e.name AS exam_type,coalesce(l.max_question_count,50) AS max_question_count
        FROM exam_type e
        JOIN exam_category c ON c.id=e.category_id AND c.active
        LEFT JOIN practice_exam_limit l ON l.exam_type_id=e.id
        WHERE e.active
        """;
    private final NamedParameterJdbcTemplate jdbc;

    public JdbcPracticeLimitRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<PracticeLimit> list() {
        return jdbc.query(SELECT + " ORDER BY c.code,e.name,e.id", new MapSqlParameterSource(), JdbcPracticeLimitRepository::map);
    }

    @Override
    public PracticeLimit lock(UUID examTypeId) {
        var id = new MapSqlParameterSource("id", examTypeId);
        jdbc.query("SELECT id FROM exam_type WHERE id=:id FOR NO KEY UPDATE", id, (r, n) -> r.getObject("id", UUID.class));
        return jdbc.query(SELECT + " AND e.id=:id", id, JdbcPracticeLimitRepository::map).stream().findFirst()
                .orElseThrow(() -> new BusinessException(404, "EXAM_TYPE_NOT_FOUND", "Active exam type was not found"));
    }

    @Override
    public void save(UUID examTypeId, int maxQuestionCount, UUID actor) {
        jdbc.update("""
            INSERT INTO practice_exam_limit(exam_type_id,max_question_count,updated_by)
            VALUES(:id,:maximum,:actor)
            ON CONFLICT(exam_type_id) DO UPDATE
            SET max_question_count=excluded.max_question_count,updated_by=excluded.updated_by,updated_at=now()
            """, new MapSqlParameterSource("id", examTypeId).addValue("maximum", maxQuestionCount).addValue("actor", actor));
    }

    private static PracticeLimit map(ResultSet r, int row) throws SQLException {
        return new PracticeLimit(r.getObject("id", UUID.class), r.getString("category"), r.getString("exam_type"),
                r.getInt("max_question_count"));
    }
}
