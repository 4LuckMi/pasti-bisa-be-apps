package com.pasti_bisa.backend.modules.exam.adapter.out.persistence;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.exam.application.SessionBlueprintRepository;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.Blueprint;
import com.pasti_bisa.backend.shared.web.BusinessException;
import tools.jackson.databind.json.JsonMapper;

@Repository
public class JdbcSessionBlueprintRepository implements SessionBlueprintRepository {
    private static final String RULES = "{\"correctPoints\":1,\"wrongPoints\":0,\"emptyPoints\":0}";
    private final NamedParameterJdbcTemplate jdbc;
    private final JsonMapper json;

    public JdbcSessionBlueprintRepository(NamedParameterJdbcTemplate jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Blueprint create(SessionBlueprint session) {
        UUID policy = policy();
        UUID blueprint = UUID.randomUUID();
        UUID version = UUID.randomUUID();
        int count = session.sections().stream().mapToInt(SessionSection::questionCount).sum();
        int duration = count * session.secondsPerQuestion();
        var values = new MapSqlParameterSource("id", blueprint).addValue("version", version)
                .addValue("source", session.sourceId()).addValue("type", session.examTypeId())
                .addValue("mode", session.mode()).addValue("code", "source-session:" + blueprint)
                .addValue("title", session.title()).addValue("duration", duration).addValue("policy", policy);
        jdbc.update("""
            INSERT INTO blueprint(id,exam_type_id,code,title,mode,source_question_set_id)
            VALUES(:id,:type,:code,:title,:mode,:source::uuid)
            """, values);
        jdbc.update("""
            INSERT INTO blueprint_version(id,blueprint_id,version,duration_seconds,scoring_policy,scoring_policy_id)
            VALUES(:version,:id,1,:duration,'{}',:policy)
            """, values);
        int position = 1;
        for (var section : session.sections()) {
            insertSection(version, section, position++, session.repeatPolicy());
        }
        jdbc.update("UPDATE blueprint_version SET status='ACTIVE' WHERE id=:version", values);
        jdbc.update("UPDATE blueprint SET status='ACTIVE',active_version_id=:version WHERE id=:id", values);
        return new Blueprint(version, blueprint, session.examTypeId(), duration, policy, "BINARY",
                BigDecimal.valueOf(100), json.readTree(RULES), "SOURCE_BINARY", 1);
    }

    private void insertSection(UUID version, SessionSection section, int position, String repeatPolicy) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO blueprint_section(id,blueprint_version_id,subtest_id,position,item_count,filters)
            VALUES(:section,:version,:subtest,:position,:count,jsonb_build_object('repeatPolicy',:repeat::text))
            """, new MapSqlParameterSource("section", id).addValue("version", version)
                .addValue("subtest", section.subtestId()).addValue("position", position)
                .addValue("count", section.questionCount()).addValue("repeat", repeatPolicy));
        for (UUID source : section.sources()) {
            jdbc.update("INSERT INTO blueprint_section_source(section_id,question_set_id) VALUES(:section,:source)",
                    new MapSqlParameterSource("section", id).addValue("source", source));
        }
    }

    private UUID policy() {
        var rules = new MapSqlParameterSource("rules", RULES);
        jdbc.update("""
            INSERT INTO scoring_policy(id,code,version,method,rules,aggregation,scale,rounding,code_hash,status)
            VALUES(gen_random_uuid(),'SOURCE_BINARY',1,'BINARY',:rules::jsonb,'SUM',100,'HALF_UP','source-binary-v1','ACTIVE')
            ON CONFLICT(code,version) DO NOTHING
            """, rules);
        return jdbc.query("""
            SELECT id FROM scoring_policy WHERE code='SOURCE_BINARY' AND version=1 AND status='ACTIVE'
              AND method='BINARY' AND rules=:rules::jsonb AND scale=100 AND aggregation='SUM' AND rounding='HALF_UP'
            """, rules, (r, n) -> r.getObject("id", UUID.class)).stream().findFirst()
                .orElseThrow(() -> new BusinessException(409, "UNSUPPORTED_SCORING_POLICY",
                        "The source scoring policy is unavailable or has incompatible rules"));
    }
}
