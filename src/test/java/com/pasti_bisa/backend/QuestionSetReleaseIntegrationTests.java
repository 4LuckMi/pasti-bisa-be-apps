package com.pasti_bisa.backend;

import java.net.*;
import java.net.http.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.content.adapter.out.demo.DemoDataSeeder;
import static org.assertj.core.api.Assertions.*;

@ActiveProfiles("demo")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class QuestionSetReleaseIntegrationTests {
    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    static final String REASON="Verify immutable question source approval";

    private class Browser {
        final HttpClient client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build();
        String csrf,email;UUID id;
        JsonNode send(String method,String path,Object body,int expected)throws Exception{
            var request=HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/v1"+path));
            if(csrf!=null)request.header("X-CSRF-TOKEN",csrf);
            if(path.equals("/staff/questions/bulk-publish"))request.header("Idempotency-Key",UUID.randomUUID().toString());
            byte[] encoded=body==null?null:json.writeValueAsBytes(body);
            if(encoded!=null)request.header("Content-Type","application/json");
            var response=client.send(request.method(method,encoded==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofByteArray(encoded)).build(),HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).as(method+" "+path+" "+response.body()).isEqualTo(expected);
            return response.body().isBlank()?null:json.readTree(response.body());
        }
        Browser register(String role)throws Exception{
            csrf=send("GET","/csrf",null,200).get("token").asString();email="release-"+UUID.randomUUID()+"@example.com";
            var result=send("POST","/auth/register",Map.of("email",email,"displayName","Release Test","password","ReleaseVerify123!"),201);
            id=UUID.fromString(result.get("user").get("id").asString());
            if(role!=null){jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,?)",id,role);send("POST","/auth/login",Map.of("email",email,"password","ReleaseVerify123!"),200);}
            return this;
        }
    }

    private Map<String,Object> content(String label){return Map.of(
        "stemText","Release question "+label,
        "options",List.of(Map.of("code","A","text","Correct","correct",true,"weight",1),Map.of("code","B","text","Wrong","correct",false,"weight",0)),
        "explanation","Release explanation "+label,"shuffleAllowed",false);
    }
    private JsonNode createQuestion(Browser staff,String label)throws Exception{
        return staff.send("POST","/staff/questions",Map.of("subtestId",DemoDataSeeder.id("UTBK:subtest"),
            "topicId",DemoDataSeeder.id("UTBK:topic"),"sourceTitle","Release fixture","sourceYear",2026,
            "usageScope","PRACTICE","content",content(label)),201);
    }

    @Test void staffBuildsSnapshotAdminApprovesAndNewQuestionVersionDoesNotMutateIt()throws Exception{
        var staff=new Browser().register("QUESTION_STAFF");var admin=new Browser().register("PLATFORM_ADMIN");var student=new Browser().register(null);
        UUID source=UUID.fromString(staff.send("POST","/staff/question-sets",Map.of("examTypeId",DemoDataSeeder.id("UTBK:type"),
            "code","REL_"+UUID.randomUUID().toString().replace("-","").toUpperCase(Locale.ROOT),"sourceYear",2026,
            "title","Release source "+UUID.randomUUID(),"usageScope","PRACTICE","reason",REASON),201).get("id").asString());
        var questions=List.of(createQuestion(staff,"A"),createQuestion(staff,"B"),createQuestion(staff,"C"));
        var bulkItems=new ArrayList<Map<String,Object>>();
        for(int index=0;index<questions.size();index++){
            var question=questions.get(index);staff.send("POST","/staff/question-sets/"+source+"/items",Map.of(
                "questionId",question.get("id").asString(),"sourceItemCode","REL-Q"+(index+1),"reason",REASON),200);
            bulkItems.add(Map.of("questionId",question.get("id").asString(),"expectedVersionId",question.get("versionId").asString(),"expectedRevision",0));
        }
        staff.send("POST","/staff/questions/bulk-publish",Map.of("items",bulkItems,"reason",REASON),200);
        student.send("GET","/catalog/question-sets/"+source+"?mode=PRACTICE",null,404);

        var selected=List.of(questions.get(0).get("id").asString(),questions.get(1).get("id").asString());
        var preview=staff.send("POST","/staff/question-sets/"+source+"/releases/preview",Map.of("questionIds",selected),200);
        assertThat(preview.get("eligibleCount").asInt()).isEqualTo(2);
        staff.send("POST","/staff/question-sets/"+source+"/releases",Map.of("questionIds",List.of(UUID.randomUUID()),"reason",REASON),409);
        var draft=staff.send("POST","/staff/question-sets/"+source+"/releases",Map.of("questionIds",selected,"reason",REASON),201);
        String firstRelease=draft.get("id").asString();
        var submitted=staff.send("POST","/staff/question-sets/"+source+"/releases/"+firstRelease+"/submit",Map.of("expectedRevision",0,"reason",REASON),200);
        assertThat(submitted.get("status").asString()).isEqualTo("SUBMITTED");
        staff.send("POST","/admin/question-set-releases/"+firstRelease+"/approve",Map.of("expectedRevision",1,"reason",REASON),403);
        var approved=admin.send("POST","/admin/question-set-releases/"+firstRelease+"/approve",Map.of("expectedRevision",1,"reason",REASON),200);
        assertThat(approved.get("status").asString()).isEqualTo("APPROVED");
        assertThat(student.send("GET","/catalog/question-sets/"+source+"?mode=PRACTICE",null,200).get("source").get("questionCount").asInt()).isEqualTo(2);

        UUID firstQuestion=UUID.fromString(questions.get(0).get("id").asString());
        UUID pinned=jdbc.queryForObject("SELECT question_version_id FROM question_set_release_item WHERE release_id=? AND question_id=?",UUID.class,UUID.fromString(firstRelease),firstQuestion);
        var revised=staff.send("POST","/staff/questions/"+firstQuestion+"/versions",content("A revised"),200);
        staff.send("POST","/staff/questions/"+firstQuestion+"/publish",null,200);
        assertThat(revised.get("versionId").asText()).isNotEqualTo(pinned.toString());
        assertThat(jdbc.queryForObject("SELECT version_id FROM distributable_question_pool WHERE question_set_id=? AND question_id=?",UUID.class,source,firstQuestion)).isEqualTo(pinned);

        var secondSelection=List.of(firstQuestion.toString(),questions.get(2).get("id").asString());
        var secondDraft=staff.send("POST","/staff/question-sets/"+source+"/releases",Map.of("questionIds",secondSelection,"reason",REASON),201);
        String secondRelease=secondDraft.get("id").asString();
        staff.send("POST","/staff/question-sets/"+source+"/releases/"+secondRelease+"/submit",Map.of("expectedRevision",0,"reason",REASON),200);
        admin.send("POST","/admin/question-set-releases/"+secondRelease+"/approve",Map.of("expectedRevision",1,"reason",REASON),200);
        assertThat(jdbc.queryForObject("SELECT status FROM question_set_release WHERE id=?",String.class,UUID.fromString(firstRelease))).isEqualTo("SUPERSEDED");
        assertThat(jdbc.queryForObject("SELECT version_id FROM distributable_question_pool WHERE question_set_id=? AND question_id=?",UUID.class,source,firstQuestion))
            .isEqualTo(UUID.fromString(revised.get("versionId").asString()));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_event WHERE entity_type='QUESTION_SET_RELEASE' AND entity_id IN (?,?)",Long.class,UUID.fromString(firstRelease),UUID.fromString(secondRelease))).isGreaterThanOrEqualTo(6);

        var rejectedDraft=staff.send("POST","/staff/question-sets/"+source+"/releases",Map.of("questionIds",selected,"reason",REASON),201);
        String rejectedRelease=rejectedDraft.get("id").asString();
        staff.send("POST","/staff/question-sets/"+source+"/releases/"+rejectedRelease+"/submit",Map.of("expectedRevision",0,"reason",REASON),200);
        admin.send("POST","/admin/question-set-releases/"+rejectedRelease+"/reject",Map.of("expectedRevision",1,"reason",REASON),200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM question_publishing_metric WHERE metric_name='release_rejection' AND dimensions->>'releaseId'=?",Long.class,rejectedRelease)).isEqualTo(1);
    }
}
