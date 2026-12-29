package com.pasti_bisa.backend;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.util.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.content.adapter.out.demo.DemoDataSeeder;
import com.pasti_bisa.backend.modules.content.adapter.out.excel.PoiWorkbookParser;
import com.pasti_bisa.backend.modules.content.application.*;
import com.pasti_bisa.backend.modules.exam.application.ExamService;
import com.pasti_bisa.backend.modules.operations.application.JobQueue;
import static org.assertj.core.api.Assertions.*;

@ActiveProfiles("demo")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class WorkbookImportIntegrationTests {
    @LocalServerPort int port;@Autowired JdbcTemplate jdbc;@Autowired JsonMapper json;
    @Autowired WorkbookImportService workbooks;@Autowired ContentImportService pdf;@Autowired ExamService exams;@Autowired JobQueue jobs;
    @Autowired StaffRevisionService revisions;
    static final String REASON="Verify workbook source and immutable snapshots";
    private class Browser {
        final HttpClient client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build();
        String csrf,email,startKey,bulkKey;UUID id;
        HttpResponse<byte[]> request(String method,String path,byte[] body,String type,int expected)throws Exception{
            var r=HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/v1"+path));
            if(csrf!=null)r.header("X-CSRF-TOKEN",csrf);if(type!=null)r.header("Content-Type",type);
            if(path.endsWith("/attempts"))r.header("Idempotency-Key",startKey==null?UUID.randomUUID().toString():startKey);
            if(path.equals("/staff/questions/bulk-publish"))r.header("Idempotency-Key",bulkKey==null?UUID.randomUUID().toString():bulkKey);
            var response=client.send(r.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofByteArray(body)).build(),HttpResponse.BodyHandlers.ofByteArray());
            assertThat(response.statusCode()).as(method+" "+path+" "+new String(response.body(),java.nio.charset.StandardCharsets.UTF_8)).isEqualTo(expected);return response;
        }
        JsonNode send(String method,String path,Object body,int expected)throws Exception{
            var r=request(method,path,body==null?null:json.writeValueAsBytes(body),body==null?null:"application/json",expected);
            return r.body().length==0?null:json.readTree(r.body());
        }
        Browser register(String role)throws Exception{
            csrf=send("GET","/csrf",null,200).get("token").asString();email="workbook-"+UUID.randomUUID()+"@example.com";
            var user=send("POST","/auth/register",Map.of("email",email,"displayName","Workbook Test","password","WorkbookVerify123!"),201);
            id=UUID.fromString(user.get("user").get("id").asString());
            if(role!=null){jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES (?,?)",id,role);send("POST","/auth/login",Map.of("email",email,"password","WorkbookVerify123!"),200);}return this;
        }
        JsonNode upload(UUID source,List<Map<String,Object>> mappings,byte[] bytes,int expected)throws Exception{
            String boundary="verify"+UUID.randomUUID();var out=new ByteArrayOutputStream();
            out.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"metadata\"\r\nContent-Type: application/json\r\n\r\n"+json.writeValueAsString(Map.of("questionSetId",source,"sheets",mappings))+"\r\n--"+boundary+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\"questions.xlsx\"\r\nContent-Type: application/vnd.openxmlformats-officedocument.spreadsheetml.sheet\r\n\r\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
            out.write(bytes);out.write(("\r\n--"+boundary+"--\r\n").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            return json.readTree(request("POST","/staff/workbook-imports",out.toByteArray(),"multipart/form-data; boundary="+boundary,expected).body());
        }
        JsonNode simpleUpload(Map<String,Object> metadata,byte[] bytes,int expected)throws Exception{
            String boundary="image"+UUID.randomUUID();var out=new ByteArrayOutputStream();
            out.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"metadata\"\r\nContent-Type: application/json\r\n\r\n"+json.writeValueAsString(metadata)+"\r\n--"+boundary+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\"questions.xlsm\"\r\nContent-Type: application/vnd.ms-excel.sheet.macroEnabled.12\r\n\r\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
            out.write(bytes);out.write(("\r\n--"+boundary+"--\r\n").getBytes());return json.readTree(request("POST","/staff/workbook-imports",out.toByteArray(),"multipart/form-data; boundary="+boundary,expected).body());
        }
    }
    private UUID source(Browser staff)throws Exception{return source(staff,DemoDataSeeder.id("UTBK:type"),"BOTH","UTBK workbook 2025");}
    private UUID source(Browser staff,UUID examType,String usageScope)throws Exception{return source(staff,examType,usageScope,"Workbook source 2025");}
    private UUID source(Browser staff,UUID examType,String usageScope,String title)throws Exception{return UUID.fromString(staff.send("POST","/staff/question-sets",Map.of("examTypeId",examType,"code","WB_"+UUID.randomUUID().toString().toUpperCase(Locale.ROOT),"usageScope",usageScope,"sourceYear",2025,"title",title,"reason",REASON),201).get("id").asString());}
    private String approveSource(Browser staff,Browser admin,UUID source)throws Exception{
        var draft=staff.send("POST","/staff/question-sets/"+source+"/releases",Map.of("questionIds",List.of(),"reason",REASON),201);
        String release=draft.get("id").asString();
        staff.send("POST","/staff/question-sets/"+source+"/releases/"+release+"/submit",Map.of("expectedRevision",draft.get("revision").asLong(),"reason",REASON),200);
        admin.send("POST","/admin/question-set-releases/"+release+"/approve",Map.of("expectedRevision",1,"reason",REASON),200);return release;
    }
    private void publishSource(Browser admin, UUID source) throws Exception {
        String path = "/admin/question-sets/" + source;
        long revision = admin.send("GET", path + "/availability", null, 200).get("source").get("revision").asLong();
        admin.send("PATCH", path + "/publication", Map.of("published", true, "expectedRevision", revision, "reason", REASON), 200);
    }
    private String approveSource(Browser staff, UUID source) throws Exception {
        var admin = new Browser().register("PLATFORM_ADMIN");
        String release = approveSource(staff, admin, source);
        publishSource(admin, source);
        return release;
    }
    private UUID approveQuestions(Browser staff,UUID examType,String usageScope,List<String> questions)throws Exception{
        UUID source=source(staff,examType,usageScope);int position=1;
        for(String question:questions)staff.send("POST","/staff/question-sets/"+source+"/items",Map.of("questionId",question,"sourceItemCode","APPROVED_Q"+position++,"reason",REASON),200);
        approveSource(staff,source);return source;
    }
    private List<Map<String,Object>> mapping(UUID subtest){return List.of(Map.of("sheetName","NUMERIK","subtestId",subtest));}
    private byte[] workbook(List<String> names,String firstText,boolean formula)throws Exception{
        try(var workbook=new XSSFWorkbook();var out=new ByteArrayOutputStream()){
            for(String name:names){var sheet=workbook.createSheet(name);var header=sheet.createRow(0);
                for(int column=0;column<PoiWorkbookParser.HEADERS.size();column++)header.createCell(column).setCellValue(PoiWorkbookParser.HEADERS.get(column));
                for(int index=0;index<6;index++){
                    var row=sheet.createRow(index+1);var values=new HashMap<String,String>();
                    values.put("question_code","Q"+(index+1));values.put("question_text",index==0?firstText:"Soal "+name+" "+index);
                    values.put("option_a","Benar");values.put("option_b","Salah");values.put("correct_answer","A");values.put("explanation","Pembahasan lengkap");values.put("difficulty",List.of("EASY","MEDIUM","HARD").get(index/2));values.put("shuffle_allowed","true");
                    for(int column=0;column<PoiWorkbookParser.HEADERS.size();column++)row.createCell(column).setCellValue(values.getOrDefault(PoiWorkbookParser.HEADERS.get(column),""));
                    if(formula&&index==0)row.getCell(2).setCellFormula("1+1");
                }
            }workbook.write(out);return out.toByteArray();
        }
    }
    private void drain()throws Exception{
        for(int n=0;n<100;n++){var claim=jobs.claim();if(claim.isEmpty())return;var job=claim.get();
            try{switch(job.type()){
                case "IMPORT_XLSX"->workbooks.process(job);case "IMPORT_PDF"->pdf.process(job);
                case "SCORE_ATTEMPT"->exams.score(UUID.fromString(job.payload().get("attemptId").asString()));default->throw new IllegalStateException(job.type());
            }jobs.succeeded(job);}catch(com.pasti_bisa.backend.shared.web.BusinessException e){jobs.failed(job,e);}
        }
    }
    private List<String> candidateIds(Browser staff,String batch)throws Exception{
        var page=staff.send("GET","/staff/workbook-imports/"+batch+"/candidates?limit=100",null,200);var ids=new ArrayList<String>();
        for(var item:page.get("items"))ids.add(item.get("id").asString());return ids;
    }
    private Map<String,Object> revisionContent(){return Map.of("stemText","Revision verification question","options",List.of(Map.of("code","A","text","Yes","correct",true,"weight",1),Map.of("code","B","text","No","correct",false,"weight",0)),"explanation","Verified answer","shuffleAllowed",false);}

    @Test void collectionSummaryFiltersMetadataAndGuardedPublication()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");UUID source=source(staff);
        String batch=staff.upload(source,mapping(DemoDataSeeder.id("UTBK:subtest")),workbook(List.of("NUMERIK"),"Collection summary review",false),202).get("id").asString();drain();
        String summaryPath="/staff/uploads/"+batch+"/summary";
        var initial=staff.send("GET",summaryPath,null,200);
        assertThat(initial.get("validUnsavedCount").asLong()).isEqualTo(6);
        assertThat(initial.get("draftCount").asLong()).isZero();
        assertThat(initial.get("originalName").asString()).isEqualTo("questions.xlsx");
        assertThat(initial.get("uploader").get("id").asString()).isEqualTo(staff.id.toString());
        var detail=staff.send("GET","/staff/workbook-imports/"+batch,null,200);
        assertThat(detail.get("originalName").asString()).isEqualTo("questions.xlsx");
        assertThat(detail.get("uploader").get("id").asString()).isEqualTo(staff.id.toString());
        assertThat(uploadHistory(staff,batch,false).get("snapshotToken").asString()).isEqualTo(initial.get("snapshotToken").asString());
        var history=staff.send("GET","/staff/upload-history?search=questions.xlsx&stage=READY&examTypeId="+DemoDataSeeder.id("UTBK:type")+"&limit=100",null,200);
        assertThat(history.get("items").valueStream().anyMatch(i->i.get("id").asString().equals(batch))).isTrue();
        var saved=staff.send("POST","/staff/workbook-imports/"+batch+"/save",Map.of("candidateIds",candidateIds(staff,batch),"reason",REASON),200);
        var draftSummary=staff.send("GET",summaryPath,null,200);
        assertThat(draftSummary.get("validUnsavedCount").asLong()).isZero();
        assertThat(draftSummary.get("draftCount").asLong()).isEqualTo(6);
        String master=saved.get(0).get("id").asString(),version=saved.get(0).get("versionId").asString();
        var publish=Map.of("expectedVersionId",version,"expectedRevision",0,"reason",REASON);
        staff.send("POST","/staff/questions/"+master+"/publish",Map.of("expectedVersionId",version),400);
        staff.send("POST","/staff/questions/"+master+"/publish",Map.of("expectedVersionId",version,"expectedRevision",1,"reason",REASON),409);
        staff.send("POST","/staff/questions/"+master+"/publish",publish,200);
        staff.send("POST","/staff/questions/"+master+"/publish-reviewed",publish,200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_event WHERE entity_id=? AND action='QUESTION_PUBLISHED_REVIEWED'",Long.class,UUID.fromString(master))).isEqualTo(1);
        var bulkItems=new ArrayList<Map<String,Object>>();
        for(int i=1;i<saved.size();i++)bulkItems.add(Map.of("questionId",saved.get(i).get("id").asString(),"expectedVersionId",saved.get(i).get("versionId").asString(),"expectedRevision",0));
        staff.bulkKey=UUID.randomUUID().toString();
        var bulk=staff.send("POST","/staff/questions/bulk-publish",Map.of("items",bulkItems,"reason",REASON),200);
        assertThat(bulk.get("replayed").asBoolean()).isFalse();
        assertThat(bulk.get("items").size()).isEqualTo(5);
        assertThat(staff.send("POST","/staff/questions/bulk-publish",Map.of("items",bulkItems,"reason",REASON),200).get("replayed").asBoolean()).isTrue();
        var published=staff.send("GET",summaryPath,null,200);
        assertThat(published.get("draftCount").asLong()).isZero();
        assertThat(published.get("publishedCount").asLong()).isEqualTo(6);
        assertThat(published.get("poolEligibleCount").asLong()).isEqualTo(6);
        staff.send("POST","/staff/questions/"+master+"/versions",revisionContent(),200);
        staff.send("POST","/staff/questions/"+master+"/publish-reviewed",publish,409);
        var revised=staff.send("GET",summaryPath,null,200);
        assertThat(revised.get("draftCount").asLong()).isEqualTo(1);
        assertThat(revised.get("publishedCount").asLong()).isEqualTo(5);
        assertThat(revised.get("poolEligibleCount").asLong()).isEqualTo(6);
        assertThat(revised.get("snapshotToken").asString()).isNotEqualTo(published.get("snapshotToken").asString());
        new Browser().register(null).send("GET",summaryPath,null,403);
    }

    @Test void studentStartsFromReviewedUploadWithoutTopicAndKeepsSnapshot()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");var admin=new Browser().register("PLATFORM_ADMIN");UUID source=source(staff);
        String batch=staff.upload(source,mapping(DemoDataSeeder.id("UTBK:subtest")),workbook(List.of("NUMERIK"),"Real uploaded source question",false),202).get("id").asString();drain();
        var student=new Browser().register(null);String catalog="/catalog/question-sets/"+source;
        student.send("GET",catalog+"?mode=PRACTICE",null,404);
        var ids=candidateIds(staff,batch);
        var saved=staff.send("POST","/staff/workbook-imports/"+batch+"/save",Map.of("candidateIds",ids,"reason",REASON),200);
        student.send("GET",catalog+"?mode=PRACTICE",null,404);
        var masters=new ArrayList<String>();
        for(var item:saved){String master=item.get("id").asString();masters.add(master);staff.send("POST","/staff/questions/"+master+"/publish",Map.of(),200);}
        approveSource(staff,admin,source);
        student.send("GET",catalog+"?mode=PRACTICE",null,404);
        publishSource(admin,source);
        var detail=student.send("GET",catalog+"?mode=PRACTICE",null,200);
        assertThat(detail.get("source").get("questionCount").asInt()).isEqualTo(6);
        var page=student.send("GET","/catalog/question-sets?mode=PRACTICE&search=UTBK%20workbook",null,200);
        assertThat(page.get("total").asInt()).isPositive();
        student.send("GET",catalog+"?mode=INVALID",null,400);
        String endpoint="/question-sets/"+source+"/attempts";
        student.send("POST",endpoint,Map.of("mode","TRYOUT","questionCount",2),400);
        student.startKey=UUID.randomUUID().toString();
        var request=Map.of("mode","PRACTICE","questionCount",2);
        var session=student.send("POST",endpoint,request,200);String attempt=session.get("attemptId").asString();
        assertThat(session.get("questions").size()).isEqualTo(2);
        assertThat(student.send("POST",endpoint,request,200).get("attemptId").asString()).isEqualTo(attempt);
        student.send("POST",endpoint,Map.of("mode","PRACTICE","questionCount",3),409);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM attempt_item i JOIN question_set_item s ON s.question_id=i.question_id WHERE i.attempt_id=? AND s.question_set_id=?",Integer.class,UUID.fromString(attempt),source)).isEqualTo(2);
        var question=student.send("GET","/users/current/attempts/"+attempt+"/questions/1",null,200);
        assertThat(question.get("explanation").isNull()).isTrue();
        for(var option:question.get("options"))assertThat(option.get("correct").isNull()).isTrue();
        new Browser().register(null).send("GET","/users/current/attempts/"+attempt+"/questions/1",null,404);
        // Archives remove questions from new pools; the current session is frozen.
        String archived=jdbc.queryForObject("SELECT question_id FROM attempt_item WHERE attempt_id=? AND position=1",UUID.class,UUID.fromString(attempt)).toString();
        staff.send("POST","/staff/questions/"+archived+"/archive",Map.of(),200);
        assertThat(student.send("GET","/users/current/attempts/"+attempt+"/questions/1",null,200)).isEqualTo(question);
        student.send("POST","/users/current/attempts/"+attempt+"/finalize",Map.of(),200);drain();
        assertThat(student.send("GET","/users/current/attempts/"+attempt+"/review",null,200).get(0).get("explanation").asString()).isNotBlank();
        // A fresh student can run a full source tryout; practice does not consume quota.
        var fresh=new Browser().register(null);
        var tryout=fresh.send("POST",endpoint,Map.of("mode","TRYOUT"),200);
        assertThat(tryout.get("questions").size()).isEqualTo(5);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM quota_usage WHERE user_id=?",Integer.class,student.id)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM quota_usage WHERE user_id=?",Integer.class,fresh.id)).isEqualTo(1);
        fresh.send("POST","/users/current/attempts/"+tryout.get("attemptId").asString()+"/finalize",Map.of(),200);drain();
        assertThat(fresh.send("POST",endpoint,Map.of("mode","TRYOUT"),409).get("code").asString()).isEqualTo("POOL_NOT_READY");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM quota_usage WHERE user_id=?",Integer.class,fresh.id)).isEqualTo(1);
    }

    private JsonNode uploadHistory(Browser staff,String batch,boolean trashed)throws Exception{
        var items=staff.send("GET","/staff/upload-history?trashed="+trashed+"&limit=100",null,200).get("items");
        for(var item:items)if(item.get("id").asString().equals(batch))return item;return null;
    }
    private Map<String,Object> trashBody(JsonNode item){return Map.of("expectedRevision",item.get("revision").asLong(),"reason",REASON);}
    @Test void trashRestoresExcelWithoutDeletingPublishedMastersOrSharedImages()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");var scope=imageScope();var template=staff.send("GET","/staff/workbook-templates?examTypeId="+scope.type(),null,200).get(0);
        var metadata=Map.<String,Object>of("examTypeId",scope.type(),"templateVersionId",template.get("id").asString(),"sourceYear",2026,"sourceTitle","Trash shared image test","usageScope","BOTH");
        String batch=staff.simpleUpload(metadata,imageWorkbook(scope.topic()),202).get("id").asString();drain();
        var candidate=staff.send("GET","/staff/workbook-imports/"+batch+"/candidates",null,200).get("items").get(0);
        var saved=staff.send("POST","/staff/workbook-imports/"+batch+"/save",Map.of("candidateIds",List.of(candidate.get("id").asString()),"reason",REASON),200).get(0);
        String master=saved.get("id").asString();staff.send("POST","/staff/questions/"+master+"/publish",Map.of(),200);
        approveSource(staff,jdbc.queryForObject("SELECT question_set_id FROM import_batch WHERE id=?",UUID.class,UUID.fromString(batch)));
        var student=new Browser().register(null);var session=exams.startPractice(student.email,UUID.randomUUID().toString(),new com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.StartPracticeRequest(scope.topic(),1));
        String snapshot="/users/current/attempts/"+session.attemptId()+"/questions/1";
        var beforeSnapshot=student.send("GET",snapshot,null,200);
        String image=candidate.get("extractedContent").get("images").get(0).get("fileId").asString();
        var before=uploadHistory(staff,batch,false);assertThat(before.get("uploader").get("id").asString()).isEqualTo(staff.id.toString());
        assertThat(before.get("savedQuestionCount").asLong()).isEqualTo(1);assertThat(before.get("permissions").get("canDelete").asBoolean()).isTrue();
        var trashed=staff.send("POST","/staff/workbook-imports/"+batch+"/trash",trashBody(before),200);
        assertThat(trashed.get("deletedAt").isNull()).isFalse();assertThat(uploadHistory(staff,batch,false)).isNull();
        assertThat(uploadHistory(staff,batch,true)).isNotNull();
        staff.send("GET","/staff/workbook-imports/"+batch,null,410);staff.send("GET","/staff/workbook-imports/"+batch+"/candidates",null,410);
        staff.send("POST","/staff/workbook-imports/"+batch+"/save",Map.of("candidateIds",List.of(candidate.get("id").asString()),"reason",REASON),410);
        staff.send("POST","/staff/workbook-imports/"+batch+"/retry",Map.of("reason",REASON),410);
        staff.send("POST","/staff/workbook-imports/"+batch+"/refresh-answer-keys",Map.of("reason",REASON),410);
        staff.send("GET","/staff/imports/"+batch+"/source",null,410);
        staff.request("GET","/staff/assets/"+image,null,null,200);staff.send("GET","/staff/questions/"+master,null,200);
        var afterSnapshot=student.send("GET",snapshot,null,200);assertThat(afterSnapshot).isEqualTo(beforeSnapshot);
        student.send("POST","/users/current/attempts/"+session.attemptId()+"/finalize",Map.of("abandon",false),200);drain();
        student.send("GET","/users/current/attempts/"+session.attemptId()+"/result",null,200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM published_question_pool WHERE question_id=?",Long.class,UUID.fromString(master))).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM question WHERE id=?",Long.class,UUID.fromString(master))).isEqualTo(1);
        var fresh=new Browser().register(null);
        UUID sourceId=jdbc.queryForObject("SELECT question_set_id FROM import_batch WHERE id=?",UUID.class,UUID.fromString(batch));
        fresh.send("GET","/catalog/question-sets/"+sourceId+"?mode=PRACTICE",null,404);
        assertThatThrownBy(()->exams.startPractice(fresh.email,UUID.randomUUID().toString(),new com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.StartPracticeRequest(scope.topic(),1)))
            .isInstanceOfSatisfying(com.pasti_bisa.backend.shared.web.BusinessException.class,e->assertThat(e.code()).isEqualTo("POOL_NOT_READY"));
        staff.send("POST","/staff/workbook-imports/"+batch+"/restore",trashBody(before),409);
        var restored=staff.send("POST","/staff/workbook-imports/"+batch+"/restore",trashBody(trashed),200);
        assertThat(restored.get("deletedAt").isNull()).isTrue();staff.send("GET","/staff/workbook-imports/"+batch+"/candidates",null,200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM published_question_pool WHERE question_id=?",Long.class,UUID.fromString(master))).isEqualTo(1);
        assertThat(exams.startPractice(fresh.email,UUID.randomUUID().toString(),new com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.StartPracticeRequest(scope.topic(),1)).questions()).hasSize(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_event WHERE entity_id=? AND action IN ('IMPORT_TRASHED','IMPORT_RESTORED') AND request_id<>''",Long.class,UUID.fromString(batch))).isEqualTo(2);
    }
    @Test void trashHonorsOwnershipAdminAndTerminalWorkerState()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");var other=new Browser().register("QUESTION_STAFF");var admin=new Browser().register("PLATFORM_ADMIN");var student=new Browser().register(null);
        UUID source=source(staff);String batch=staff.upload(source,mapping(DemoDataSeeder.id("UTBK:subtest")),workbook(List.of("NUMERIK"),"Trash ownership",false),202).get("id").asString();
        var queued=uploadHistory(staff,batch,false);assertThat(queued.get("permissions").get("canDelete").asBoolean()).isFalse();
        student.send("GET","/staff/upload-history",null,403);other.send("POST","/staff/workbook-imports/"+batch+"/trash",trashBody(queued),403);
        staff.send("POST","/staff/workbook-imports/"+batch+"/trash",trashBody(queued),409);drain();
        var ready=uploadHistory(staff,batch,false);staff.send("POST","/staff/workbook-imports/"+batch+"/trash",trashBody(queued),409);
        String token=staff.csrf;staff.csrf="invalid-csrf";staff.send("POST","/staff/workbook-imports/"+batch+"/trash",trashBody(ready),403);staff.csrf=token;
        staff.send("POST","/staff/workbook-imports/"+batch+"/trash",Map.of("expectedRevision",ready.get("revision").asLong(),"reason"," "),400);
        staff.send("POST","/staff/imports/"+batch+"/trash",trashBody(ready),404);
        var deleted=admin.send("POST","/staff/workbook-imports/"+batch+"/trash",trashBody(ready),200);
        assertThat(jdbc.queryForObject("SELECT deleted_by FROM import_batch WHERE id=?",UUID.class,UUID.fromString(batch))).isEqualTo(admin.id);
        other.send("POST","/staff/workbook-imports/"+batch+"/restore",trashBody(deleted),403);
        staff.send("POST","/staff/workbook-imports/"+batch+"/restore",trashBody(deleted),200);
    }
    @Test void reuploadIsAllowedAfterTrashAndConflictingRestoreIsRejected()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");UUID source=source(staff);var bytes=workbook(List.of("NUMERIK"),"Trash dedup",false);var maps=mapping(DemoDataSeeder.id("UTBK:subtest"));
        String batch=staff.upload(source,maps,bytes,202).get("id").asString();drain();
        var deleted=staff.send("POST","/staff/workbook-imports/"+batch+"/trash",trashBody(uploadHistory(staff,batch,false)),200);
        String second=staff.upload(source,maps,bytes,202).get("id").asString();assertThat(second).isNotEqualTo(batch);drain();
        assertThat(staff.send("POST","/staff/workbook-imports/"+batch+"/restore",trashBody(deleted),409).get("code").asString()).isEqualTo("ACTIVE_UPLOAD_EXISTS");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM import_candidate WHERE batch_id=?",Long.class,UUID.fromString(batch))).isEqualTo(6);
    }
    @Test void failedPdfCanBeTrashedAndRestoredAndLeaseBlocksDeletion()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");byte[] bytes;
        try(var document=new org.apache.pdfbox.pdmodel.PDDocument();var output=new ByteArrayOutputStream()){document.addPage(new org.apache.pdfbox.pdmodel.PDPage());document.save(output);bytes=output.toByteArray();}
        var imported=pdf.upload(staff.email,new ByteArrayInputStream(bytes),"trash.pdf",new com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.ImportMetadata(DemoDataSeeder.id("UTBK:subtest"),null,"PDF trash",2026));
        UUID id=imported.id();String path="/staff/imports/"+id;
        jdbc.update("UPDATE import_batch SET status='FAILED' WHERE id=?",id);jdbc.update("UPDATE job SET status='RETRY_WAIT' WHERE dedup_key=?","import:"+id);
        var busy=uploadHistory(staff,id.toString(),false);staff.send("POST",path+"/trash",trashBody(busy),409);
        jdbc.update("UPDATE job SET status='FAILED' WHERE dedup_key=?","import:"+id);
        var ready=uploadHistory(staff,id.toString(),false);
        try(var connection=jdbc.getDataSource().getConnection()){
            connection.setAutoCommit(false);try(var statement=connection.prepareStatement("SELECT id FROM job WHERE dedup_key=? FOR UPDATE")){statement.setString(1,"import:"+id);statement.executeQuery();
             assertThat(staff.send("POST",path+"/trash",trashBody(ready),409).get("code").asString()).isEqualTo("IMPORT_BUSY");}finally{connection.rollback();}
        }
        var deleted=staff.send("POST",path+"/trash",trashBody(ready),200);staff.send("GET",path,null,410);staff.send("GET",path+"/source",null,410);
        var admin=new Browser().register("PLATFORM_ADMIN");UUID jobId=jdbc.queryForObject("SELECT id FROM job WHERE dedup_key=?",UUID.class,"import:"+id);
        admin.send("POST","/admin/jobs/"+jobId+"/retry",Map.of("reason",REASON),410);
        staff.send("POST",path+"/restore",trashBody(deleted),200);staff.send("GET",path,null,200);
    }

    @Test void multipleSelectionsAreScoredAsAnExactSetAndCannotCrossSnapshotBoundaries()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");var scope=imageScope();
        var options=List.of("A","B","C","D","E").stream().map(code->Map.<String,Object>of("code",code,"text","Option "+code,"correct",List.of("B","C","D").contains(code),"weight",1)).toList();
        var content=Map.of("stemText","Choose all correct options","options",options,"explanation","B, C and D are correct","shuffleAllowed",false,"answerType","MULTIPLE_CHOICE");
        String master=staff.send("POST","/staff/questions",Map.of("subtestId",scope.subtest(),"topicId",scope.topic(),"sourceTitle","Multi source","sourceYear",2026,"usageScope","PRACTICE","content",content),201).get("id").asString();
        staff.send("POST","/staff/questions/"+master+"/publish",null,200);
        approveQuestions(staff,scope.type(),"PRACTICE",List.of(master));
        assertThat(jdbc.queryForObject("SELECT weighted_ready FROM published_question_pool WHERE question_id=?",Boolean.class,UUID.fromString(master))).isFalse();
        for(var selectedCodes:List.of(List.of("D","B","C"),List.of("B","C"),List.of("A","B","C","D"),List.<String>of())){
            var student=new Browser().register(null);var session=exams.startPractice(student.email,UUID.randomUUID().toString(),new com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.StartPracticeRequest(scope.topic(),1));
            String base="/users/current/attempts/"+session.attemptId(),questionPath=base+"/questions/1";
            var question=student.send("GET",questionPath,null,200);assertThat(question.get("answerType").asString()).isEqualTo("MULTIPLE_CHOICE");
            var ids=new HashMap<String,String>();for(var option:question.get("options")){ids.put(option.get("code").asString(),option.get("id").asString());assertThat(option.get("correct").isNull()).isTrue();}
            var selected=selectedCodes.stream().map(ids::get).toList();
            student.send("PUT",base+"/answers/1",Map.of("selectedOptionIds",List.of(UUID.randomUUID()),"expectedRevision",0),400);
            var saved=student.send("PUT",base+"/answers/1",Map.of("selectedOptionIds",selected,"flagged",true,"expectedRevision",0),200);
            assertThat(saved.get("selectedOptionIds").size()).isEqualTo(selected.size());assertThat(saved.get("selectedOptionId").isNull()).isTrue();
            student.send("PUT",base+"/answers/1",Map.of("selectedOptionIds",selected,"expectedRevision",0),409);
            student.send("PUT",base+"/answers/1",Map.of("selectedOptionIds",List.of(ids.get("B"),ids.get("B")),"expectedRevision",1),400);
            student.send("PUT",base+"/answers/1",Map.of("selectedOptionId",ids.get("A"),"selectedOptionIds",selected,"expectedRevision",1),400);
            var resumed=student.send("GET",questionPath,null,200);assertThat(resumed.get("selectedOptionIds").size()).isEqualTo(selected.size());
            student.send("POST",base+"/finalize",Map.of("abandon",false),200);drain();
            var result=student.send("GET",base+"/result",null,200);boolean exact=new HashSet<>(selectedCodes).equals(Set.of("B","C","D"));
            assertThat(result.get("totalScore").asDouble()).isEqualTo(exact?100:0);
            var review=student.send("GET",questionPath,null,200);assertThat(review.get("selectedOptionIds").size()).isEqualTo(selected.size());
            if(!selected.isEmpty())assertThat(review.get("correct").asBoolean()).isEqualTo(exact);
            student.send("PUT",base+"/answers/1",Map.of("selectedOptionIds",List.of(ids.get("A")),"expectedRevision",1),409);
        }
    }
    @Test void oldWorkbookKeysCanBeRefreshedWithoutLosingImagesOrOverwritingEdits()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");var scope=imageScope();var template=staff.send("GET","/staff/workbook-templates?examTypeId="+scope.type(),null,200).get(0);
        byte[] bytes;try(var book=new XSSFWorkbook(new ByteArrayInputStream(imageWorkbook(scope.topic())));var output=new ByteArrayOutputStream()){
            book.getSheetAt(0).getRow(1).getCell(8).setCellValue("A, B");book.write(output);bytes=output.toByteArray();}
        var metadata=Map.<String,Object>of("examTypeId",scope.type(),"templateVersionId",template.get("id").asString(),"sourceYear",2026,"sourceTitle","Refresh multi "+UUID.randomUUID(),"usageScope","PRACTICE");
        String batch=staff.simpleUpload(metadata,bytes,202).get("id").asString();drain();
        var candidate=staff.send("GET","/staff/workbook-imports/"+batch+"/candidates",null,200).get("items").get(0);String candidateId=candidate.get("id").asString();
        var old=(tools.jackson.databind.node.ObjectNode)candidate.get("extractedContent").deepCopy();old.put("answerType","SINGLE_CHOICE");for(var option:old.get("options"))((tools.jackson.databind.node.ObjectNode)option).put("correct",false);
        String originalImages=old.get("images").toString();
        jdbc.update("UPDATE import_candidate SET extracted_content=?::jsonb,validation_errors='[\"INVALID_ANSWER_KEY\",\"ANSWER_KEY_MISSING_OR_AMBIGUOUS\"]'::jsonb WHERE id=?",json.writeValueAsString(old),UUID.fromString(candidateId));
        var refreshed=staff.send("POST","/staff/workbook-imports/"+batch+"/refresh-answer-keys",Map.of("reason",REASON),200);assertThat(refreshed.get("updated").asInt()).isEqualTo(1);
        var current=staff.send("GET","/staff/workbook-imports/"+batch+"/candidates",null,200).get("items").get(0);
        assertThat(current.get("validationErrors").size()).isZero();assertThat(current.get("extractedContent").get("answerType").asString()).isEqualTo("MULTIPLE_CHOICE");assertThat(current.get("extractedContent").get("images").toString()).isEqualTo(originalImages);
        assertThat(staff.send("POST","/staff/workbook-imports/"+batch+"/refresh-answer-keys",Map.of("reason",REASON),200).get("updated").asInt()).isZero();
        var edited=(tools.jackson.databind.node.ObjectNode)current.get("extractedContent").deepCopy();edited.put("stemText","Edited by staff; preserve this");
        staff.send("PATCH","/staff/workbook-imports/"+batch+"/candidates/"+candidateId,Map.of("sourceItemCode","IMG1","topicId",scope.topic(),"difficulty","EASY","content",edited),200);
        assertThat(staff.send("POST","/staff/workbook-imports/"+batch+"/refresh-answer-keys",Map.of("reason",REASON),200).get("skippedEdited").asInt()).isEqualTo(1);
        staff.send("POST","/staff/workbook-imports/"+batch+"/save",Map.of("candidateIds",List.of(candidateId),"reason",REASON),200);
        assertThat(staff.send("POST","/staff/workbook-imports/"+batch+"/refresh-answer-keys",Map.of("reason",REASON),200).get("skippedSaved").asInt()).isEqualTo(1);
    }
    private record ImageScope(UUID type,UUID subtest,UUID topic){}
    private ImageScope imageScope(){
        UUID type=UUID.randomUUID(),subtest=UUID.randomUUID(),topic=UUID.randomUUID();
        jdbc.update("INSERT INTO exam_type(id,category_id,code,name) SELECT ?,category_id,?,'Image workbook test' FROM exam_type WHERE id=?",type,"IMG_"+type,DemoDataSeeder.id("UTBK:type"));
        jdbc.update("INSERT INTO subtest(id,exam_type_id,code,name) VALUES(?,?,'NUMERIK','Image subtest')",subtest,type);
        jdbc.update("INSERT INTO topic(id,subtest_id,name) VALUES(?,?,'Image topic')",topic,subtest);return new ImageScope(type,subtest,topic);
    }
    private byte[] imageWorkbook(UUID topic)throws Exception{
        try(var book=new XSSFWorkbook();var out=new ByteArrayOutputStream()){
            book.setWorkbookType(org.apache.poi.xssf.usermodel.XSSFWorkbookType.XLSM);var sheet=book.createSheet("NUMERIK");var header=sheet.createRow(0);
            for(int i=0;i<PoiWorkbookParser.HEADERS.size();i++)header.createCell(i).setCellValue(PoiWorkbookParser.HEADERS.get(i));
            var row=sheet.createRow(1);for(int i=0;i<PoiWorkbookParser.HEADERS.size();i++)row.createCell(i).setCellValue("");
            row.getCell(0).setCellValue("IMG1");row.getCell(1).setCellValue(topic.toString());row.getCell(4).setCellValue("Option B");row.getCell(8).setCellValue("A");row.getCell(10).setCellValue("EASY");
            var pixels=new java.awt.image.BufferedImage(4,4,java.awt.image.BufferedImage.TYPE_INT_RGB);var png=new ByteArrayOutputStream();javax.imageio.ImageIO.write(pixels,"png",png);
            int picture=book.addPicture(png.toByteArray(),org.apache.poi.ss.usermodel.Workbook.PICTURE_TYPE_PNG);var drawing=sheet.createDrawingPatriarch();
            for(int column:List.of(2,3,9)){var anchor=new org.apache.poi.xssf.usermodel.XSSFClientAnchor();anchor.setRow1(1);anchor.setCol1(column);anchor.setRow2(1);anchor.setCol2(column+1);drawing.createPicture(anchor,picture);}
            book.write(out);return out.toByteArray();
        }
    }
    @Test void simpleUploadMapsFrozenTemplateAndServesOwnedImagesWithoutExplanationLeak()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");var student=new Browser().register(null);var stranger=new Browser().register(null);var scope=imageScope();
        var templates=staff.send("GET","/staff/workbook-templates?examTypeId="+scope.type(),null,200);String template=templates.get(0).get("id").asString();
        assertThat(templates.get(0).get("sheets").get(0).get("subtestId").asString()).isEqualTo(scope.subtest().toString());
        staff.request("GET","/staff/workbook-templates/"+template+"/download",null,null,200);
        student.send("GET","/staff/workbook-templates?examTypeId="+scope.type(),null,403);
        var metadata=Map.<String,Object>of("examTypeId",scope.type(),"templateVersionId",template,"sourceYear",2026,"sourceTitle","Image source "+UUID.randomUUID(),"usageScope","PRACTICE");var bytes=imageWorkbook(scope.topic());
        var uploaded=staff.simpleUpload(metadata,bytes,202);String batch=uploaded.get("id").asString();
        assertThat(staff.simpleUpload(metadata,bytes,202).get("id").asString()).isEqualTo(batch);drain();
        var info=staff.send("GET","/staff/workbook-imports/"+batch,null,200);assertThat(info.get("inputFormat").asString()).isEqualTo("XLSM");assertThat(info.get("templateVersionId").asString()).isEqualTo(template);assertThat(info.get("status").asString()).isEqualTo("READY");
        var candidates=staff.send("GET","/staff/workbook-imports/"+batch+"/candidates",null,200);var images=candidates.get("items").get(0).get("extractedContent").get("images");assertThat(images.size()).isEqualTo(3);
        staff.request("GET","/staff/assets/"+images.get(0).get("fileId").asString(),null,null,200);student.request("GET","/staff/assets/"+images.get(0).get("fileId").asString(),null,null,403);
        var saved=staff.send("POST","/staff/workbook-imports/"+batch+"/save",Map.of("candidateIds",candidateIds(staff,batch),"reason",REASON),200);String question=saved.get(0).get("id").asString();
        assertThat(saved.get(0).get("content").get("images").size()).isEqualTo(3);staff.send("POST","/staff/questions/"+question+"/publish",null,200);
        approveSource(staff,jdbc.queryForObject("SELECT question_set_id FROM import_batch WHERE id=?",UUID.class,UUID.fromString(batch)));
        var session=exams.startPractice(student.email,UUID.randomUUID().toString(),new com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.StartPracticeRequest(scope.topic(),1));
        String path="/users/current/attempts/"+session.attemptId()+"/questions/1";var response=student.send("GET",path,null,200);assertThat(response.get("images").size()).isEqualTo(2);
        for(var image:response.get("images")){String url=image.get("url").asString().replace("/api/v1","");student.request("GET",url,null,null,200);stranger.request("GET",url,null,null,404);}
        UUID explanation=jdbc.queryForObject("SELECT id FROM question_asset WHERE question_version_id=? AND target='EXPLANATION'",UUID.class,UUID.fromString(saved.get(0).get("versionId").asString()));
        student.request("GET",path+"/assets/"+explanation,null,null,404);
        student.send("POST","/users/current/attempts/"+session.attemptId()+"/finalize",Map.of("abandon",false),200);drain();
        student.request("GET",path+"/assets/"+explanation,null,null,200);assertThat(student.send("GET",path,null,200).get("images").size()).isEqualTo(3);
        staff.send("POST","/staff/questions/"+question+"/versions",saved.get(0).get("content"),200);staff.send("POST","/staff/questions/"+question+"/publish",null,200);
        assertThat(student.send("GET",path,null,200).get("images").size()).isEqualTo(3);
    }
    @Test void frozenTemplateDoesNotChangeWithTaxonomyAndRejectsWrongSheetOrder()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");var scope=imageScope();UUID second=UUID.randomUUID();jdbc.update("INSERT INTO subtest(id,exam_type_id,code,name) VALUES(?,?,'SECOND','Second fixed sheet')",second,scope.type());
        var template=staff.send("GET","/staff/workbook-templates?examTypeId="+scope.type(),null,200).get(0);String id=template.get("id").asString();
        UUID extra=UUID.randomUUID();jdbc.update("INSERT INTO subtest(id,exam_type_id,code,name) VALUES(?,?,'EXTRA','New taxonomy')",extra,scope.type());
        assertThat(staff.send("GET","/staff/workbook-templates?examTypeId="+scope.type(),null,200).get(0).get("sheets").size()).isEqualTo(2);
        assertThatThrownBy(()->jdbc.update("UPDATE workbook_template_sheet SET sheet_name='CHANGED' WHERE version_id=?",UUID.fromString(id))).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        var metadata=Map.<String,Object>of("examTypeId",scope.type(),"templateVersionId",id,"sourceYear",2026,"sourceTitle","Wrong order "+UUID.randomUUID(),"usageScope","TRYOUT");
        String batch=staff.simpleUpload(metadata,workbook(List.of("SECOND","NUMERIK"),"Wrong sheet order",false),202).get("id").asString();drain();
        assertThat(staff.send("GET","/staff/workbook-imports/"+batch,null,200).get("errorCode").asString()).isEqualTo("SHEET_ORDER_MISMATCH");
        var invalid=new HashMap<>(metadata);invalid.put("examTypeId",DemoDataSeeder.id("CPNS:type"));staff.simpleUpload(invalid,imageWorkbook(scope.topic()),400);
    }
    @Test void withdrawalBlocksNewSelectionAndPreservesExistingSnapshot()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");var student=new Browser().register(null);
        UUID topic=UUID.randomUUID(),subtest=DemoDataSeeder.id("UTBK:subtest");
        jdbc.update("INSERT INTO topic(id,subtest_id,name) VALUES(?,?,'Revision topic')",topic,subtest);
        var ids=new ArrayList<String>();
        for(int i=0;i<5;i++){
            String id=staff.send("POST","/staff/questions",Map.of("subtestId",subtest,"topicId",topic,"sourceTitle","Revision source","sourceYear",2025,"usageScope",i==4?"TRYOUT":"PRACTICE","content",revisionContent()),201).get("id").asString();
            staff.send("POST","/staff/questions/"+id+"/publish",null,200);ids.add(id);
        }
        approveQuestions(staff,DemoDataSeeder.id("UTBK:type"),"PRACTICE",ids.subList(0,4));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM published_question_pool p WHERE p.topic_id=? AND question_usage_allowed(p.question_id,'PRACTICE')",Integer.class,topic)).isEqualTo(4);
        var attempt=exams.startPractice(student.email,UUID.randomUUID().toString(),new com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.StartPracticeRequest(topic,1));
        var snapshot=jdbc.queryForMap("SELECT question_id,question_version_id FROM attempt_item WHERE attempt_id=?",attempt.attemptId());
        String id=snapshot.get("question_id").toString();
        staff.send("POST","/staff/questions/"+id+"/versions",revisionContent(),200);
        staff.send("POST","/staff/questions/"+id+"/publish",null,200);
        var state=staff.send("GET","/staff/questions/"+id+"/publication",null,200);
        var request=Map.of("expectedPublishedVersionId",state.get("publishedVersionId").asString(),"expectedRevision",state.get("revision").asLong(),"reason",REASON);
        var withdrawn=staff.send("POST","/staff/questions/"+id+"/unpublish",request,200);
        assertThat(withdrawn.get("publicationStatus").asString()).isEqualTo("UNPUBLISHED");
        staff.send("POST","/staff/questions/"+id+"/unpublish",request,409);
        staff.send("POST","/staff/questions/"+id+"/publish",null,409);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM published_question_pool WHERE question_id=?",Integer.class,UUID.fromString(id))).isZero();
        assertThat(jdbc.queryForMap("SELECT question_id,question_version_id FROM attempt_item WHERE attempt_id=?",attempt.attemptId())).isEqualTo(snapshot);
        var nextStudent=new Browser().register(null);
        var next=exams.startPractice(nextStudent.email,UUID.randomUUID().toString(),new com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.StartPracticeRequest(topic,3));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM attempt_item WHERE attempt_id=? AND question_id IN (?,?)",Integer.class,next.attemptId(),UUID.fromString(id),UUID.fromString(ids.get(4)))).isZero();
        student.send("POST","/staff/questions/"+id+"/unpublish",request,403);
        staff.send("POST","/staff/questions/"+id+"/republish",Map.of("expectedPublishedVersionId",state.get("publishedVersionId").asString(),"expectedRevision",withdrawn.get("revision").asLong(),"reason",REASON),200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM published_question_pool WHERE question_id=?",Integer.class,UUID.fromString(id))).isEqualTo(1);
        var republished=revisions.publication(UUID.fromString(id));
        var concurrentRequest=new com.pasti_bisa.backend.modules.content.application.dto.StaffRevisionDtos.PublicationRequest(republished.publishedVersionId(),republished.revision(),REASON);
        try(var executor=java.util.concurrent.Executors.newFixedThreadPool(2)){
            java.util.concurrent.Callable<String> action=()->{try{revisions.unpublish(staff.email,UUID.fromString(id),concurrentRequest);return "OK";}catch(com.pasti_bisa.backend.shared.web.BusinessException e){return e.code();}};
            var results=executor.invokeAll(List.of(action,action));
            assertThat(List.of(results.get(0).get(),results.get(1).get())).containsExactlyInAnyOrder("OK","PUBLICATION_STALE");
        }
    }
    @Test void sourceUsageCannotBeBypassedThroughMembership()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");
        var sourceBody=Map.of("examTypeId",DemoDataSeeder.id("UTBK:type"),"code","SCOPE_"+UUID.randomUUID().toString().toUpperCase(Locale.ROOT),"sourceYear",2025,"title","Practice only source","reason",REASON,"usageScope","PRACTICE");
        var source=staff.send("POST","/staff/question-sets",sourceBody,201);
        assertThat(source.get("usageScope").asString()).isEqualTo("PRACTICE");
        staff.send("POST","/staff/question-sets/"+source.get("id").asString()+"/items",Map.of("questionId",DemoDataSeeder.id("UTBK:q:1"),"sourceItemCode","Q1","reason",REASON),409);
        var missing=new HashMap<String,Object>(sourceBody);missing.remove("usageScope");staff.send("POST","/staff/question-sets",missing,400);
        String batch=staff.upload(UUID.fromString(source.get("id").asString()),mapping(DemoDataSeeder.id("UTBK:subtest")),workbook(List.of("NUMERIK"),"Practice scope",false),202).get("id").asString();
        drain();var saved=staff.send("POST","/staff/workbook-imports/"+batch+"/save",Map.of("candidateIds",candidateIds(staff,batch),"reason",REASON),200);
        for(var item:saved){UUID id=UUID.fromString(item.get("id").asString());assertThat(jdbc.queryForObject("SELECT usage_scope FROM question WHERE id=?",String.class,id)).isEqualTo("PRACTICE");}
    }
    @Test void candidateFiltersQueueAndRetryPreserveReviewedRows()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");UUID source=source(staff);
        String batch=staff.upload(source,mapping(DemoDataSeeder.id("UTBK:subtest")),workbook(List.of("NUMERIK"),"Filter case",true),202).get("id").asString();drain();
        var invalid=staff.send("GET","/staff/workbook-imports/"+batch+"/candidates?validationStatus=INVALID&saveStatus=UNSAVED",null,200);
        assertThat(invalid.get("total").asInt()).isEqualTo(1);assertThat(invalid.get("summary").get("validCount").asInt()).isEqualTo(5);
        var valid=staff.send("GET","/staff/workbook-imports/"+batch+"/candidates?validationStatus=VALID&limit=1",null,200);
        staff.send("POST","/staff/workbook-imports/"+batch+"/save",Map.of("candidateIds",List.of(valid.get("items").get(0).get("id").asString()),"reason",REASON),200);
        assertThat(staff.send("GET","/staff/workbook-imports/"+batch+"/candidates?saveStatus=SAVED",null,200).get("total").asInt()).isEqualTo(1);
        staff.send("GET","/staff/workbook-imports/"+batch+"/candidates?validationStatus=UNKNOWN",null,400);
        var queue=staff.send("GET","/staff/action-queue?actionCode=CANDIDATE_INVALID&limit=100",null,200);
        assertThat(queue.get("items").toString()).contains(batch);
        jdbc.update("UPDATE import_batch SET status='FAILED',error_code='WORKBOOK_EXTRACTION_FAILED' WHERE id=?",UUID.fromString(batch));
        jdbc.update("UPDATE job SET status='FAILED' WHERE dedup_key=?","import:"+batch);
        staff.send("POST","/staff/workbook-imports/"+batch+"/retry",Map.of("reason",REASON),409);
        staff.send("POST","/staff/imports/"+batch+"/retry",Map.of("reason",REASON),409);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM import_candidate WHERE batch_id=?",Integer.class,UUID.fromString(batch))).isEqualTo(6);
    }
    @Test void workbookRetryReusesJobAndRejectsInvalidFiles()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");
        String batch=staff.upload(source(staff),mapping(DemoDataSeeder.id("UTBK:subtest")),new byte[]{'P','K',3,4,0,0},202).get("id").asString();drain();
        staff.send("POST","/staff/workbook-imports/"+batch+"/retry",Map.of("reason",REASON),409);
        jdbc.update("UPDATE import_batch SET error_code='WORKBOOK_EXTRACTION_FAILED' WHERE id=?",UUID.fromString(batch));
        var retry=staff.send("POST","/staff/workbook-imports/"+batch+"/retry",Map.of("reason",REASON),200);
        assertThat(retry.get("status").asString()).isEqualTo("QUEUED");
        staff.send("POST","/staff/workbook-imports/"+batch+"/retry",Map.of("reason",REASON),409);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM job WHERE dedup_key=?",Integer.class,"import:"+batch)).isEqualTo(1);drain();
    }
    @Test void workbookSheetsSavePublishAndGenerateDifferentFrozenSessions()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");var admin=new Browser().register("PLATFORM_ADMIN");var student=new Browser().register(null);
        UUID source=source(staff),subtest=DemoDataSeeder.id("UTBK:subtest"),second=UUID.randomUUID();UUID blueprint=null;
        jdbc.update("INSERT INTO subtest(id,exam_type_id,code,name) VALUES (?,?,?,'Workbook second subtest')",second,DemoDataSeeder.id("UTBK:type"),"WB_"+second.toString().substring(0,8));
        try{
            var bytes=workbook(List.of("NUMERIK","SECOND"),"Soal pertama",false);
            var mappings=List.<Map<String,Object>>of(Map.of("sheetName","NUMERIK","subtestId",subtest),Map.of("sheetName","SECOND","subtestId",second));
            String batch=staff.upload(source,mappings,bytes,202).get("id").asString();
            assertThat(staff.upload(source,mappings,bytes,202).get("id").asString()).isEqualTo(batch);
            String canonical=mappings.stream().sorted(java.util.Comparator.comparing(m->m.get("sheetName").toString())).map(m->m.get("sheetName").toString().length()+":"+m.get("sheetName")+":"+m.get("subtestId")).collect(java.util.stream.Collectors.joining("|"));
            jdbc.update("UPDATE import_batch SET mapping_hash=? WHERE id=?",ExamService.hash("null|"+canonical),UUID.fromString(batch));
            assertThat(staff.upload(source,mappings,bytes,202).get("id").asString()).isEqualTo(batch);
            drain();var info=staff.send("GET","/staff/workbook-imports/"+batch,null,200);
            assertThat(info.get("status").asString()).isEqualTo("READY");assertThat(info.get("candidateCount").asInt()).isEqualTo(12);assertThat(info.get("sheets").size()).isEqualTo(2);
            var download=staff.request("GET","/staff/imports/"+batch+"/source",null,null,200);
            assertThat(download.headers().firstValue("Content-Type").orElseThrow()).contains("spreadsheetml");
            var saved=staff.send("POST","/staff/workbook-imports/"+batch+"/save",Map.of("candidateIds",candidateIds(staff,batch),"reason",REASON),200);
            assertThat(saved.size()).isEqualTo(12);
            for(var question:saved)staff.send("POST","/staff/questions/"+question.get("id").asString()+"/publish",null,200);
            approveSource(staff,admin,source);
            assertThat(staff.send("GET","/staff/question-sets/"+source,null,200).get("publishedCount").asInt()).isEqualTo(12);
            assertThat(staff.send("GET","/staff/question-sets/"+source+"/items?limit=5",null,200).get("total").asInt()).isEqualTo(12);
            assertThat(staff.send("GET","/staff/workbook-imports?questionSetId="+source,null,200).get("total").asInt()).isEqualTo(1);
            assertThat(staff.send("GET","/staff/question-sets/"+source+"/template-mapping",null,200).size()).isEqualTo(2);
            UUID reusedSource=source(staff);
            staff.send("POST","/staff/question-sets/"+reusedSource+"/items",Map.of("questionId",saved.get(0).get("id").asString(),"sourceItemCode","REUSED_Q1","reason",REASON),200);
            assertThat(staff.send("GET","/staff/question-sets/"+reusedSource,null,200).get("questionCount").asInt()).isEqualTo(1);
            staff.send("POST","/staff/question-sets/"+reusedSource+"/items",Map.of("questionId",DemoDataSeeder.id("CPNS:q:1"),"sourceItemCode","WRONG_TYPE","reason",REASON),409);
            staff.send("GET","/staff/imports/"+batch+"/candidates",null,409);
            var template=staff.request("GET","/staff/question-sets/"+source+"/template",null,null,200);
            try(var book=new XSSFWorkbook(new ByteArrayInputStream(template.body()))){assertThat(book.getSheet("NUMERIK")).isNotNull();}
            admin.send("GET","/admin/question-sets/"+source,null,200);admin.send("GET","/staff/workbook-imports/"+batch,null,403);
            student.send("GET","/staff/workbook-imports/"+batch,null,403);
            blueprint=UUID.fromString(admin.send("POST","/admin/blueprints",Map.of("examTypeId",DemoDataSeeder.id("UTBK:type"),"code","WB_"+UUID.randomUUID().toString().toUpperCase(Locale.ROOT),"title","Workbook tryout","reason",REASON),201).get("id").asString());
            var section=Map.of("subtestId",subtest,"questionCount",2,"questionSetIds",List.of(source),"difficultyQuotas",List.of(Map.of("difficulty","EASY","count",1),Map.of("difficulty","MEDIUM","count",1)),"repeatPolicy","NEVER_SEEN");
            var version=admin.send("POST","/admin/blueprints/"+blueprint+"/versions",Map.of("durationSeconds",600,"scoringPolicyId",DemoDataSeeder.id("policy"),"sections",List.of(section),"reason",REASON),201);
            assertThat(version.get("ready").asBoolean()).isTrue();String versionId=version.get("id").asString();
            var publish=json.createObjectNode().putNull("expectedActiveVersionId").put("reason",REASON);
            admin.send("POST","/admin/blueprints/"+blueprint+"/versions/"+versionId+"/publish",publish,200);
            var first=student.send("POST","/attempts",Map.of("tryoutId",blueprint),200);String firstId=first.get("attemptId").asString();
            var frozen=jdbc.queryForList("SELECT question_version_id FROM attempt_item WHERE attempt_id=? ORDER BY position",UUID.class,UUID.fromString(firstId));
            var difficulty=jdbc.queryForList("SELECT v.difficulty FROM attempt_item i JOIN question_version v ON v.id=i.question_version_id WHERE i.attempt_id=? ORDER BY v.difficulty",String.class,UUID.fromString(firstId));
            assertThat(difficulty).containsExactly("EASY","MEDIUM");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM attempt_item i JOIN question_set_item s ON s.question_id=i.question_id WHERE i.attempt_id=? AND s.question_set_id=?",Long.class,UUID.fromString(firstId),source)).isEqualTo(2);
            student.send("POST","/users/current/attempts/"+firstId+"/finalize",Map.of(),200);drain();
            var next=student.send("POST","/attempts",Map.of("tryoutId",blueprint),200);String nextId=next.get("attemptId").asString();
            var secondVersions=jdbc.queryForList("SELECT question_version_id FROM attempt_item WHERE attempt_id=?",UUID.class,UUID.fromString(nextId));
            assertThat(secondVersions).doesNotContainAnyElementsOf(frozen);
            assertThat(student.send("POST","/attempts",Map.of("tryoutId",blueprint),200).get("attemptId").asString()).isEqualTo(nextId);
            student.send("POST","/users/current/attempts/"+nextId+"/finalize",Map.of(),200);drain();
            var corrected=workbook(List.of("NUMERIK","SECOND"),"Soal pertama diperbaiki",false);
            String correction=staff.upload(source,mappings,corrected,202).get("id").asString();drain();
            var revisions=staff.send("POST","/staff/workbook-imports/"+correction+"/save",Map.of("candidateIds",candidateIds(staff,correction),"reason",REASON),200);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM question_set_item WHERE question_set_id=?",Long.class,source)).isEqualTo(12);
            assertThat(revisions).anySatisfy(q->assertThat(q.get("version").asInt()).isEqualTo(2));
            assertThat(jdbc.queryForList("SELECT question_version_id FROM attempt_item WHERE attempt_id=? ORDER BY position",UUID.class,UUID.fromString(firstId))).isEqualTo(frozen);
            assertThatThrownBy(()->jdbc.update("DELETE FROM blueprint_section_source WHERE section_id IN (SELECT id FROM blueprint_section WHERE blueprint_version_id=?)",UUID.fromString(versionId))).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
            long sourceRevision=staff.send("GET","/staff/question-sets/"+source,null,200).get("revision").asLong();
            var archivedSource=staff.send("PATCH","/staff/question-sets/"+source+"/status",Map.of("status","ARCHIVED","reason",REASON,"expectedRevision",sourceRevision),200);
            assertThat(archivedSource.get("revision").asLong()).isEqualTo(sourceRevision+1);
            assertThat(staff.send("PATCH","/staff/question-sets/"+source+"/status",Map.of("status","ACTIVE","reason",REASON,"expectedRevision",sourceRevision),409).get("code").asString()).isEqualTo("SOURCE_STATUS_STALE");
            assertThat(student.send("GET","/tryouts/"+blueprint,null,200).get("ready").asBoolean()).isFalse();
        }finally{
            if(blueprint!=null)jdbc.update("UPDATE blueprint SET status='ARCHIVED' WHERE id=?",blueprint);
            jdbc.update("UPDATE subtest SET active=false WHERE id=?",second);
        }
    }
    @Test void invalidRowsRemainStagedAndCanBeCorrectedBeforeSave()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");UUID source=source(staff);
        String batch=staff.upload(source,mapping(DemoDataSeeder.id("UTBK:subtest")),workbook(List.of("NUMERIK"),"Soal",true),202).get("id").asString();drain();
        var page=staff.send("GET","/staff/workbook-imports/"+batch+"/candidates",null,200);var candidate=page.get("items").get(0);String id=candidate.get("id").asString();
        assertThat(candidate.get("validationErrors").toString()).contains("FORMULA_NOT_ALLOWED");
        staff.send("POST","/staff/workbook-imports/"+batch+"/save",Map.of("candidateIds",List.of(id),"reason",REASON),409);
        var correction=json.createObjectNode().put("sourceItemCode","Q1").put("difficulty","EASY").putNull("topicId");
        var content=correction.putObject("content");content.put("stemText","Pertanyaan yang diperbaiki").put("explanation","Penjelasan benar").put("shuffleAllowed",false);
        var options=content.putArray("options");options.addObject().put("code","A").put("text","Benar").put("correct",true).put("weight",1);options.addObject().put("code","B").put("text","Salah").put("correct",false).put("weight",0);
        assertThat(staff.send("PATCH","/staff/workbook-imports/"+batch+"/candidates/"+id,correction,200).get("validationErrors").isEmpty()).isTrue();
        staff.send("POST","/staff/workbook-imports/"+batch+"/save",Map.of("candidateIds",List.of(id),"reason",REASON),200);
    }
    @Test void staleRevisionsRollbackWholeSaveAndCrossExamMappingsAreRejected()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");UUID source=source(staff);var mappings=mapping(DemoDataSeeder.id("UTBK:subtest"));
        byte[] bytes=workbook(List.of("NUMERIK"),"Original",false);
        staff.upload(source,mapping(DemoDataSeeder.id("CPNS:subtest")),bytes,409);
        String initial=staff.upload(source,mappings,bytes,202).get("id").asString();drain();
        var saved=staff.send("POST","/staff/workbook-imports/"+initial+"/save",Map.of("candidateIds",candidateIds(staff,initial),"reason",REASON),200);
        String blocked=staff.upload(source,mappings,workbook(List.of("NUMERIK"),"Staged while master is draft",false),202).get("id").asString();drain();
        var blockedRow=staff.send("GET","/staff/workbook-imports/"+blocked+"/candidates",null,200).get("items").get(0);
        assertThat(blockedRow.get("validationErrors").toString()).contains("QUESTION_HAS_DRAFT");
        for(var q:saved)staff.send("POST","/staff/questions/"+q.get("id").asString()+"/publish",null,200);
        var correction=json.createObjectNode().put("sourceItemCode",blockedRow.get("sourceItemCode").asString()).put("difficulty",blockedRow.get("difficulty").asString()).putNull("topicId");
        correction.set("content",blockedRow.get("extractedContent"));String blockedId=blockedRow.get("id").asString();
        staff.send("PATCH","/staff/workbook-imports/"+blocked+"/candidates/"+blockedId,correction,200);
        assertThat(staff.send("POST","/staff/workbook-imports/"+blocked+"/save",Map.of("candidateIds",List.of(blockedId),"reason",REASON),409).get("code").asString()).isEqualTo("CANDIDATE_STALE");
        String first=staff.upload(source,mappings,workbook(List.of("NUMERIK"),"Correction A",false),202).get("id").asString();
        String second=staff.upload(source,mappings,workbook(List.of("NUMERIK"),"Correction B",false),202).get("id").asString();drain();
        staff.send("POST","/staff/workbook-imports/"+first+"/save",Map.of("candidateIds",candidateIds(staff,first),"reason",REASON),200);
        var failure=staff.send("POST","/staff/workbook-imports/"+second+"/save",Map.of("candidateIds",candidateIds(staff,second),"reason",REASON),409);
        assertThat(failure.get("code").asString()).isEqualTo("CANDIDATE_STALE");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM import_candidate WHERE batch_id=? AND resolved_version_id IS NOT NULL",Long.class,UUID.fromString(second))).isZero();
    }
    @Test void malformedWorkbookFailsWithSafeCodeAndNoAutomaticRetryLoop()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");UUID source=source(staff);
        String batch=staff.upload(source,mapping(DemoDataSeeder.id("UTBK:subtest")),new byte[]{'P','K',3,4,1,2,3},202).get("id").asString();drain();
        var result=staff.send("GET","/staff/workbook-imports/"+batch,null,200);
        assertThat(result.get("status").asString()).isEqualTo("FAILED");assertThat(result.get("errorCode").asString()).isEqualTo("INVALID_WORKBOOK");assertThat(result.get("jobStatus").asString()).isEqualTo("FAILED");
        assertThat(jdbc.queryForObject("SELECT retry_count FROM job WHERE dedup_key=?",Integer.class,"import:"+batch)).isEqualTo(1);
    }
}
