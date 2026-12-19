package com.pasti_bisa.backend.modules.content.adapter.out.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.modules.content.application.QuestionSetReleaseRepository;
import com.pasti_bisa.backend.modules.content.application.dto.QuestionSetReleaseDtos.*;
import com.pasti_bisa.backend.shared.web.*;

@Repository
public class JdbcQuestionSetReleaseRepository implements QuestionSetReleaseRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public JdbcQuestionSetReleaseRepository(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}
    private MapSqlParameterSource p(String name,Object value){return new MapSqlParameterSource(name,value);}
    private static void require(boolean condition,String code,String message){if(!condition)throw new BusinessException(409,code,message);}
    private void audit(UUID actor,String action,UUID id,String reason){
        jdbc.update("INSERT INTO audit_event(id,actor_id,action,entity_type,entity_id,reason,request_id) VALUES(gen_random_uuid(),:actor,:action,'QUESTION_SET_RELEASE',:id,:reason,:request)",
            p("actor",actor).addValue("action",action).addValue("id",id).addValue("reason",reason.trim()).addValue("request",org.slf4j.MDC.get("requestId")));
    }

    private record Source(UUID id,UUID examTypeId,String code,String title,int sourceYear,String status,String usageScope) {}
    private record Candidate(UUID questionId,UUID versionId,UUID subtestId,String subtestName,UUID topicId,
            String sourceItemCode,String difficulty,String answerType) {}
    private record State(UUID id,UUID sourceId,String status,String usageScope,long revision) {}

    private Source source(UUID id,boolean lock){
        String sql="SELECT id,exam_type_id,code,title,source_year,status,usage_scope FROM question_set WHERE id=:id"+(lock?" FOR UPDATE":"");
        return jdbc.queryForObject(sql,p("id",id),(r,n)->new Source(r.getObject("id",UUID.class),r.getObject("exam_type_id",UUID.class),
            r.getString("code"),r.getString("title"),r.getInt("source_year"),r.getString("status"),r.getString("usage_scope")));
    }
    private List<Candidate> candidates(UUID source,List<UUID> selected){
        var params=p("source",source);String selectedClause="";
        if(!selected.isEmpty()){params.addValue("ids",selected);selectedClause=" AND i.question_id IN (:ids)";}
        return jdbc.query("""
            SELECT i.question_id,p.version_id,p.subtest_id,s.name AS subtest_name,p.topic_id,
                   i.source_item_code,p.difficulty,p.answer_type
            FROM question_set_item i
            JOIN published_question_pool p ON p.question_id=i.question_id
            JOIN subtest s ON s.id=p.subtest_id
            WHERE i.question_set_id=:source
            """+selectedClause+" ORDER BY i.subtest_id,i.source_item_code,i.question_id",params,(r,n)->new Candidate(
                r.getObject("question_id",UUID.class),r.getObject("version_id",UUID.class),r.getObject("subtest_id",UUID.class),
                r.getString("subtest_name"),r.getObject("topic_id",UUID.class),r.getString("source_item_code"),
                r.getString("difficulty"),r.getString("answer_type")));
    }
    private ReleasePreview preview(Source source,List<UUID> selected,List<Candidate> candidates){
        int requested=selected.isEmpty()?jdbc.queryForObject("SELECT count(*) FROM question_set_item WHERE question_set_id=:id",p("id",source.id()),Integer.class):selected.size();
        var grouped=new LinkedHashMap<UUID,ReleaseBreakdown>();
        for(var candidate:candidates)grouped.compute(candidate.subtestId(),(id,current)->new ReleaseBreakdown(id,candidate.subtestName(),current==null?1:current.questionCount()+1));
        return new ReleasePreview(source.id(),source.code(),source.title(),source.usageScope(),requested,candidates.size(),requested-candidates.size(),List.copyOf(grouped.values()));
    }
    @Override public ReleasePreview preview(UUID questionSetId,List<UUID> questionIds){
        var source=source(questionSetId,false);require(source.status().equals("ACTIVE"),"SOURCE_ARCHIVED","Archived sources cannot create releases");
        return preview(source,questionIds,candidates(questionSetId,questionIds));
    }
    @Override public ReleaseSummary create(UUID actor,UUID questionSetId,CreateReleaseRequest body){
        jdbc.queryForObject("SELECT pg_advisory_xact_lock_shared(149243)",new MapSqlParameterSource(),Object.class);
        var source=source(questionSetId,true);require(source.status().equals("ACTIVE"),"SOURCE_ARCHIVED","Archived sources cannot create releases");
        var candidates=candidates(questionSetId,body.questionIds());var preview=preview(source,body.questionIds(),candidates);
        require(preview.eligibleCount()>0,"RELEASE_EMPTY","A release requires at least one published, eligible question");
        if(!body.questionIds().isEmpty())require(preview.excludedCount()==0,"RELEASE_SELECTION_INVALID","Every selected question must belong to the source and have an eligible published version");
        int number=jdbc.queryForObject("SELECT coalesce(max(release_number),0)+1 FROM question_set_release WHERE question_set_id=:id",p("id",questionSetId),Integer.class);
        UUID id=UUID.randomUUID();String mode=body.questionIds().isEmpty()?"ALL_PUBLISHED":"EXPLICIT";
        jdbc.update("""
            INSERT INTO question_set_release(id,question_set_id,release_number,status,usage_scope,selection,requested_count,excluded_count,created_by)
            VALUES(:id,:source,:number,'DRAFT',:usage,jsonb_build_object('mode',:mode::text),:requested,:excluded,:actor)
            """,p("id",id).addValue("source",questionSetId).addValue("number",number).addValue("usage",source.usageScope())
                .addValue("mode",mode).addValue("requested",preview.requestedCount()).addValue("excluded",preview.excludedCount()).addValue("actor",actor));
        int position=1;
        for(var item:candidates)jdbc.update("""
            INSERT INTO question_set_release_item(release_id,question_set_id,position,question_id,question_version_id,
                subtest_id,topic_id,source_item_code,difficulty,answer_type)
            VALUES(:release,:source,:position,:question,:version,:subtest,:topic,:code,:difficulty,:answerType)
            """,p("release",id).addValue("source",questionSetId).addValue("position",position++)
                .addValue("question",item.questionId()).addValue("version",item.versionId()).addValue("subtest",item.subtestId())
                .addValue("topic",item.topicId()).addValue("code",item.sourceItemCode()).addValue("difficulty",item.difficulty())
                .addValue("answerType",item.answerType()));
        audit(actor,"QUESTION_SET_RELEASE_CREATED",id,body.reason());return get(id);
    }

    private static Instant instant(ResultSet r,String name)throws SQLException{
        var value=r.getTimestamp(name);return value==null?null:value.toInstant();
    }
    private static final String RELEASE_SELECT="""
        SELECT r.*,qs.exam_type_id,qs.code AS source_code,qs.title AS source_title,qs.source_year,
               (SELECT count(*) FROM question_set_release_item i WHERE i.release_id=r.id) AS item_count
        FROM question_set_release r JOIN question_set qs ON qs.id=r.question_set_id
        """;
    private final RowMapper<ReleaseSummary> releaseMapper=(r,n)->new ReleaseSummary(
        r.getObject("id",UUID.class),r.getObject("question_set_id",UUID.class),r.getObject("exam_type_id",UUID.class),
        r.getString("source_code"),r.getString("source_title"),r.getInt("source_year"),r.getInt("release_number"),
        r.getString("status"),r.getString("usage_scope"),r.getLong("revision"),r.getInt("requested_count"),
        r.getInt("item_count"),r.getInt("excluded_count"),r.getObject("created_by",UUID.class),r.getObject("submitted_by",UUID.class),
        r.getObject("approved_by",UUID.class),r.getObject("rejected_by",UUID.class),r.getObject("superseded_by",UUID.class),
        r.getString("decision_reason"),instant(r,"created_at"),instant(r,"submitted_at"),instant(r,"approved_at"),
        instant(r,"rejected_at"),instant(r,"updated_at"));

    @Override public PageResponse<ReleaseSummary> sourceReleases(UUID questionSetId,ReleaseQuery query){
        source(questionSetId,false);var params=p("source",questionSetId).addValue("status",query.status()).addValue("offset",query.offset()).addValue("limit",query.limit());
        String filter=" WHERE r.question_set_id=:source AND (:status::varchar IS NULL OR r.status=:status)";
        return new PageResponse<>(jdbc.query(RELEASE_SELECT+filter+" ORDER BY r.release_number DESC LIMIT :limit OFFSET :offset",params,releaseMapper),
            jdbc.queryForObject("SELECT count(*) FROM question_set_release r"+filter,params,Long.class),query.offset(),query.limit());
    }
    @Override public PageResponse<ReleaseSummary> reviewQueue(ReleaseQuery query){
        String status=query.status()==null?"SUBMITTED":query.status();var params=p("status",status).addValue("offset",query.offset()).addValue("limit",query.limit());
        String filter=" WHERE r.status=:status";
        return new PageResponse<>(jdbc.query(RELEASE_SELECT+filter+" ORDER BY r.submitted_at NULLS LAST,r.id LIMIT :limit OFFSET :offset",params,releaseMapper),
            jdbc.queryForObject("SELECT count(*) FROM question_set_release r"+filter,params,Long.class),query.offset(),query.limit());
    }
    @Override public ReleaseSummary get(UUID releaseId){return jdbc.queryForObject(RELEASE_SELECT+" WHERE r.id=:id",p("id",releaseId),releaseMapper);}
    @Override public PageResponse<ReleaseItem> items(UUID releaseId,int offset,int limit){
        get(releaseId);var params=p("id",releaseId).addValue("offset",offset).addValue("limit",limit);
        var rows=jdbc.query("""
            SELECT position,question_id,question_version_id,subtest_id,topic_id,source_item_code,difficulty,answer_type
            FROM question_set_release_item WHERE release_id=:id ORDER BY position LIMIT :limit OFFSET :offset
            """,params,(r,n)->new ReleaseItem(r.getInt("position"),r.getObject("question_id",UUID.class),r.getObject("question_version_id",UUID.class),
                r.getObject("subtest_id",UUID.class),r.getObject("topic_id",UUID.class),r.getString("source_item_code"),r.getString("difficulty"),r.getString("answer_type")));
        return new PageResponse<>(rows,jdbc.queryForObject("SELECT count(*) FROM question_set_release_item WHERE release_id=:id",params,Long.class),offset,limit);
    }
    private State lock(UUID id){return jdbc.queryForObject("SELECT id,question_set_id,status,usage_scope,revision FROM question_set_release WHERE id=:id FOR UPDATE",p("id",id),
        (r,n)->new State(r.getObject("id",UUID.class),r.getObject("question_set_id",UUID.class),r.getString("status"),r.getString("usage_scope"),r.getLong("revision")));}
    @Override public ReleaseSummary submit(UUID actor,UUID questionSetId,UUID releaseId,ReleaseDecisionRequest body){
        var state=lock(releaseId);require(state.sourceId().equals(questionSetId),"RELEASE_SOURCE_MISMATCH","Release does not belong to this question source");
        require(state.status().equals("DRAFT"),"RELEASE_NOT_DRAFT","Only draft releases can be submitted");
        require(state.revision()==body.expectedRevision(),"REVISION_CONFLICT","Release changed; reload before submitting");
        require(jdbc.queryForObject("SELECT count(*)>0 FROM question_set_release_item WHERE release_id=:id",p("id",releaseId),Boolean.class),"RELEASE_EMPTY","A release requires at least one item");
        jdbc.update("UPDATE question_set_release SET status='SUBMITTED',revision=revision+1,submitted_by=:actor,submitted_at=now(),decision_reason=:reason WHERE id=:id",
            p("id",releaseId).addValue("actor",actor).addValue("reason",body.reason().trim()));
        audit(actor,"QUESTION_SET_RELEASE_SUBMITTED",releaseId,body.reason());return get(releaseId);
    }
    @Override public ReleaseSummary approve(UUID actor,UUID releaseId,ReleaseDecisionRequest body){
        jdbc.queryForObject("SELECT pg_advisory_xact_lock(149244)",new MapSqlParameterSource(),Object.class);
        var state=lock(releaseId);require(state.status().equals("SUBMITTED"),"RELEASE_NOT_SUBMITTED","Only submitted releases can be approved");
        require(state.revision()==body.expectedRevision(),"REVISION_CONFLICT","Release changed; reload before approving");
        var source=source(state.sourceId(),true);require(source.status().equals("ACTIVE"),"SOURCE_ARCHIVED","Archived sources cannot be approved");
        jdbc.update("""
            UPDATE question_set_release SET status='SUPERSEDED',revision=revision+1,superseded_by=:next,
                decision_reason=:reason WHERE question_set_id=:source AND usage_scope=:usage AND status='APPROVED'
            """,p("next",releaseId).addValue("reason","Superseded by release "+releaseId).addValue("source",state.sourceId()).addValue("usage",state.usageScope()));
        jdbc.update("UPDATE question_set_release SET status='APPROVED',revision=revision+1,approved_by=:actor,approved_at=now(),decision_reason=:reason WHERE id=:id",
            p("id",releaseId).addValue("actor",actor).addValue("reason",body.reason().trim()));
        audit(actor,"QUESTION_SET_RELEASE_APPROVED",releaseId,body.reason());return get(releaseId);
    }
    @Override public ReleaseSummary reject(UUID actor,UUID releaseId,ReleaseDecisionRequest body){
        var state=lock(releaseId);require(state.status().equals("SUBMITTED"),"RELEASE_NOT_SUBMITTED","Only submitted releases can be rejected");
        require(state.revision()==body.expectedRevision(),"REVISION_CONFLICT","Release changed; reload before rejecting");
        jdbc.update("UPDATE question_set_release SET status='REJECTED',revision=revision+1,rejected_by=:actor,rejected_at=now(),decision_reason=:reason WHERE id=:id",
            p("id",releaseId).addValue("actor",actor).addValue("reason",body.reason().trim()));
        audit(actor,"QUESTION_SET_RELEASE_REJECTED",releaseId,body.reason());return get(releaseId);
    }
}
