package com.pasti_bisa.backend.modules.content.adapter.out.persistence;
import java.util.*;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.*;
import com.pasti_bisa.backend.modules.content.application.UploadLifecycleRepository;
import com.pasti_bisa.backend.modules.content.application.dto.UploadLifecycleDtos.*;
import com.pasti_bisa.backend.shared.web.*;
@Repository
public class JdbcUploadLifecycleRepository implements UploadLifecycleRepository {
 private final NamedParameterJdbcTemplate jdbc;
 public JdbcUploadLifecycleRepository(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}
 private MapSqlParameterSource p(String key,Object value){return new MapSqlParameterSource(key,value);}
 private record Actor(UUID id,boolean admin){}
 private Actor actor(String email){return jdbc.queryForObject("SELECT id,EXISTS(SELECT 1 FROM user_role WHERE user_id=u.id AND role_code='PLATFORM_ADMIN') AS admin FROM app_user u WHERE email_canonical=:email AND status='ACTIVE'",p("email",email),(r,n)->new Actor(r.getObject("id",UUID.class),r.getBoolean("admin")));}
 private static final String FROM="""
  FROM import_batch b JOIN stored_file f ON f.id=b.file_id LEFT JOIN app_user u ON u.id=b.uploader_id
  LEFT JOIN job j ON j.dedup_key='import:'||b.id::text
  JOIN staff_upload_summary summary ON summary.batch_id=b.id
  """;
 private static final String SELECT="""
  SELECT b.*,f.original_name,u.display_name,j.status AS job_status,summary.*
  """;
 private UploadHistoryItem row(java.sql.ResultSet r,Actor actor)throws java.sql.SQLException{
  UUID owner=r.getObject("uploader_id",UUID.class);boolean allowed=actor.admin()||actor.id().equals(owner);
  boolean deleted=r.getTimestamp("deleted_at")!=null;
  boolean busy=!List.of("READY","NEEDS_INPUT","FAILED").contains(r.getString("status"))||!List.of("SUCCEEDED","FAILED").contains(Objects.toString(r.getString("job_status"),"MISSING"));
  String block=!allowed?"NOT_UPLOAD_OWNER":deleted?"ALREADY_TRASHED":busy?"IMPORT_BUSY":null;
  String restoreBlock=!allowed?"NOT_UPLOAD_OWNER":!deleted?"NOT_IN_TRASH":busy?"IMPORT_BUSY":null;
  return new UploadHistoryItem(r.getObject("id",UUID.class),r.getString("input_format").equals("PDF")?"PDF":Objects.toString(r.getString("original_name"),"").toLowerCase(Locale.ROOT).endsWith(".xlsm")?"XLSM":"XLSX",r.getString("original_name"),r.getString("source_title"),r.getTimestamp("created_at").toInstant(),new UploadUploader(owner,Objects.toString(r.getString("display_name"),"Akun tidak tersedia")),r.getString("status"),r.getString("job_status"),r.getInt("candidate_count"),r.getInt("valid_count"),r.getInt("invalid_count"),r.getLong("saved_count"),r.getLong("revision"),deleted?r.getTimestamp("deleted_at").toInstant():null,new UploadPermissions(block==null,block,restoreBlock==null,restoreBlock),r.getLong("invalid_unsaved_count"),r.getLong("valid_unsaved_count"),r.getLong("draft_count"),r.getLong("published_count"),r.getLong("pool_eligible_count"),r.getString("snapshot_token"));
 }
 @Override public PageResponse<UploadHistoryItem> history(String email,UploadHistoryQuery q){
  var actor=actor(email);var params=p("deleted",q.trashed()).addValue("format",q.format()).addValue("status",q.status()).addValue("offset",q.offset()).addValue("limit",q.limit())
   .addValue("search",q.search()).addValue("examType",q.examTypeId()).addValue("stage",q.stage());
  String where="""
   WHERE (b.deleted_at IS NOT NULL)=:deleted AND (:format::text IS NULL OR b.input_format=CASE WHEN :format='EXCEL' THEN 'XLSX' ELSE 'PDF' END)
   AND (:status::text IS NULL OR b.status=:status)
   AND (:search::text IS NULL OR position(lower(:search) IN lower(coalesce(b.source_title,'')||' '||coalesce(f.original_name,'')))>0)
   AND (:examType::uuid IS NULL OR EXISTS(SELECT 1 FROM question_set qs WHERE qs.id=b.question_set_id AND qs.exam_type_id=:examType)
     OR EXISTS(SELECT 1 FROM subtest s WHERE s.id=b.subtest_id AND s.exam_type_id=:examType))
   AND (:stage::text IS NULL OR (:stage='CORRECTION' AND summary.invalid_unsaved_count>0)
     OR (:stage='READY' AND summary.valid_unsaved_count>0) OR (:stage='DRAFT' AND summary.draft_count>0)
     OR (:stage='PUBLISHED' AND summary.published_count>0))
   """;
  var items=jdbc.query(SELECT+FROM+where+" ORDER BY COALESCE(b.deleted_at,b.created_at) DESC,b.id DESC LIMIT :limit OFFSET :offset",params,(r,n)->row(r,actor));
  return new PageResponse<>(items,jdbc.queryForObject("SELECT count(*)"+FROM+where,params,Long.class),q.offset(),q.limit());
 }
 @Override public CollectionSummary summary(UUID id){
  ImportBatchGuard.active(jdbc,id,false);
  return jdbc.queryForObject(SELECT+FROM+" WHERE b.id=:id",p("id",id),(r,n)->new CollectionSummary(id,r.getString("original_name"),r.getString("source_title"),
   new UploadUploader(r.getObject("uploader_id",UUID.class),Objects.toString(r.getString("display_name"),"Akun tidak tersedia")),
   r.getTimestamp("created_at").toInstant(),r.getLong("revision"),r.getString("snapshot_token"),r.getLong("invalid_unsaved_count"),
   r.getLong("valid_unsaved_count"),r.getLong("draft_count"),r.getLong("published_count"),r.getLong("pool_eligible_count")));
 }
 @Override public UploadHistoryItem mutate(String email,UUID id,boolean workbook,boolean restore,UploadMutation body){
  var actor=actor(email);var params=p("id",id);
  jdbc.queryForObject("SELECT id FROM import_batch WHERE id=:id AND input_format=:format FOR UPDATE NOWAIT",params.addValue("format",workbook?"XLSX":"PDF"),UUID.class);
  // NOWAIT on both resources prevents deadlocks with worker completion and legacy retry.
  jdbc.query("SELECT id FROM job WHERE dedup_key='import:'||:id::text FOR UPDATE NOWAIT",params,(r,n)->r.getObject(1,UUID.class));
  var current=jdbc.queryForObject(SELECT+FROM+" WHERE b.id=:id",params,(r,n)->row(r,actor));
  if(!actor.admin()&&!actor.id().equals(current.uploader().id()))throw new BusinessException(403,"NOT_UPLOAD_OWNER","Only the uploader or an administrator can change this upload");
  if(current.revision()!=body.expectedRevision())throw new BusinessException(409,"IMPORT_STALE","Upload changed; reload its current revision");
  // Upload deduplication locks this same account row. Serialize restore against re-upload.
  jdbc.queryForObject("SELECT id FROM app_user WHERE id=:owner FOR UPDATE NOWAIT",params.addValue("owner",current.uploader().id()),UUID.class);
  String blocked=restore?current.permissions().restoreBlockedReason():current.permissions().deleteBlockedReason();
  if(blocked!=null)throw new BusinessException(409,blocked,"Upload cannot change trash state: "+blocked);
  if(restore&&Boolean.TRUE.equals(jdbc.queryForObject("""
   SELECT EXISTS(SELECT 1 FROM import_batch old JOIN stored_file ofile ON ofile.id=old.file_id
    JOIN import_batch b ON b.id=:id JOIN stored_file f ON f.id=b.file_id
    WHERE old.id<>b.id AND old.deleted_at IS NULL AND old.uploader_id=b.uploader_id AND ofile.sha256=f.sha256
    AND old.input_format=b.input_format AND old.question_set_id IS NOT DISTINCT FROM b.question_set_id
    AND old.mapping_hash IS NOT DISTINCT FROM b.mapping_hash AND old.subtest_id IS NOT DISTINCT FROM b.subtest_id
    AND old.topic_id IS NOT DISTINCT FROM b.topic_id AND old.usage_scope=b.usage_scope)
   """,params,Boolean.class)))throw new BusinessException(409,"ACTIVE_UPLOAD_EXISTS","The same file has already been uploaded again; keep the active upload");
  jdbc.update(restore?"UPDATE import_batch SET deleted_at=NULL,deleted_by=NULL,delete_reason=NULL,updated_at=now() WHERE id=:id":"UPDATE import_batch SET deleted_at=now(),deleted_by=:actor,delete_reason=:reason,updated_at=now() WHERE id=:id",params.addValue("actor",actor.id()).addValue("reason",body.reason().trim()));
  jdbc.update("INSERT INTO audit_event(id,actor_id,action,entity_type,entity_id,reason,request_id) VALUES(gen_random_uuid(),:actor,:action,'CONTENT',:id,:reason,:request)",params.addValue("action",restore?"IMPORT_RESTORED":"IMPORT_TRASHED").addValue("request",Objects.toString(org.slf4j.MDC.get("requestId"),"")));
  return jdbc.queryForObject(SELECT+FROM+" WHERE b.id=:id",params,(r,n)->row(r,actor));
 }
}
