package com.pasti_bisa.backend.modules.exam.adapter.out.persistence;

import com.pasti_bisa.backend.modules.exam.application.ExamFormSetRepository;
import com.pasti_bisa.backend.modules.exam.application.ExamService;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamFormSetDtos.FormItem;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamFormSetDtos.FormSetResponse;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamFormSetDtos.GenerateFormSetRequest;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamFormSetDtos.GeneratedForm;
import com.pasti_bisa.backend.shared.web.BusinessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Repository
public class JdbcExamFormSetRepository implements ExamFormSetRepository {
    private final NamedParameterJdbcTemplate jdbc;
    private final JsonMapper json;

    public JdbcExamFormSetRepository(NamedParameterJdbcTemplate jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    private static MapSqlParameterSource p(String key, Object value) {
        return new MapSqlParameterSource(key, value);
    }

    private static void require(boolean condition, String code, String message) {
        if (!condition) throw new BusinessException(409, code, message);
    }

    @Override
    public FormSetResponse generate(UUID actor, UUID blueprintId, UUID versionId, GenerateFormSetRequest request) {
        jdbc.queryForObject("SELECT pg_advisory_xact_lock(hashtextextended(:key,149251))",
                p("key", versionId + ":" + request.generationSeed()), Object.class);
        var blueprint = jdbc.query("""
                SELECT v.id,v.duration_seconds,v.scoring_policy_id,p.method
                FROM blueprint_version v JOIN blueprint b ON b.id=v.blueprint_id
                JOIN scoring_policy p ON p.id=v.scoring_policy_id
                WHERE b.id=:blueprint AND v.id=:version AND b.mode='TRYOUT'
                  AND b.status IN ('ACTIVE','PUBLISHED') AND v.status IN ('ACTIVE','PUBLISHED')
                  AND p.status='ACTIVE'
                FOR SHARE OF v,b,p
                """, p("blueprint", blueprintId).addValue("version", versionId), (r, n) ->
                new BlueprintRow(r.getInt("duration_seconds"), r.getObject("scoring_policy_id", UUID.class), r.getString("method")));
        require(!blueprint.isEmpty(), "BLUEPRINT_NOT_GENERATABLE", "Use an active tryout blueprint version with an active scoring policy");
        var existing = jdbc.query("SELECT id FROM exam_form_set WHERE blueprint_version_id=:version AND generation_seed=:seed",
                p("version", versionId).addValue("seed", request.generationSeed()), (r, n) -> r.getObject(1, UUID.class));
        if (!existing.isEmpty()) return get(existing.getFirst());

        var sections = jdbc.query("""
                SELECT s.id,s.position,s.subtest_id,s.item_count,s.filters,
                  ARRAY(SELECT question_set_id FROM blueprint_section_source WHERE section_id=s.id ORDER BY question_set_id) AS source_ids
                FROM blueprint_section s WHERE s.blueprint_version_id=:id ORDER BY s.position
                """, p("id", versionId), (r, n) -> new SectionRow(r.getObject("id", UUID.class), r.getInt("position"),
                r.getObject("subtest_id", UUID.class), r.getInt("item_count"), json.readTree(r.getString("filters")),
                java.util.Arrays.stream((Object[]) r.getArray("source_ids").getArray()).map(UUID.class::cast).toList()));
        require(!sections.isEmpty(), "FORM_SET_NOT_READY", "Blueprint version has no sections");

        var candidates = new LinkedHashMap<SectionRow, List<Candidate>>();
        for (var section : sections) {
            var rows = candidates(section, blueprint.getFirst().method());
            require(rows.size() >= section.count(), "FORM_SET_NOT_READY", "A blueprint section has insufficient approved questions");
            candidates.put(section, rows);
        }

        int variants = request.variantCount();
        var selected = new ArrayList<List<Selected>>();
        Map<UUID, Map<Bucket, Integer>> signatureBuckets = null;
        for (int variant = 1; variant <= variants; variant++) {
            var formItems = new ArrayList<Selected>();
            var seen = new HashSet<UUID>();
            for (var entry : candidates.entrySet()) {
                var section = entry.getKey();
                var pool = entry.getValue();
                Map<Bucket, Integer> requirements;
                if (variant == 1) {
                    var first = firstSelection(section, pool, request.generationSeed());
                    requirements = bucketCounts(first);
                    if (signatureBuckets == null) signatureBuckets = new LinkedHashMap<>();
                    signatureBuckets.put(section.id(), requirements);
                    append(formItems, first, seen);
                } else {
                    requirements = Objects.requireNonNull(signatureBuckets).get(section.id());
                    append(formItems, variantSelection(section, pool, requirements, variant, request.generationSeed()), seen);
                }
            }
            selected.add(formItems);
        }
        if ("BALANCED_VARIANTS".equals(request.deliveryMode())) {
            long distinct = selected.stream().map(items -> items.stream().map(i -> i.candidate().versionId()).sorted().toList()).distinct().count();
            require(distinct > 1, "VARIANTS_NOT_DISTINCT", "Approved question stock cannot produce different balanced forms");
        }

        String canonical = canonicalSignature(blueprint.getFirst(), sections, Objects.requireNonNull(signatureBuckets));
        String signature = ExamService.hash(canonical);
        UUID setId = UUID.randomUUID();
        var base = p("id", setId).addValue("version", versionId).addValue("mode", request.deliveryMode())
                .addValue("count", variants).addValue("signature", signature).addValue("seed", request.generationSeed())
                .addValue("actor", actor);
        jdbc.update("""
                INSERT INTO exam_form_set(id,blueprint_version_id,delivery_mode,variant_count,composition_signature,generation_seed,status,created_by)
                VALUES(:id,:version,:mode,:count,:signature,:seed,'DRAFT',:actor)
                """, base);
        for (int index = 0; index < selected.size(); index++) {
            UUID formId = UUID.randomUUID();
            String label = "FS-" + setId.toString().substring(0, 8) + "-V" + (index + 1);
            jdbc.update("""
                    INSERT INTO exam_form(id,blueprint_version_id,label,status,form_set_id,variant_number,composition_signature)
                    VALUES(:id,:version,:label,'DRAFT',:set,:variant,:signature)
                    """, p("id", formId).addValue("version", versionId).addValue("label", label).addValue("set", setId)
                    .addValue("variant", index + 1).addValue("signature", signature));
            int position = 1;
            for (var item : selected.get(index)) {
                jdbc.update("""
                        INSERT INTO exam_form_item(form_id,question_version_id,section_id,position,option_order)
                        SELECT :form,:version,:section,:position,coalesce((
                          SELECT jsonb_agg(o.option_code ORDER BY
                            CASE WHEN v.shuffle_allowed THEN md5(:seed||':'||:form::text||':'||o.option_code) END,
                            CASE WHEN NOT v.shuffle_allowed THEN o.original_position END)
                          FROM question_option o WHERE o.question_version_id=v.id
                        ),'[]'::jsonb)
                        FROM question_version v WHERE v.id=:version
                        """, p("form", formId).addValue("version", item.candidate().versionId())
                        .addValue("section", item.sectionId()).addValue("position", position++).addValue("seed", request.generationSeed()));
            }
            jdbc.update("UPDATE exam_form SET status='PUBLISHED' WHERE id=:id", p("id", formId));
        }
        jdbc.update("UPDATE exam_form_set SET status='PUBLISHED',published_at=now() WHERE id=:id", p("id", setId));
        jdbc.update("""
                INSERT INTO audit_event(id,actor_id,action,entity_type,entity_id,reason,request_id,after_redacted)
                VALUES(gen_random_uuid(),:actor,'EXAM_FORM_SET_GENERATED','EXAM_FORM_SET',:id,:reason,:request,
                  jsonb_build_object('deliveryMode',:mode,'variantCount',:count,'compositionSignature',:signature))
                """, base.addValue("reason", request.reason()).addValue("request", org.slf4j.MDC.get("requestId")));
        return get(setId);
    }

    private List<Candidate> candidates(SectionRow section, String scoringMethod) {
        UUID topic = section.filters().hasNonNull("topicId") ? UUID.fromString(section.filters().get("topicId").asString()) : null;
        Integer year = section.filters().hasNonNull("sourceYear") ? section.filters().get("sourceYear").asInt() : null;
        return jdbc.query("""
                SELECT DISTINCT ON (p.question_id) p.question_id,p.version_id,p.difficulty,p.answer_type
                FROM distributable_question_pool p
                WHERE p.subtest_id=:subtest AND question_usage_allowed(p.question_id,'TRYOUT')
                  AND (:topic::uuid IS NULL OR p.topic_id=:topic)
                  AND (:year::int IS NULL OR p.source_year=:year)
                  AND (cardinality(:sources::uuid[])=0 OR p.question_set_id=ANY(:sources::uuid[]))
                  AND (:method<>'OPTION_WEIGHT' OR p.weighted_ready)
                ORDER BY p.question_id,p.question_version DESC,p.release_id
                """, p("subtest", section.subtestId()).addValue("topic", topic).addValue("year", year)
                .addValue("sources", section.sourceIds().toArray(UUID[]::new)).addValue("method", scoringMethod),
                (r, n) -> new Candidate(r.getObject("question_id", UUID.class), r.getObject("version_id", UUID.class),
                        r.getString("difficulty"), normalizedType(r.getString("answer_type"))));
    }

    private List<Selected> firstSelection(SectionRow section, List<Candidate> pool, String seed) {
        var ordered = pool.stream().sorted(Comparator.comparing(c -> orderKey(seed, section.id(), c.versionId()))).toList();
        var quotas = difficultyQuotas(section.filters());
        var result = new ArrayList<Selected>();
        if (quotas.isEmpty()) {
            ordered.stream().limit(section.count()).forEach(c -> result.add(new Selected(section.id(), c)));
        } else {
            for (var quota : quotas.entrySet()) {
                var matches = ordered.stream().filter(c -> Objects.equals(c.difficulty(), quota.getKey())).limit(quota.getValue()).toList();
                require(matches.size() == quota.getValue(), "FORM_SET_NOT_READY", "Difficulty quota cannot be satisfied from approved releases");
                matches.forEach(c -> result.add(new Selected(section.id(), c)));
            }
        }
        require(result.size() == section.count(), "FORM_SET_NOT_READY", "Section selection does not match its configured question count");
        return result;
    }

    private List<Selected> variantSelection(SectionRow section, List<Candidate> pool, Map<Bucket, Integer> requirements,
            int variant, String seed) {
        var result = new ArrayList<Selected>();
        for (var requirement : requirements.entrySet()) {
            var bucket = pool.stream().filter(c -> bucket(c).equals(requirement.getKey()))
                    .sorted(Comparator.comparing(c -> orderKey(seed, section.id(), c.versionId()))).toList();
            int needed = requirement.getValue();
            require(bucket.size() >= needed, "FORM_SET_NOT_READY", "Variant composition bucket has insufficient approved questions");
            int start = Math.floorMod((variant - 1) * needed, bucket.size());
            for (int i = 0; i < needed; i++) result.add(new Selected(section.id(), bucket.get((start + i) % bucket.size())));
        }
        return result;
    }

    private static void append(List<Selected> target, List<Selected> selected, HashSet<UUID> seen) {
        for (var item : selected) {
            require(seen.add(item.candidate().questionId()), "OVERLAPPING_SECTIONS", "Generated form repeats a question");
            target.add(item);
        }
    }

    private static Map<String, Integer> difficultyQuotas(JsonNode filters) {
        var result = new LinkedHashMap<String, Integer>();
        if (filters.has("difficultyQuotas")) for (var quota : filters.get("difficultyQuotas")) {
            result.put(quota.get("difficulty").asString(), quota.get("count").asInt());
        }
        return result;
    }

    private static Map<Bucket, Integer> bucketCounts(List<Selected> items) {
        var result = new LinkedHashMap<Bucket, Integer>();
        items.stream().map(Selected::candidate).map(JdbcExamFormSetRepository::bucket)
                .sorted(Comparator.comparing(Bucket::difficulty).thenComparing(Bucket::answerType))
                .forEach(bucket -> result.merge(bucket, 1, Integer::sum));
        return result;
    }

    private static Bucket bucket(Candidate candidate) {
        return new Bucket(candidate.difficulty() == null ? "UNSPECIFIED" : candidate.difficulty(), candidate.answerType());
    }

    private static String normalizedType(String value) {
        return "MULTIPLE_CHOICE".equals(value) ? "MULTIPLE_CHOICE_EXACT" : value;
    }

    private static String orderKey(String seed, UUID section, UUID version) {
        return ExamService.hash(seed + ":" + section + ":" + version);
    }

    private static String canonicalSignature(BlueprintRow blueprint, List<SectionRow> sections,
            Map<UUID, Map<Bucket, Integer>> buckets) {
        var value = new StringBuilder().append(blueprint.duration()).append('|').append(blueprint.policyId());
        for (var section : sections) {
            value.append('|').append(section.position()).append(':').append(section.subtestId()).append(':').append(section.count());
            buckets.get(section.id()).forEach((bucket, count) -> value.append(':').append(bucket.difficulty())
                    .append('/').append(bucket.answerType()).append('=').append(count));
        }
        return value.toString();
    }

    @Override
    public FormSetResponse get(UUID id) {
        var forms = jdbc.query("""
                SELECT id,variant_number,label,status,composition_signature FROM exam_form
                WHERE form_set_id=:id ORDER BY variant_number
                """, p("id", id), (r, n) -> {
            UUID formId = r.getObject("id", UUID.class);
            var items = jdbc.query("""
                    SELECT i.position,i.section_id,q.id AS question_id,i.question_version_id,v.difficulty,v.answer_type
                    FROM exam_form_item i JOIN question_version v ON v.id=i.question_version_id
                    JOIN question q ON q.id=v.question_id WHERE i.form_id=:id ORDER BY i.position
                    """, p("id", formId), (ri, ni) -> new FormItem(ri.getInt("position"), ri.getObject("section_id", UUID.class),
                    ri.getObject("question_id", UUID.class), ri.getObject("question_version_id", UUID.class),
                    ri.getString("difficulty"), normalizedType(ri.getString("answer_type"))));
            return new GeneratedForm(formId, r.getInt("variant_number"), r.getString("label"), r.getString("status"),
                    r.getString("composition_signature"), items);
        });
        return jdbc.queryForObject("""
                SELECT s.*,v.blueprint_id FROM exam_form_set s JOIN blueprint_version v ON v.id=s.blueprint_version_id
                WHERE s.id=:id
                """, p("id", id), (r, n) -> new FormSetResponse(id, r.getObject("blueprint_id", UUID.class),
                r.getObject("blueprint_version_id", UUID.class), r.getString("delivery_mode"), r.getInt("variant_count"),
                r.getString("composition_signature"), r.getString("generation_seed"), r.getString("status"),
                r.getObject("created_by", UUID.class), r.getObject("created_at", OffsetDateTime.class).toInstant(),
                r.getObject("published_at", OffsetDateTime.class) == null ? null : r.getObject("published_at", OffsetDateTime.class).toInstant(), forms));
    }

    @Override
    public List<FormSetResponse> list(UUID blueprintVersionId) {
        return jdbc.query("SELECT id FROM exam_form_set WHERE blueprint_version_id=:id ORDER BY created_at DESC,id DESC",
                p("id", blueprintVersionId), (r, n) -> r.getObject(1, UUID.class)).stream().map(this::get).toList();
    }

    private record BlueprintRow(int duration, UUID policyId, String method) {}
    private record SectionRow(UUID id, int position, UUID subtestId, int count, JsonNode filters, List<UUID> sourceIds) {}
    private record Candidate(UUID questionId, UUID versionId, String difficulty, String answerType) {}
    private record Selected(UUID sectionId, Candidate candidate) {}
    private record Bucket(String difficulty, String answerType) {}
}

