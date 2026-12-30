package com.pasti_bisa.backend.modules.exam.adapter.out.persistence;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.exam.application.InitialAssessmentRepository;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.*;
import com.pasti_bisa.backend.modules.exam.application.dto.InitialAssessmentDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;
import com.pasti_bisa.backend.shared.web.PageResponse;

@Repository
public class JdbcInitialAssessmentRepository implements InitialAssessmentRepository {
    private final NamedParameterJdbcTemplate jdbc; private final JsonMapper json;
    public JdbcInitialAssessmentRepository(NamedParameterJdbcTemplate jdbc,JsonMapper json){this.jdbc=jdbc;this.json=json;}
    private MapSqlParameterSource p(String name,Object value){return new MapSqlParameterSource(name,value);}
    private void require(boolean value,String code,String message){if(!value)throw new BusinessException(409,code,message);}

    @Override public AssessmentVersion create(UUID actor,AssessmentAdminRequest body){
        require(new HashSet<>(body.questionVersionIds()).size()==12,"ASSESSMENT_QUESTIONS_INVALID","Assessment requires 12 distinct questions");
        var params=p("ids",body.questionVersionIds());
        var rows=jdbc.query("""
            SELECT v.id AS version_id,q.id AS question_id,q.subtest_id,s.name AS subtest_name,s.exam_type_id
            FROM approved_question_pool pool JOIN question_version v ON v.id=pool.version_id
            JOIN question q ON q.id=v.question_id JOIN subtest s ON s.id=q.subtest_id
            WHERE v.id IN (:ids)
            ORDER BY subtest_template_position(s.id),s.code,s.id
            """,params,(r,n)->new QuestionRow(r.getObject("version_id",UUID.class),r.getObject("question_id",UUID.class),
                r.getObject("subtest_id",UUID.class),r.getString("subtest_name"),r.getObject("exam_type_id",UUID.class)));
        require(rows.size()==12,"ASSESSMENT_QUESTIONS_INVALID","All assessment questions must be published and active");
        require(rows.stream().map(QuestionRow::examTypeId).distinct().count()==1,"ASSESSMENT_SCOPE_INVALID","Assessment questions must use one exam type");
        UUID examTypeId=rows.getFirst().examTypeId();
        require(body.examTypeId()==null||body.examTypeId().equals(examTypeId),"ASSESSMENT_SCOPE_INVALID","Selected questions must match the requested exam type");
        require(Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM scoring_policy WHERE id=:id AND status='ACTIVE' AND aggregation='SUM' AND rounding='HALF_UP')",p("id",body.scoringPolicyId()),Boolean.class)),
            "ASSESSMENT_POLICY_INVALID","Assessment scoring policy must be active and supported");
        var type=jdbc.queryForObject("SELECT c.code||'_'||e.code AS track_code,e.code,e.name FROM exam_type e JOIN exam_category c ON c.id=e.category_id WHERE e.id=:id AND e.active",p("id",examTypeId),(r,n)->new String[]{r.getString("track_code"),r.getString("code"),r.getString("name")});
        jdbc.update("""
            INSERT INTO initial_assessment_track(id,exam_type_id,code,title)
            VALUES(gen_random_uuid(),:type,:code,:title)
            ON CONFLICT(exam_type_id) DO UPDATE SET active=true
            """,p("type",examTypeId).addValue("code",type[0]).addValue("title",type[2]+" Initial Assessment"));
        UUID track=jdbc.queryForObject("SELECT id FROM initial_assessment_track WHERE exam_type_id=:id FOR UPDATE",p("id",examTypeId),UUID.class);
        int version=jdbc.queryForObject("SELECT coalesce(max(version),0)+1 FROM initial_assessment_version WHERE track_id=:id",p("id",track),Integer.class);
        UUID assessmentId=UUID.randomUUID(),blueprintId=UUID.randomUUID(),blueprintVersionId=UUID.randomUUID();
        var base=p("assessment",assessmentId).addValue("blueprint",blueprintId).addValue("blueprintVersion",blueprintVersionId)
            .addValue("version",version).addValue("type",examTypeId).addValue("track",track).addValue("title",body.title().trim())
            .addValue("duration",body.durationSeconds()).addValue("policy",body.scoringPolicyId()).addValue("actor",actor);
        jdbc.update("INSERT INTO blueprint(id,exam_type_id,code,title,mode,status) VALUES(:blueprint,:type,:code,:title,'ASSESSMENT','DRAFT')",
            base.addValue("code","INITIAL_ASSESSMENT_"+type[0]+"_"+version));
        jdbc.update("INSERT INTO blueprint_version(id,blueprint_id,version,duration_seconds,scoring_policy,scoring_policy_id,status) VALUES(:blueprintVersion,:blueprint,1,:duration,'{}',:policy,'DRAFT')",base);
        jdbc.update("""
            INSERT INTO initial_assessment_version(
                id,track_id,version,title,duration_seconds,scoring_policy_id,blueprint_id,blueprint_version_id,status,created_by
            ) VALUES(
                :assessment,:track,:version,:title,:duration,:policy,:blueprint,:blueprintVersion,'DRAFT',:actor
            )
            """,base);
        var sectionBySubtest=new LinkedHashMap<UUID,UUID>();int sectionPosition=1;
        for(QuestionRow row:rows)if(!sectionBySubtest.containsKey(row.subtestId())){
            UUID section=UUID.randomUUID();sectionBySubtest.put(row.subtestId(),section);
            long count=rows.stream().filter(q->q.subtestId().equals(row.subtestId())).count();
            jdbc.update("INSERT INTO blueprint_section(id,blueprint_version_id,subtest_id,position,item_count,filters) VALUES(:id,:version,:subtest,:position,:count,'{}')",
                p("id",section).addValue("version",blueprintVersionId).addValue("subtest",row.subtestId()).addValue("position",sectionPosition++).addValue("count",count));
        }
        // Soal satu subtes dikumpulkan berurutan; di dalam subtes, urutan pilihan admin dipertahankan.
        var subtestByVersion = new HashMap<UUID, UUID>();
        rows.forEach(row -> subtestByVersion.put(row.versionId(), row.subtestId()));
        var subtestOrder = new ArrayList<>(sectionBySubtest.keySet());
        var ordered = new ArrayList<>(body.questionVersionIds());
        ordered.sort(Comparator.comparingInt(chosen -> subtestOrder.indexOf(subtestByVersion.get(chosen))));
        for(int index=0;index<ordered.size();index++){
            UUID requested=ordered.get(index);QuestionRow row=rows.stream().filter(q->q.versionId().equals(requested)).findFirst().orElseThrow();
            jdbc.update("INSERT INTO initial_assessment_item(assessment_version_id,position,question_id,question_version_id,section_id) VALUES(:assessment,:position,:question,:version,:section)",
                p("assessment",assessmentId).addValue("position",index+1).addValue("question",row.questionId()).addValue("version",row.versionId()).addValue("section",sectionBySubtest.get(row.subtestId())));
        }
        return version(assessmentId);
    }
    private record QuestionRow(UUID versionId,UUID questionId,UUID subtestId,String name,UUID examTypeId) {}

    @Override public AssessmentVersion publish(UUID id,long expectedRevision){
        var current=version(id);require(current.revision()==expectedRevision,"REVISION_CONFLICT","Assessment changed; reload before publishing");
        require(current.questions().size()==12,"ASSESSMENT_QUESTIONS_INVALID","Assessment requires exactly 12 questions");
        var blueprintRefs=jdbc.queryForObject(
            "SELECT blueprint_id,blueprint_version_id FROM initial_assessment_version WHERE id=:id",
            p("id",id),(r,n)->Map.entry(r.getObject("blueprint_id",UUID.class),r.getObject("blueprint_version_id",UUID.class)));
        UUID blueprint=blueprintRefs.getKey(),blueprintVersion=blueprintRefs.getValue();
        UUID track=jdbc.queryForObject("SELECT track_id FROM initial_assessment_version WHERE id=:id",p("id",id),UUID.class);
        jdbc.update("UPDATE initial_assessment_version SET status='ARCHIVED',revision=revision+1 WHERE status='ACTIVE' AND track_id=:track",p("track",track));
        jdbc.update("""
            UPDATE blueprint b SET status='ARCHIVED' FROM initial_assessment_version a
            WHERE a.blueprint_id=b.id AND a.track_id=:track AND a.status='ARCHIVED' AND b.status='ACTIVE'
            """,p("track",track));
        jdbc.update("UPDATE blueprint_version SET status='ACTIVE',effective_at=now() WHERE id=:id",p("id",blueprintVersion));
        jdbc.update("UPDATE blueprint SET status='ACTIVE',active_version_id=:version WHERE id=:id",p("id",blueprint).addValue("version",blueprintVersion));
        jdbc.update("UPDATE initial_assessment_version SET status='ACTIVE',published_at=now(),revision=revision+1 WHERE id=:id",p("id",id));
        return version(id);
    }
    @Override public AssessmentVersion version(UUID id){
        var master=jdbc.queryForObject("""
            SELECT a.*,t.exam_type_id,e.code AS exam_type_code FROM initial_assessment_version a
            JOIN initial_assessment_track t ON t.id=a.track_id JOIN exam_type e ON e.id=t.exam_type_id WHERE a.id=:id
            """,p("id",id),(r,n)->new Object[]{r.getObject("track_id",UUID.class),r.getObject("exam_type_id",UUID.class),r.getString("exam_type_code"),r.getInt("version"),r.getString("title"),r.getInt("duration_seconds"),r.getObject("scoring_policy_id",UUID.class),r.getString("status"),r.getLong("revision"),r.getTimestamp("published_at")});
        var questions=jdbc.query("""
            SELECT i.position,i.question_id,i.question_version_id,q.subtest_id,s.name FROM initial_assessment_item i
            JOIN question q ON q.id=i.question_id JOIN subtest s ON s.id=q.subtest_id
            WHERE i.assessment_version_id=:id ORDER BY i.position
            """,p("id",id),(r,n)->new AssessmentQuestion(r.getObject("question_id",UUID.class),r.getObject("question_version_id",UUID.class),r.getInt("position"),r.getObject("subtest_id",UUID.class),r.getString("name")));
        var published=(java.sql.Timestamp)master[9];return new AssessmentVersion(id,(UUID)master[0],(UUID)master[1],(String)master[2],(int)master[3],(String)master[4],(int)master[5],(UUID)master[6],(String)master[7],(long)master[8],published==null?null:published.toInstant(),questions);
    }
    @Override public List<AssessmentVersion> versions(){return jdbc.query("SELECT id FROM initial_assessment_version ORDER BY version DESC",new MapSqlParameterSource(),(r,n)->r.getObject(1,UUID.class)).stream().map(this::version).toList();}
    @Override public ActiveAssessment active(UUID examTypeId){
        var params=p("type",examTypeId);
        var rows=jdbc.query("""
            SELECT a.id,a.track_id,a.title,a.blueprint_version_id,b.id AS blueprint_id,b.exam_type_id,a.duration_seconds,
              p.id AS policy_id,p.method,p.scale,p.rules,p.code,p.version
            FROM initial_assessment_version a JOIN initial_assessment_track t ON t.id=a.track_id AND t.active
            JOIN blueprint b ON b.id=a.blueprint_id AND b.mode='ASSESSMENT'
            JOIN blueprint_version bv ON bv.id=a.blueprint_version_id JOIN scoring_policy p ON p.id=a.scoring_policy_id
            WHERE a.status='ACTIVE' AND b.status='ACTIVE' AND bv.status='ACTIVE' AND t.exam_type_id=:type
            ORDER BY a.published_at DESC,a.id
            """,params,(r,n)->new ActiveAssessment(r.getObject("id",UUID.class),r.getObject("track_id",UUID.class),new Blueprint(r.getObject("blueprint_version_id",UUID.class),r.getObject("blueprint_id",UUID.class),r.getObject("exam_type_id",UUID.class),r.getInt("duration_seconds"),r.getObject("policy_id",UUID.class),r.getString("method"),r.getBigDecimal("scale"),json.readTree(r.getString("rules")),r.getString("code"),r.getInt("version")),r.getString("title")));
        if(rows.isEmpty())throw new BusinessException(409,"ASSESSMENT_NOT_READY","No active initial assessment exists for this exam type");
        return rows.getFirst();
    }
    @Override public boolean completed(UUID userId,UUID trackId){return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM attempt WHERE user_id=:id AND assessment_track_id=:track AND mode='ASSESSMENT' AND status='COMPLETED')",p("id",userId).addValue("track",trackId),Boolean.class));}
    @Override public List<FixedItem> items(UUID id){return jdbc.query("""
        SELECT i.section_id,i.question_id,i.question_version_id,v.shuffle_allowed,v.answer_type FROM initial_assessment_item i
        JOIN question_version v ON v.id=i.question_version_id JOIN blueprint_section section ON section.id=i.section_id
        WHERE i.assessment_version_id=:id
        ORDER BY subtest_template_position(section.subtest_id),section.position,i.position
        """,p("id",id),(r,n)->new FixedItem(r.getObject("section_id",UUID.class),new PoolItem(r.getObject("question_id",UUID.class),r.getObject("question_version_id",UUID.class),r.getBoolean("shuffle_allowed"),r.getString("answer_type"))));}
    @Override public List<AssessmentSection> sections(UUID id) {
        return jdbc.query("""
            SELECT s.id,s.name,count(*)::int AS question_count
            FROM initial_assessment_item i
            JOIN blueprint_section section ON section.id=i.section_id
            JOIN subtest s ON s.id=section.subtest_id
            WHERE i.assessment_version_id=:id
            GROUP BY s.id,s.name,section.position
            ORDER BY subtest_template_position(s.id),section.position
            """, p("id", id), (r, n) -> new AssessmentSection(r.getObject("id", UUID.class), r.getString("name"),
                r.getInt("question_count")));
    }
    @Override public void attachAttempt(UUID attemptId,UUID assessmentVersionId){jdbc.update("""
        UPDATE attempt a SET initial_assessment_version_id=:assessment,assessment_track_id=v.track_id
        FROM initial_assessment_version v WHERE a.id=:id AND v.id=:assessment
        """,p("id",attemptId).addValue("assessment",assessmentVersionId));}
    @Override public boolean attemptUsesTrack(UUID attemptId,UUID trackId){return Boolean.TRUE.equals(jdbc.queryForObject(
        "SELECT assessment_track_id=:track FROM attempt WHERE id=:id",p("id",attemptId).addValue("track",trackId),Boolean.class));}
    @Override public List<AvailableAssessment> available(String category) {
        return jdbc.query("""
            SELECT e.id,c.code AS category,e.name,a.duration_seconds,
              (SELECT count(*) FROM initial_assessment_item i WHERE i.assessment_version_id=a.id)::int AS question_count
            FROM initial_assessment_version a
            JOIN initial_assessment_track t ON t.id=a.track_id AND t.active
            JOIN blueprint b ON b.id=a.blueprint_id AND b.mode='ASSESSMENT' AND b.status='ACTIVE'
            JOIN blueprint_version bv ON bv.id=a.blueprint_version_id AND bv.status='ACTIVE'
            JOIN exam_type e ON e.id=t.exam_type_id
            JOIN exam_category c ON c.id=e.category_id
            WHERE a.status='ACTIVE' AND (:category::varchar IS NULL OR c.code=:category)
            ORDER BY c.code,e.name,e.id
            """, p("category", category), (r, n) -> new AvailableAssessment(r.getObject("id", UUID.class),
                r.getString("category"), r.getString("name"), r.getInt("question_count"), r.getInt("duration_seconds")));
    }
    @Override public Optional<String> targetCategory(String email) {
        return jdbc.query("SELECT " + StudentTargetSql.CATEGORY + " AS category", p("email", email),
                (r, n) -> Optional.ofNullable(r.getString("category"))).getFirst();
    }
    @Override public Optional<UUID> ongoingExamType(String email) {
        return jdbc.query("""
            SELECT t.exam_type_id FROM attempt a
            JOIN app_user u ON u.id=a.user_id
            JOIN initial_assessment_track t ON t.id=a.assessment_track_id
            WHERE u.email_canonical=:email AND a.mode='ASSESSMENT' AND a.status='IN_PROGRESS'
            ORDER BY a.started_at DESC LIMIT 1
            """, p("email", email), (r, n) -> r.getObject("exam_type_id", UUID.class)).stream().findFirst();
    }
    @Override public AssessmentStatus status(String email,UUID examTypeId,String category){
        var rows=jdbc.query("""
            SELECT a.id,a.status,a.finalized_at,s.total_score,a.assessment_track_id,t.exam_type_id FROM attempt a JOIN app_user u ON u.id=a.user_id
            LEFT JOIN initial_assessment_track t ON t.id=a.assessment_track_id
            LEFT JOIN score_run s ON s.attempt_id=a.id WHERE u.email_canonical=:email AND a.mode='ASSESSMENT'
              AND (:type::uuid IS NULL OR t.exam_type_id=:type)
              AND (:category::varchar IS NULL OR EXISTS(
                SELECT 1 FROM exam_type e JOIN exam_category c ON c.id=e.category_id
                WHERE e.id=t.exam_type_id AND c.code=:category))
            ORDER BY a.started_at DESC,s.computed_at DESC LIMIT 1
            """,p("email",email).addValue("type",examTypeId).addValue("category",category),(r,n)->new Object[]{r.getObject("id",UUID.class),r.getString("status"),r.getTimestamp("finalized_at"),r.getBigDecimal("total_score"),r.getObject("assessment_track_id",UUID.class),r.getObject("exam_type_id",UUID.class)});
        if(rows.isEmpty())return new AssessmentStatus(null,examTypeId,"NOT_STARTED",null,null,null);
        var row=rows.getFirst();String state="COMPLETED".equals(row[1])?"COMPLETED":"IN_PROGRESS";var time=(java.sql.Timestamp)row[2];
        AssessmentResult result=null;if("COMPLETED".equals(state)){
            var sections=jdbc.query("SELECT st.name,ss.accuracy FROM score_section ss JOIN score_run sr ON sr.id=ss.score_run_id JOIN subtest st ON st.id=ss.subtest_id WHERE sr.attempt_id=:id ORDER BY ss.accuracy DESC",p("id",row[0]),(r,n)->Map.entry(r.getString(1),r.getBigDecimal(2)));
            result=new AssessmentResult((BigDecimal)row[3],sections.stream().filter(e->e.getValue().compareTo(BigDecimal.valueOf(70))>=0).map(Map.Entry::getKey).toList(),sections.stream().filter(e->e.getValue().compareTo(BigDecimal.valueOf(70))<0).map(Map.Entry::getKey).toList());
        }
        return new AssessmentStatus((UUID)row[4],(UUID)row[5],state,(UUID)row[0],time==null?null:time.toInstant(),result);
    }
    @Override public PageResponse<AssessmentQuestionCandidate> candidates(AssessmentQuestionQuery q){
        var params=p("search",q.search()).addValue("examType",q.examTypeId()).addValue("subtest",q.subtestId())
            .addValue("offset",q.offset()).addValue("limit",q.limit());
        String from="""
            FROM approved_question_pool pool JOIN question q ON q.id=pool.question_id
            JOIN question_version v ON v.id=pool.version_id
            JOIN subtest s ON s.id=q.subtest_id AND s.active JOIN exam_type e ON e.id=s.exam_type_id AND e.active
            WHERE q.archived_at IS NULL AND (:examType::uuid IS NULL OR e.id=:examType)
              AND (:subtest::uuid IS NULL OR s.id=:subtest)
              AND (:search::varchar IS NULL OR q.code ILIKE '%'||:search||'%' OR coalesce(v.stem->>'text','') ILIKE '%'||:search||'%')
            """;
        var items=jdbc.query("SELECT q.id AS question_id,v.id AS version_id,q.code,v.stem->>'text' AS stem_text,e.id AS exam_type_id,e.name AS exam_type,s.id AS subtest_id,s.name AS subtest,v.difficulty,v.source_year "+from+
            " ORDER BY e.name,s.name,q.code,v.version DESC LIMIT :limit OFFSET :offset",params,(r,n)->new AssessmentQuestionCandidate(r.getObject("question_id",UUID.class),r.getObject("version_id",UUID.class),r.getString("code"),r.getString("stem_text"),r.getObject("exam_type_id",UUID.class),r.getString("exam_type"),r.getObject("subtest_id",UUID.class),r.getString("subtest"),r.getString("difficulty"),r.getObject("source_year",Integer.class)));
        return new PageResponse<>(items,jdbc.queryForObject("SELECT count(*) "+from,params,Long.class),q.offset(),q.limit());
    }
}
