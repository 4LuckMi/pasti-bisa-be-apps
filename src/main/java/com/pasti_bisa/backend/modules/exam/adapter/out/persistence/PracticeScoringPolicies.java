package com.pasti_bisa.backend.modules.exam.adapter.out.persistence;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.shared.web.BusinessException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Aturan nilai untuk sesi yang dimulai siswa sendiri. SKD memakai skor pilihan, ujian lain memakai benar/salah. */
@Repository
class PracticeScoringPolicies {
    private static final int VERSION = 1;
    private static final BigDecimal SCALE = BigDecimal.valueOf(100);
    private static final String BINARY_RULES = "{\"correctPoints\":1,\"wrongPoints\":0,\"emptyPoints\":0}";
    private static final String SKD_RULES = "{\"emptyPoints\":0}";

    record Policy(UUID id, String code, int version, String method, BigDecimal scale, JsonNode rules) {}

    private final NamedParameterJdbcTemplate jdbc;
    private final JsonMapper json;

    PracticeScoringPolicies(NamedParameterJdbcTemplate jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    Policy forExam(UUID examTypeId, String binaryCode) {
        return isSkd(examTypeId)
                ? policy("SKD_PRACTICE", "OPTION_WEIGHT", SKD_RULES)
                : policy(binaryCode, "BINARY", BINARY_RULES);
    }

    private boolean isSkd(UUID examTypeId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT EXISTS(
                SELECT 1 FROM subtest s
                WHERE s.exam_type_id=:type AND subtest_skd_scoring(s.id) IS NOT NULL)
            """, new MapSqlParameterSource("type", examTypeId), Boolean.class));
    }

    private Policy policy(String code, String method, String rules) {
        var values = new MapSqlParameterSource("code", code).addValue("version", VERSION).addValue("method", method)
                .addValue("rules", rules).addValue("scale", SCALE).addValue("hash", code + "-v" + VERSION);
        jdbc.update("""
            INSERT INTO scoring_policy(id,code,version,method,rules,aggregation,scale,rounding,code_hash,status)
            VALUES(gen_random_uuid(),:code,:version,:method,:rules::jsonb,'SUM',:scale,'HALF_UP',:hash,'ACTIVE')
            ON CONFLICT(code,version) DO NOTHING
            """, values);
        return jdbc.query("""
            SELECT id FROM scoring_policy
            WHERE code=:code AND version=:version AND status='ACTIVE' AND method=:method
              AND rules=:rules::jsonb AND scale=:scale AND aggregation='SUM' AND rounding='HALF_UP'
            """, values, (row, index) -> row.getObject("id", UUID.class)).stream().findFirst()
                .map(id -> new Policy(id, code, VERSION, method, SCALE, json.readTree(rules)))
                .orElseThrow(() -> new BusinessException(409, "UNSUPPORTED_SCORING_POLICY",
                        "The source scoring policy is unavailable or has incompatible rules"));
    }
}
