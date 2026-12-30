package com.pasti_bisa.backend.modules.exam.adapter.out.persistence;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.modules.exam.application.PracticeCategoryRepository;
import com.pasti_bisa.backend.modules.exam.application.dto.PracticeCategoryDtos.LatestScore;
import com.pasti_bisa.backend.modules.exam.application.dto.PracticeCategoryDtos.PracticeStock;

@Repository
public class JdbcPracticeCategoryRepository implements PracticeCategoryRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public JdbcPracticeCategoryRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<String> activeCategories() {
        return jdbc.query("""
            SELECT code FROM exam_category
            WHERE active AND code IN ('UTBK','CPNS','KEDINASAN','SEKOLAH')
            ORDER BY array_position(ARRAY['UTBK','CPNS','KEDINASAN','SEKOLAH'],code::text)
            """, new MapSqlParameterSource(), (r, n) -> r.getString("code"));
    }

    @Override
    public List<PracticeStock> stock() {
        // A question can sit in several banks, so availability counts distinct questions.
        return jdbc.query("""
            WITH mapped AS MATERIALIZED (
                SELECT p.question_set_id,p.subtest_id,p.session_count
                FROM practice_source_section p
                JOIN question_set qs ON qs.id=p.question_set_id
                WHERE p.session_count>0 AND qs.status='ACTIVE' AND qs.student_published_at IS NOT NULL
                    AND qs.usage_scope IN ('PRACTICE','BOTH')
            ), stock AS (
                SELECT m.subtest_id,count(DISTINCT p.question_id)::int AS available
                FROM mapped m
                JOIN distributable_question_pool p ON p.question_set_id=m.question_set_id AND p.subtest_id=m.subtest_id
                WHERE question_usage_allowed(p.question_id,'PRACTICE')
                GROUP BY m.subtest_id
            ), weights AS (
                SELECT subtest_id,sum(session_count)::int AS weight,
                    array_agg(question_set_id ORDER BY question_set_id) AS sources
                FROM mapped
                GROUP BY subtest_id
            )
            SELECT c.code AS category,c.name AS category_name,e.id AS exam_type_id,e.name AS exam_type,
                s.id AS subtest_id,s.name AS subtest_name,w.weight,stock.available,w.sources,
                coalesce(l.max_question_count,50) AS exam_limit
            FROM stock
            JOIN weights w ON w.subtest_id=stock.subtest_id
            JOIN subtest s ON s.id=stock.subtest_id AND s.active
            JOIN exam_type e ON e.id=s.exam_type_id AND e.active
            JOIN exam_category c ON c.id=e.category_id AND c.active
            LEFT JOIN practice_exam_limit l ON l.exam_type_id=e.id
            ORDER BY c.code,e.name,e.id,subtest_template_position(s.id),s.code,s.id
            """, new MapSqlParameterSource(), (r, n) -> new PracticeStock(r.getString("category"),
                r.getString("category_name"), r.getObject("exam_type_id", UUID.class), r.getString("exam_type"),
                r.getObject("subtest_id", UUID.class), r.getString("subtest_name"), r.getInt("weight"),
                r.getInt("available"), r.getInt("exam_limit"),
                Arrays.stream((Object[]) r.getArray("sources").getArray()).map(UUID.class::cast).toList()));
    }

    @Override
    public Map<String, LatestScore> latestScores(String email) {
        var scores = new HashMap<String, LatestScore>();
        RowCallbackHandler collect = row -> scores.put(row.getString("code"), new LatestScore(row.getObject("id", UUID.class),
                row.getBigDecimal("total_score"), row.getObject("finalized_at", OffsetDateTime.class).toInstant()));
        jdbc.query("""
            SELECT DISTINCT ON (c.code) c.code,a.id,score.total_score,a.finalized_at
            FROM attempt a
            JOIN app_user u ON u.id=a.user_id
            JOIN blueprint_version v ON v.id=a.blueprint_version_id
            JOIN blueprint b ON b.id=v.blueprint_id
            JOIN exam_type e ON e.id=b.exam_type_id
            JOIN exam_category c ON c.id=e.category_id
            JOIN score_run score ON score.attempt_id=a.id
            WHERE u.email_canonical=:email AND a.mode='PRACTICE' AND a.status='COMPLETED'
                AND a.terminal_reason IN ('SUBMITTED','TIMED_OUT')
            ORDER BY c.code,a.finalized_at DESC,score.computed_at DESC,a.id
            """, new MapSqlParameterSource("email", email), collect);
        return scores;
    }

    @Override
    public void holdPublications(String category) {
        jdbc.queryForObject("SELECT pg_advisory_xact_lock_shared(149243)", new MapSqlParameterSource(), Object.class);
        jdbc.query("""
            SELECT qs.id FROM question_set qs
            JOIN exam_type e ON e.id=qs.exam_type_id
            JOIN exam_category c ON c.id=e.category_id
            WHERE c.code=:category AND qs.status='ACTIVE' AND qs.student_published_at IS NOT NULL
                AND qs.usage_scope IN ('PRACTICE','BOTH')
            ORDER BY qs.id FOR SHARE OF qs
            """, new MapSqlParameterSource("category", category), (r, n) -> r.getObject("id", UUID.class));
    }
}
