package com.pasti_bisa.backend.modules.content.adapter.out.persistence;
import java.util.*;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.content.application.*;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.*;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookTemplateDtos.*;
import com.pasti_bisa.backend.modules.content.application.WorkbookColumns;
import com.pasti_bisa.backend.shared.web.BusinessException;
@Repository
public class JdbcWorkbookTemplateRepository implements WorkbookTemplateRepository {
 private final NamedParameterJdbcTemplate jdbc;private final JsonMapper json;private final WorkbookRepository workbooks;
 public JdbcWorkbookTemplateRepository(NamedParameterJdbcTemplate jdbc,JsonMapper json,WorkbookRepository workbooks){this.jdbc=jdbc;this.json=json;this.workbooks=workbooks;}
 private MapSqlParameterSource p(UUID id){return new MapSqlParameterSource("id",id);}
 @Override public List<TemplateVersion> available(UUID type){
  jdbc.queryForObject("SELECT id FROM exam_type WHERE id=:id AND active FOR UPDATE",p(type),UUID.class);
  var versions=jdbc.query("SELECT v.id FROM workbook_template_version v JOIN workbook_template t ON t.id=v.template_id WHERE t.exam_type_id=:id AND v.status='PUBLISHED' ORDER BY v.version DESC,v.id",p(type),(r,n)->r.getObject(1,UUID.class));
  if(versions.isEmpty()){
   var sheets=jdbc.query("SELECT id,code FROM subtest WHERE exam_type_id=:id AND active ORDER BY code,id",p(type),(r,n)->new TemplateSheet(r.getString("code"),r.getObject("id",UUID.class)));
   if(sheets.isEmpty()||sheets.size()>30||sheets.stream().anyMatch(s->!s.name().matches("[^\\\\/?*\\[\\]:]{1,31}")))throw new BusinessException(409,"INVALID_TEMPLATE_SCOPE","Define 1 to 30 subtests with valid Excel sheet codes first");
   UUID template=UUID.randomUUID(),version=UUID.randomUUID();
   jdbc.update("INSERT INTO workbook_template(id,exam_type_id,code) VALUES(:id,:type,'STANDARD')",p(template).addValue("type",type));
   jdbc.update("INSERT INTO workbook_template_version(id,template_id,version,headers,schema_version,metadata) VALUES(:id,:template,1,:headers::jsonb,2,:metadata::jsonb)",p(version).addValue("template",template).addValue("headers",json.writeValueAsString(WorkbookColumns.V2_HEADERS)).addValue("metadata",json.writeValueAsString(Map.of("format","UNIVERSAL_QUESTION_TEMPLATE"))));
   int index=0;for(var sheet:sheets)jdbc.update("INSERT INTO workbook_template_sheet(version_id,position,sheet_name,subtest_id) VALUES(:id,:position,:name,:subtest)",p(version).addValue("position",index++).addValue("name",sheet.name()).addValue("subtest",sheet.subtestId()));
   jdbc.update("UPDATE workbook_template_version SET status='PUBLISHED' WHERE id=:id",p(version));versions=List.of(version);
  }return versions.stream().map(this::get).toList();
 }
 @Override public TemplateVersion get(UUID version){
  var sheets=jdbc.query("SELECT s.*,t.name FROM workbook_template_sheet s JOIN subtest t ON t.id=s.subtest_id WHERE version_id=:id ORDER BY position",p(version),
    (r,n)->new TemplateSheetDefinition(r.getInt("position"),r.getString("sheet_name"),r.getObject("subtest_id",UUID.class),r.getString("name")));
  return jdbc.queryForObject("SELECT v.*,t.exam_type_id FROM workbook_template_version v JOIN workbook_template t ON t.id=v.template_id WHERE v.id=:id AND v.status='PUBLISHED'",p(version),
    (r,n)->new TemplateVersion(version,r.getObject("exam_type_id",UUID.class),r.getInt("version"),r.getString("status"),r.getInt("schema_version"),json.readValue(r.getString("headers"),json.getTypeFactory().constructCollectionType(List.class,String.class)),sheets));
 }
 @Override public WorkbookMetadata resolve(UUID actor,WorkbookMetadata metadata){
  if(metadata.templateVersionId()==null){
   if(metadata.questionSetId()==null||metadata.sheets()==null||metadata.sheets().isEmpty())throw new BusinessException(400,"TEMPLATE_REQUIRED","Choose an exam type and official template version");
   return metadata;
  }
  if(metadata.sheets()!=null)throw new BusinessException(400,"AMBIGUOUS_UPLOAD","Template uploads must not include manual sheet mapping");
  var v=get(metadata.templateVersionId());
  if(v.schemaVersion()==1&&!v.headers().equals(WorkbookColumns.HEADERS)||v.schemaVersion()==2&&!v.headers().equals(WorkbookColumns.V2_HEADERS)
     ||v.schemaVersion()==WorkbookV3Format.SCHEMA_VERSION&&!WorkbookColumns.supportsV3(v.headers()))throw new BusinessException(409,"UNSUPPORTED_TEMPLATE_VERSION","This server does not support this template format");
  if(!v.examTypeId().equals(metadata.examTypeId())||metadata.sourceYear()==null||metadata.sourceTitle()==null||metadata.sourceTitle().isBlank()||metadata.usageScope()==null)
    throw new BusinessException(400,"INVALID_UPLOAD_METADATA","Exam type, year, source title, usage and matching template are required");
  // Serialize auto-source creation for the same source identity, including concurrent uploads.
  String sourceKey=metadata.examTypeId()+":"+metadata.sourceYear()+":"+metadata.usageScope()+":"+metadata.sourceTitle().trim();
  String code="AUTO_"+com.pasti_bisa.backend.modules.exam.application.ExamService.hash(sourceKey).substring(0,40).toUpperCase(Locale.ROOT);
  jdbc.queryForObject("SELECT pg_advisory_xact_lock(hashtextextended(:key,149244))",new MapSqlParameterSource("key",sourceKey),Object.class);
  var existing=jdbc.query("SELECT id FROM question_set WHERE exam_type_id=:id AND code=:code",p(metadata.examTypeId()).addValue("code",code),(r,n)->r.getObject(1,UUID.class));
  UUID source;
  if(metadata.questionSetId()!=null){
   var selected=workbooks.source(metadata.questionSetId());
   if(!selected.examTypeId().equals(metadata.examTypeId())||selected.sourceYear()!=metadata.sourceYear()||!selected.usageScope().equals(metadata.usageScope())||!selected.title().equals(metadata.sourceTitle().trim()))throw new BusinessException(400,"SOURCE_METADATA_MISMATCH","Revision metadata must match the selected source");
   source=selected.id();
  }else source=existing.isEmpty()?workbooks.createSource(actor,new SourceRequest(metadata.examTypeId(),code,metadata.sourceYear(),metadata.sourceTitle(),"AUTO_WORKBOOK_SOURCE",metadata.usageScope())).id():existing.getFirst();
  return new WorkbookMetadata(source,v.sheets().stream().map(s->new SheetMapping(s.sheetName(),s.subtestId())).toList());
 }
 @Override public void pin(UUID batch,UUID version){
  jdbc.update("UPDATE import_batch SET template_version_id=:version WHERE id=:id",p(batch).addValue("version",version));
  if(version!=null){int index=0;for(var sheet:get(version).sheets())jdbc.update("UPDATE import_sheet SET sheet_index=:position WHERE batch_id=:id AND sheet_name=:name",p(batch).addValue("position",index++).addValue("name",sheet.sheetName()));}
 }
 @Override public UUID pinnedVersion(UUID batch){return jdbc.queryForObject("SELECT template_version_id FROM import_batch WHERE id=:id",p(batch),UUID.class);}
 @Override public WorkbookParser.TemplateWorkbookV2 definitionV2(UUID version){
  var info=jdbc.queryForObject("""
    SELECT c.code AS category_code,e.code AS exam_type_code,e.name AS exam_type_name
    FROM workbook_template_version v JOIN workbook_template w ON w.id=v.template_id
    JOIN exam_type e ON e.id=w.exam_type_id JOIN exam_category c ON c.id=e.category_id
    WHERE v.id=:id AND v.schema_version IN (2,3) AND v.status='PUBLISHED'
    """,p(version),(r,n)->new String[]{r.getString("category_code"),r.getString("exam_type_code"),r.getString("exam_type_name")});
  var v=get(version);var topics=jdbc.query("""
    SELECT t.code,t.name,t.subtest_id,s.code AS subtest_code FROM topic t JOIN subtest s ON s.id=t.subtest_id
    JOIN workbook_template_version v ON v.id=:id JOIN workbook_template w ON w.id=v.template_id
    WHERE s.exam_type_id=w.exam_type_id AND t.active ORDER BY s.code,t.code
    """,p(version),(r,n)->new WorkbookParser.TemplateTopic(r.getString("code"),r.getString("name"),r.getObject("subtest_id",UUID.class),r.getString("subtest_code")));
  return new WorkbookParser.TemplateWorkbookV2(version,info[0],info[1],info[2],v.sheets().stream().map(s->new TemplateSheet(s.sheetName(),s.subtestId())).toList(),topics);
 }
 @Override public UUID resolveTopicCode(UUID version,UUID subtestId,String code){
  var ids=jdbc.query("""
    SELECT t.id FROM topic t JOIN subtest s ON s.id=t.subtest_id
    JOIN workbook_template_version v ON v.id=:version JOIN workbook_template w ON w.id=v.template_id
    WHERE t.subtest_id=:subtest AND t.code=:code AND t.active AND s.exam_type_id=w.exam_type_id AND v.schema_version IN (2,3)
    """,new MapSqlParameterSource("version",version).addValue("subtest",subtestId).addValue("code",code.trim().toUpperCase(Locale.ROOT)),(r,n)->r.getObject(1,UUID.class));
  if(ids.isEmpty())throw new BusinessException(400,"INVALID_TOPIC_CODE","Topic code is not active for this template sheet");
  return ids.getFirst();
 }
}
