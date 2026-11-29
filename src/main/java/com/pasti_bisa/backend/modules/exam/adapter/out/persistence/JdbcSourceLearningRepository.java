package com.pasti_bisa.backend.modules.exam.adapter.out.persistence;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.exam.application.SourceLearningRepository;
import com.pasti_bisa.backend.modules.exam.application.dto.SourceLearningDtos.*;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.Blueprint;
import com.pasti_bisa.backend.shared.web.*;

@Repository
public class JdbcSourceLearningRepository implements SourceLearningRepository {
    private final NamedParameterJdbcTemplate jdbc;
    private final JsonMapper json;
    private static final String RULES="{\"correctPoints\":1,\"wrongPoints\":0,\"emptyPoints\":0}";
    public JdbcSourceLearningRepository(NamedParameterJdbcTemplate jdbc,JsonMapper json) { this.jdbc=jdbc;this.json=json; }
    private static void mode(String mode) {
        if(!List.of("TRYOUT","PRACTICE").contains(mode==null?"":mode))
            throw new BusinessException(400,"INVALID_MODE","Use TRYOUT or PRACTICE");
    }
    // A source with no reviewed, published questions is not student content.
    private static final String SOURCES="""
        WITH sources AS (
          SELECT qs.id,qs.title,qs.source_year,qs.exam_type_id,qs.usage_scope,qs.created_at,
                 c.code AS category,e.name AS exam_type,count(p.question_id) AS question_count
          FROM question_set qs JOIN exam_type e ON e.id=qs.exam_type_id AND e.active
          JOIN exam_category c ON c.id=e.category_id AND c.active
          JOIN question_set_item i ON i.question_set_id=qs.id
          JOIN published_question_pool p ON p.question_id=i.question_id
          WHERE qs.status='ACTIVE' AND (qs.usage_scope='BOTH' OR qs.usage_scope=:mode)
            AND question_usage_allowed(p.question_id,:mode)
          GROUP BY qs.id,c.code,e.name
        )
        """;
    private static SourceCard card(java.sql.ResultSet r)throws java.sql.SQLException {
        return new SourceCard(r.getObject("id",UUID.class),r.getString("title"),r.getInt("source_year"),
                r.getString("category"),r.getObject("exam_type_id",UUID.class),r.getString("exam_type"),
                r.getString("usage_scope"),r.getLong("question_count"));
    }
    @Override @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public PageResponse<SourceCard> sources(SourceQuery q) {
        mode(q.mode());
        var p=new MapSqlParameterSource("mode",q.mode()).addValue("category",q.category()).addValue("type",q.examTypeId())
                .addValue("year",q.sourceYear()).addValue("search",q.search()).addValue("offset",q.offset()).addValue("limit",q.limit());
        String filter="""
            FROM sources WHERE (:category::text IS NULL OR upper(category)=upper(:category))
              AND (:type::uuid IS NULL OR exam_type_id=:type) AND (:year::int IS NULL OR source_year=:year)
              AND (:search::text IS NULL OR position(lower(:search) IN lower(title))>0)
            """;
        return new PageResponse<>(jdbc.query(SOURCES+"SELECT * "+filter+" ORDER BY created_at DESC,id LIMIT :limit OFFSET :offset",p,(r,n)->card(r)),
                jdbc.queryForObject(SOURCES+"SELECT count(*) "+filter,p,Long.class),q.offset(),q.limit());
    }
    @Override @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public SourceDetail detail(UUID id,String mode) {
        mode(mode);
        var p=new MapSqlParameterSource("id",id).addValue("mode",mode);
        var source=jdbc.queryForObject(SOURCES+"SELECT * FROM sources WHERE id=:id",p,(r,n)->card(r));
        var sections=jdbc.query("""
            SELECT s.id,s.code,s.name,count(*) AS question_count FROM question_set_item i
            JOIN published_question_pool pool ON pool.question_id=i.question_id
            JOIN subtest s ON s.id=pool.subtest_id
            WHERE i.question_set_id=:id AND question_usage_allowed(pool.question_id,:mode)
            GROUP BY s.id ORDER BY coalesce((SELECT ws.position FROM workbook_template_sheet ws
              JOIN workbook_template_version wv ON wv.id=ws.version_id AND wv.status='PUBLISHED'
              JOIN workbook_template wt ON wt.id=wv.template_id AND wt.exam_type_id=s.exam_type_id
              WHERE ws.subtest_id=s.id ORDER BY wv.version DESC,wt.id LIMIT 1),2147483647),s.code,s.id
            """,p,(r,n)->new SourceSection(r.getObject("id",UUID.class),r.getString("code"),r.getString("name"),r.getInt("question_count")));
        return new SourceDetail(source,mode,120,(int)Math.min(50,source.questionCount()),sections);
    }
    @Override @Transactional(propagation=org.springframework.transaction.annotation.Propagation.MANDATORY)
    public Blueprint blueprint(UUID id,StartSourceRequest request) {
        mode(request.mode());
        // Match the lock used by publication/withdrawal so count and selection see one pool.
        jdbc.queryForObject("SELECT pg_advisory_xact_lock_shared(149243)",new MapSqlParameterSource(),Object.class);
        jdbc.queryForObject("SELECT id FROM question_set WHERE id=:id AND status='ACTIVE' FOR SHARE",new MapSqlParameterSource("id",id),UUID.class);
        var detail=detail(id,request.mode());
        var sections=detail.sections();
        if(request.subtestId()!=null)sections=sections.stream().filter(s->s.subtestId().equals(request.subtestId())).toList();
        if(sections.isEmpty())throw new BusinessException(409,"POOL_NOT_READY","No published questions match the selected source and subtest");
        int available=sections.stream().mapToInt(SourceSection::questionCount).sum();
        int count="PRACTICE".equals(request.mode())?(request.questionCount()==null?Math.min(10,available):request.questionCount()):available;
        if(count<1||count>available)throw new BusinessException(409,"POOL_NOT_READY","Not enough published questions in the selected source");
        var sectionCounts="PRACTICE".equals(request.mode())?practiceSectionCounts(sections,count):Map.<UUID,Integer>of();
        UUID blueprint=UUID.randomUUID(),version=UUID.randomUUID();
        var p=new MapSqlParameterSource("id",blueprint).addValue("version",version).addValue("source",id)
                .addValue("type",detail.source().examTypeId()).addValue("mode",request.mode())
                .addValue("code","source-session:"+blueprint).addValue("title",detail.source().title()).addValue("duration",count*120);
        jdbc.update("""
            INSERT INTO scoring_policy(id,code,version,method,rules,aggregation,scale,rounding,code_hash,status)
            VALUES(gen_random_uuid(),'SOURCE_BINARY',1,'BINARY',:rules::jsonb,'SUM',100,'HALF_UP','source-binary-v1','ACTIVE')
            ON CONFLICT(code,version) DO NOTHING
            """,p.addValue("rules",RULES));
        var policies=jdbc.query("""
            SELECT id FROM scoring_policy WHERE code='SOURCE_BINARY' AND version=1 AND status='ACTIVE'
              AND method='BINARY' AND rules=:rules::jsonb AND scale=100 AND aggregation='SUM' AND rounding='HALF_UP'
            """,p,(r,n)->r.getObject("id",UUID.class));
        if(policies.isEmpty())throw new BusinessException(409,"UNSUPPORTED_SCORING_POLICY","The source scoring policy is unavailable or has incompatible rules");
        UUID policy=policies.getFirst();
        p.addValue("policy",policy);
        jdbc.update("INSERT INTO blueprint(id,exam_type_id,code,title,mode,source_question_set_id) VALUES(:id,:type,:code,:title,:mode,:source)",p);
        jdbc.update("""
            INSERT INTO blueprint_version(id,blueprint_id,version,duration_seconds,scoring_policy,scoring_policy_id)
            VALUES(:version,:id,1,:duration,'{}',:policy)
            """,p);
        int position=1;
        for(var section:sections) {
            int sectionCount="PRACTICE".equals(request.mode())?sectionCounts.getOrDefault(section.subtestId(),0):section.questionCount();
            if(sectionCount==0)continue;
            p.addValue("section",UUID.randomUUID()).addValue("subtest",section.subtestId()).addValue("position",position++)
                    .addValue("count",sectionCount);
            jdbc.update("""
                INSERT INTO blueprint_section(id,blueprint_version_id,subtest_id,position,item_count,filters)
                VALUES(:section,:version,:subtest,:position,:count,jsonb_build_object('repeatPolicy',:repeat::text))
                """,p.addValue("repeat","TRYOUT".equals(request.mode())?"UNSEEN_TODAY":"RECYCLE_OLDEST"));
            jdbc.update("INSERT INTO blueprint_section_source(section_id,question_set_id) VALUES(:section,:source)",p);
        }
        jdbc.update("UPDATE blueprint_version SET status='ACTIVE' WHERE id=:version",p);
        jdbc.update("UPDATE blueprint SET status='ACTIVE',active_version_id=:version WHERE id=:id",p);
        return new Blueprint(version,blueprint,detail.source().examTypeId(),count*120,policy,"BINARY",BigDecimal.valueOf(100),json.readTree(RULES),"SOURCE_BINARY",1);
    }

    static Map<UUID,Integer> practiceSectionCounts(List<SourceSection> sections,int count) {
        var allocated=new LinkedHashMap<UUID,Integer>();
        sections.forEach(section->allocated.put(section.subtestId(),0));
        int remaining=count;
        while(remaining>0) {
            boolean assigned=false;
            for(var section:sections) {
                int current=allocated.get(section.subtestId());
                if(current<section.questionCount()) {
                    allocated.put(section.subtestId(),current+1);
                    remaining--;
                    assigned=true;
                    if(remaining==0)break;
                }
            }
            if(!assigned)break;
        }
        return allocated;
    }
}
