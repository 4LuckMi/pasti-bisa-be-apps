package com.pasti_bisa.backend.modules.content.adapter.out.persistence;
import java.util.*;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.modules.content.application.*;
import com.pasti_bisa.backend.modules.content.application.dto.StaffRevisionDtos.*;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.WorkbookImport;
import com.pasti_bisa.backend.shared.web.*;
@Repository
public class JdbcStaffRevisionRepository implements StaffRevisionRepository {
    private final NamedParameterJdbcTemplate jdbc;private final WorkbookRepository workbooks;private final QuestionBankRepository bank;private final ContentRepository content;
    public JdbcStaffRevisionRepository(NamedParameterJdbcTemplate jdbc,WorkbookRepository workbooks,QuestionBankRepository bank,ContentRepository content){this.jdbc=jdbc;this.workbooks=workbooks;this.bank=bank;this.content=content;}
    private MapSqlParameterSource p(UUID id){return new MapSqlParameterSource("id",id);}
    private static void check(boolean ok,String code,String message){if(!ok)throw new BusinessException(409,code,message);}
    private void audit(UUID actor,String action,UUID id,String reason){bank.audit(actor,action,id,reason,org.slf4j.MDC.get("requestId"));}
    @Override public com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.QuestionResponse publishReviewed(UUID actor,UUID id,PublishReviewedRequest body){
        jdbc.queryForObject("SELECT pg_advisory_xact_lock(149243)",new MapSqlParameterSource(),Object.class);
        jdbc.queryForObject("SELECT id FROM question WHERE id=:id AND archived_at IS NULL FOR UPDATE",p(id),UUID.class);
        var current=content.question(id);
        long revision=jdbc.queryForObject("SELECT editor_revision FROM question_version WHERE id=:version",new MapSqlParameterSource("version",current.versionId()),Long.class);
        check(current.versionId().equals(body.expectedVersionId())&&revision==body.expectedRevision(),"REVISION_CONFLICT","Question changed after review; reload before publishing");
        // Exact replay does not duplicate the review audit; withdrawal is still enforced by normal publication.
        var result=content.publish(actor,id);
        if(!"PUBLISHED".equals(current.status()))audit(actor,"QUESTION_PUBLISHED_REVIEWED",id,body.reason().trim());
        return result;
    }
    @Override public BulkPublishResponse bulkPublish(UUID actor,BulkPublishRequest body,String key,String requestHash){
        jdbc.queryForObject("SELECT pg_advisory_xact_lock(149243)",new MapSqlParameterSource(),Object.class);
        var requestParams=new MapSqlParameterSource("actor",actor).addValue("key",key);
        var existing=jdbc.query("SELECT id,request_hash FROM staff_bulk_publish_request WHERE actor_id=:actor AND idempotency_key=:key",requestParams,
            (r,n)->new Object[]{r.getObject("id",UUID.class),r.getString("request_hash")});
        if(!existing.isEmpty()){
            UUID operation=(UUID)existing.getFirst()[0];
            check(requestHash.equals(existing.getFirst()[1]),"IDEMPOTENCY_CONFLICT","Idempotency-Key was already used with a different bulk publication request");
            var results=jdbc.query("SELECT question_id FROM staff_bulk_publish_item WHERE request_id=:id ORDER BY position",p(operation),
                (r,n)->content.question(r.getObject("question_id",UUID.class)));
            return new BulkPublishResponse(operation,true,results);
        }
        UUID operation=UUID.randomUUID();
        jdbc.update("INSERT INTO staff_bulk_publish_request(id,actor_id,idempotency_key,request_hash,reason) VALUES(:id,:actor,:key,:hash,:reason)",
            new MapSqlParameterSource("id",operation).addValue("actor",actor).addValue("key",key).addValue("hash",requestHash).addValue("reason",body.reason().trim()));
        var results=new ArrayList<com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.QuestionResponse>();
        for(int position=0;position<body.items().size();position++){
            var item=body.items().get(position);
            var result=publishReviewed(actor,item.questionId(),new PublishReviewedRequest(item.expectedVersionId(),item.expectedRevision(),body.reason()));
            jdbc.update("INSERT INTO staff_bulk_publish_item(request_id,position,question_id,published_version_id) VALUES(:request,:position,:question,:version)",
                new MapSqlParameterSource("request",operation).addValue("position",position).addValue("question",item.questionId()).addValue("version",result.versionId()));
            results.add(result);
        }
        audit(actor,"QUESTIONS_BULK_PUBLISHED",operation,body.reason().trim());
        return new BulkPublishResponse(operation,false,List.copyOf(results));
    }
    @Override public PublicationState publication(UUID id){return jdbc.queryForObject("""
        SELECT q.*, (SELECT v.id FROM question_version v WHERE v.question_id=q.id AND v.status='PUBLISHED' ORDER BY v.version DESC LIMIT 1) AS published_id,
          (SELECT count(DISTINCT b.id) FROM blueprint b JOIN blueprint_version bv ON bv.blueprint_id=b.id
           JOIN blueprint_section s ON s.blueprint_version_id=bv.id WHERE bv.id=b.active_version_id AND s.subtest_id=q.subtest_id
           AND b.status IN ('ACTIVE','PUBLISHED') AND question_usage_allowed(q.id,b.mode)
           AND (s.filters->>'topicId' IS NULL OR q.topic_id=(s.filters->>'topicId')::uuid)
           AND (s.filters->>'sourceYear' IS NULL OR (SELECT source_year FROM question_version WHERE question_id=q.id AND status='PUBLISHED' ORDER BY version DESC LIMIT 1)=(s.filters->>'sourceYear')::int)
           AND (NOT EXISTS(SELECT 1 FROM blueprint_section_source ss WHERE ss.section_id=s.id)
             OR EXISTS(SELECT 1 FROM blueprint_section_source ss JOIN question_set qs ON qs.id=ss.question_set_id AND qs.status='ACTIVE' JOIN question_set_item i ON i.question_set_id=ss.question_set_id WHERE ss.section_id=s.id AND i.question_id=q.id))) AS affected
        FROM question q WHERE q.id=:id
        """,p(id),(r,n)->new PublicationState(id,r.getObject("published_id",UUID.class),r.getObject("archived_at")!=null?"ARCHIVED":r.getObject("withdrawn_at")!=null?"UNPUBLISHED":r.getObject("published_id")!=null?"PUBLISHED":"DRAFT",r.getLong("publication_revision"),r.getString("usage_scope"),r.getLong("affected")));}
    private PublicationState lock(UUID id,PublicationRequest body){
        jdbc.queryForObject("SELECT pg_advisory_xact_lock(149243)",new MapSqlParameterSource(),Object.class);
        jdbc.queryForObject("SELECT id FROM question WHERE id=:id FOR UPDATE",p(id),UUID.class);
        var state=publication(id);
        check(state.revision()==body.expectedRevision()&&Objects.equals(state.publishedVersionId(),body.expectedPublishedVersionId()),"PUBLICATION_STALE","Publication changed; reload the current state");
        check(!state.publicationStatus().equals("ARCHIVED"),"QUESTION_ARCHIVED","Archived questions cannot change publication");return state;
    }
    @Override public PublicationState unpublish(UUID actor,UUID id,PublicationRequest body){
        var current=lock(id,body);check(current.publishedVersionId()!=null,"QUESTION_NOT_PUBLISHED","No published version exists");
        if(current.publicationStatus().equals("UNPUBLISHED"))return current;
        jdbc.update("UPDATE question SET withdrawn_at=now(),publication_revision=publication_revision+1 WHERE id=:id",p(id));
        audit(actor,"QUESTION_UNPUBLISHED",id,body.reason());return publication(id);
    }
    @Override public void prepareRepublish(UUID actor,UUID id,PublicationRequest body){
        var current=lock(id,body);check(current.publicationStatus().equals("UNPUBLISHED"),"QUESTION_NOT_WITHDRAWN","Use normal publish for a new draft");
        jdbc.update("UPDATE question SET withdrawn_at=NULL,publication_revision=publication_revision+1 WHERE id=:id",p(id));
        audit(actor,"QUESTION_REPUBLISHED",id,body.reason());
    }
    private static final String QUEUE="""
        WITH actions AS (
          SELECT 'IMPORT'::text AS item_type,b.id AS resource_id,b.source_title AS title,
            CASE WHEN b.status='FAILED' THEN 'IMPORT_FAILED' WHEN b.invalid_count>0 THEN 'CANDIDATE_INVALID' ELSE 'CANDIDATE_UNSAVED' END AS action_code,
            b.status,b.created_at,b.updated_at FROM import_batch b
            WHERE b.deleted_at IS NULL AND (b.status='FAILED' OR EXISTS(SELECT 1 FROM import_candidate c WHERE c.batch_id=b.id AND c.resolved_question_id IS NULL))
          UNION ALL
          SELECT 'QUESTION',q.id,q.code,'DRAFT_REVIEW','DRAFT',q.created_at,v.created_at FROM question q
          JOIN LATERAL(SELECT status,created_at FROM question_version WHERE question_id=q.id ORDER BY version DESC LIMIT 1) v ON true
          WHERE q.archived_at IS NULL AND v.status='DRAFT'
        )
        """;
    @Override public PageResponse<ActionItem> queue(QueueQuery q){
        var params=new MapSqlParameterSource("action",q.actionCode()).addValue("offset",q.offset()).addValue("limit",q.limit());
        String where=" FROM actions WHERE (:action::text IS NULL OR action_code=:action)";
        var items=jdbc.query(QUEUE+"SELECT *"+where+" ORDER BY updated_at,resource_id,item_type LIMIT :limit OFFSET :offset",params,
            (r,n)->new ActionItem(r.getString("item_type"),r.getObject("resource_id",UUID.class),r.getString("title"),r.getString("action_code"),r.getString("status"),r.getTimestamp("created_at").toInstant(),r.getTimestamp("updated_at").toInstant()));
        return new PageResponse<>(items,jdbc.queryForObject(QUEUE+"SELECT count(*)"+where,params,Long.class),q.offset(),q.limit());
    }
    @Override public WorkbookImport retryWorkbook(UUID actor,UUID id,String reason){ImportBatchGuard.active(jdbc,id,true);
        jdbc.queryForObject("SELECT id FROM import_batch WHERE id=:id AND input_format='XLSX' FOR UPDATE",p(id),UUID.class);
        var current=workbooks.get(id);
        check("FAILED".equals(current.status()),"JOB_NOT_RETRYABLE","Only failed imports can be retried");
        check("WORKBOOK_EXTRACTION_FAILED".equals(current.errorCode()),"UPLOAD_AGAIN_REQUIRED","Invalid or unsupported workbooks must be corrected and uploaded again");
        check(jdbc.queryForObject("SELECT count(*) FROM import_candidate WHERE batch_id=:id",p(id),Long.class)==0,"REVIEW_ALREADY_EXISTS","Existing candidates must not be overwritten");
        bank.retry(actor,id);audit(actor,"WORKBOOK_RETRIED",id,reason);return workbooks.get(id);
    }
    @Override public CandidatePage candidates(UUID id,CandidateQuery q){
        workbooks.get(id);
        var params=p(id).addValue("sheet",q.sheetId()).addValue("validation",q.validationStatus()).addValue("saved",q.saveStatus()).addValue("offset",q.offset()).addValue("limit",q.limit());
        String base=" FROM import_candidate c JOIN import_sheet sheet ON sheet.id=c.sheet_id WHERE c.batch_id=:id AND (:sheet::uuid IS NULL OR c.sheet_id=:sheet)";
        String filtered=base+" AND (:validation::text IS NULL OR (c.validation_errors='[]'::jsonb)=(:validation='VALID')) AND (:saved::text IS NULL OR (c.resolved_question_id IS NOT NULL)=(:saved='SAVED'))";
        var ids=jdbc.query("SELECT c.id"+filtered+" ORDER BY sheet.sheet_index NULLS LAST,sheet.sheet_name,c.source_row,c.id LIMIT :limit OFFSET :offset",params,(r,n)->r.getObject(1,UUID.class));
        var items=ids.isEmpty()?java.util.List.<com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.ExcelCandidate>of():workbooks.candidatesByIds(id,ids);
        var summary=jdbc.queryForObject("SELECT count(*) FILTER(WHERE validation_errors='[]'::jsonb) AS valid,count(*) FILTER(WHERE validation_errors<>'[]'::jsonb) AS invalid,count(*) FILTER(WHERE resolved_question_id IS NOT NULL) AS saved,count(*) FILTER(WHERE resolved_question_id IS NULL) AS unsaved"+base,params,
            (r,n)->new CandidateSummary(r.getLong("valid"),r.getLong("invalid"),r.getLong("saved"),r.getLong("unsaved")));
        return new CandidatePage(items,jdbc.queryForObject("SELECT count(*)"+filtered,params,Long.class),q.offset(),q.limit(),summary);
    }
}
