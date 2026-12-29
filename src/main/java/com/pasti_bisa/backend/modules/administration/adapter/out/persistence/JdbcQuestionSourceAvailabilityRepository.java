package com.pasti_bisa.backend.modules.administration.adapter.out.persistence;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.pasti_bisa.backend.modules.administration.application.QuestionSourceAvailabilityRepository;
import com.pasti_bisa.backend.modules.administration.application.dto.QuestionSourceAvailabilityDtos.PracticeSection;
import com.pasti_bisa.backend.modules.administration.application.dto.QuestionSourceAvailabilityDtos.PracticeSectionRequest;
import com.pasti_bisa.backend.modules.administration.application.dto.QuestionSourceAvailabilityDtos.QuestionSourceAvailability;
import com.pasti_bisa.backend.modules.administration.application.dto.QuestionSourceAvailabilityDtos.QuestionSourceAvailabilitySource;
import com.pasti_bisa.backend.modules.administration.application.dto.QuestionSourceAvailabilityDtos.QuestionSourceStatusChange;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Repository
public class JdbcQuestionSourceAvailabilityRepository implements QuestionSourceAvailabilityRepository {
    private static final int MAX_SESSION_QUESTIONS = 50;
    private static final String SOURCE_SELECT="""
        SELECT qs.id,qs.status,qs.revision,qs.usage_scope,
          qs.student_published_at IS NOT NULL AS published_to_students,
          EXISTS(SELECT 1 FROM question_set_practice_section m WHERE m.question_set_id=qs.id) AS practice_configured,
          (SELECT count(DISTINCT item.question_id)
           FROM question_set_release release
           JOIN question_set_release_item item ON item.release_id=release.id
           JOIN release_eligible_question_version eligible
             ON eligible.question_id=item.question_id AND eligible.version_id=item.question_version_id
           WHERE release.question_set_id=qs.id AND release.status='APPROVED') AS published_count
        FROM question_set qs
        WHERE qs.id=:id
        """;

    private final NamedParameterJdbcTemplate jdbc;
    private final RowMapper<QuestionSourceAvailabilitySource> sourceMapper=(row,index)->new QuestionSourceAvailabilitySource(
            row.getObject("id",UUID.class),row.getString("status"),row.getLong("revision"),row.getString("usage_scope"),
            row.getLong("published_count"),row.getBoolean("published_to_students"),
            row.getBoolean("practice_configured"),practiceSections(row.getObject("id",UUID.class)));

    public JdbcQuestionSourceAvailabilityRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc=jdbc;
    }

    private MapSqlParameterSource parameters(UUID id) {
        return new MapSqlParameterSource("id",id);
    }

    private List<PracticeSection> practiceSections(UUID id) {
        return jdbc.query("""
            SELECT s.id, s.code, s.name, p.available, p.session_count
            FROM practice_source_section p
            JOIN question_set qs ON qs.id = p.question_set_id AND qs.usage_scope IN ('PRACTICE', 'BOTH')
            JOIN subtest s ON s.id = p.subtest_id
            WHERE p.question_set_id = :id
            ORDER BY subtest_template_position(s.id), s.code, s.id
            """, parameters(id), (row, index) -> new PracticeSection(row.getObject("id", UUID.class),
                row.getString("code"), row.getString("name"), row.getInt("available"), row.getInt("session_count")));
    }

    private QuestionSourceAvailabilitySource source(UUID id) {
        return jdbc.queryForObject(SOURCE_SELECT,parameters(id),sourceMapper);
    }

    @Override
    public QuestionSourceAvailability availability(UUID id) {
        var source=source(id);
        long activeTryouts=jdbc.queryForObject("""
            SELECT count(DISTINCT blueprint.id)
            FROM blueprint
            JOIN blueprint_section section ON section.blueprint_version_id=blueprint.active_version_id
            JOIN blueprint_section_source selected ON selected.section_id=section.id
            WHERE selected.question_set_id=:id
              AND blueprint.mode='TRYOUT'
              AND blueprint.source_question_set_id IS NULL
              AND blueprint.status IN ('ACTIVE','PUBLISHED')
            """,parameters(id),Long.class);
        boolean practiceScope=source.usageScope().equals("PRACTICE")||source.usageScope().equals("BOTH");
        boolean visible=source.publishedToStudents()&&source.status().equals("ACTIVE")&&practiceScope
                &&source.practiceSections().stream().anyMatch(section->section.questionCount()>0);
        var warnings=new ArrayList<String>();
        if(visible)warnings.add("AFFECTS_PRACTICE_CATALOG");
        if(activeTryouts>0)warnings.add("AFFECTS_ACTIVE_TRYOUTS");
        return new QuestionSourceAvailability(source,visible,activeTryouts,warnings,Instant.now());
    }

    private QuestionSourceAvailabilitySource lock(UUID id, long expectedRevision) {
        jdbc.queryForObject("SELECT id FROM question_set WHERE id=:id FOR UPDATE", parameters(id), UUID.class);
        var current = source(id);
        if (current.revision() != expectedRevision) {
            throw new BusinessException(409, "SOURCE_STATUS_STALE", "Source changed; reload availability before changing its status");
        }
        return current;
    }

    private static BusinessException invalidPractice(String message) {
        return new BusinessException(400, "INVALID_PRACTICE_SECTIONS", message);
    }

    /** Subtes yang ikut latihan beserta jumlahnya. Angka 0 berarti subtes tidak ikut. */
    private static Map<UUID, Integer> practiceMapping(QuestionSourceAvailabilitySource source, List<PracticeSectionRequest> sections) {
        var stock = new HashMap<UUID, Integer>();
        source.practiceSections().forEach(section -> stock.put(section.subtestId(), section.availableCount()));
        var mapping = new HashMap<UUID, Integer>();
        for (var section : sections) {
            if (mapping.putIfAbsent(section.subtestId(), section.questionCount()) != null) {
                throw invalidPractice("Each subtest can only be mapped once");
            }
            if (section.questionCount() > stock.getOrDefault(section.subtestId(), 0)) {
                throw new BusinessException(409, "PRACTICE_STOCK_CHANGED", "A subtest has fewer approved questions than requested");
            }
        }
        mapping.values().removeIf(count -> count == 0);
        int total = mapping.values().stream().mapToInt(Integer::intValue).sum();
        if (total < 1 || total > MAX_SESSION_QUESTIONS) {
            throw invalidPractice("A practice session needs 1 to " + MAX_SESSION_QUESTIONS + " questions");
        }
        return mapping;
    }

    private void saveMapping(UUID id, Map<UUID, Integer> mapping) {
        jdbc.update("DELETE FROM question_set_practice_section WHERE question_set_id=:id", parameters(id));
        mapping.forEach((subtest, count) -> jdbc.update("""
            INSERT INTO question_set_practice_section(question_set_id, subtest_id, question_count)
            VALUES (:id, :subtest, :count)
            """, parameters(id).addValue("subtest", subtest).addValue("count", count)));
    }

    @Override
    public QuestionSourceStatusChange changePublication(UUID actor, UUID id, boolean published,
            List<PracticeSectionRequest> practiceSections, long expectedRevision) {
        var before = lock(id, expectedRevision);
        if (!published && practiceSections != null) {
            throw invalidPractice("Practice sections can only be sent when publishing");
        }
        if (before.publishedToStudents() == published && practiceSections == null) {
            return new QuestionSourceStatusChange(before, before);
        }
        if (published && !before.status().equals("ACTIVE")) {
            throw new BusinessException(409, "SOURCE_ARCHIVED", "Archived sources cannot be published to students");
        }
        if (published && before.publishedCount() == 0) {
            throw new BusinessException(409, "SOURCE_NOT_APPROVED", "Approve a release before publishing this source to students");
        }
        if (practiceSections != null) {
            var mapping = practiceMapping(before, practiceSections);
            var current = new HashMap<UUID, Integer>();
            before.practiceSections().stream().filter(section -> section.questionCount() > 0)
                    .forEach(section -> current.put(section.subtestId(), section.questionCount()));
            if (before.publishedToStudents() && before.practiceConfigured() && mapping.equals(current)) {
                return new QuestionSourceStatusChange(before, before);
            }
            saveMapping(id, mapping);
        }
        // Trigger menaikkan revision, juga saat hanya jumlah soalnya yang berubah.
        jdbc.update("""
            UPDATE question_set
            SET student_published_at=CASE WHEN :published THEN coalesce(student_published_at, now()) END,
                student_published_by=CASE WHEN :published THEN coalesce(student_published_by, :actor::uuid) END
            WHERE id=:id
            """, parameters(id).addValue("published", published).addValue("actor", actor));
        return new QuestionSourceStatusChange(before, source(id));
    }

    @Override
    public QuestionSourceStatusChange changeStatus(UUID id,String status,long expectedRevision) {
        var before=lock(id,expectedRevision);
        if(before.status().equals(status))return new QuestionSourceStatusChange(before,before);
        jdbc.update("UPDATE question_set SET status=:status WHERE id=:id",parameters(id).addValue("status",status));
        return new QuestionSourceStatusChange(before,source(id));
    }
}
