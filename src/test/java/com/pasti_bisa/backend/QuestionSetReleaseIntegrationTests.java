package com.pasti_bisa.backend;

import java.net.*;
import java.net.http.*;
import java.util.*;
import org.junit.jupiter.api.AfterEach;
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
            if(path.equals("/staff/questions/bulk-publish")||path.endsWith("/attempts"))request.header("Idempotency-Key",UUID.randomUUID().toString());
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

    private JsonNode publication(Browser admin, UUID source, boolean published, int expected) throws Exception {
        String path = "/admin/question-sets/" + source;
        long revision = admin.send("GET", path + "/availability", null, 200).get("source").get("revision").asLong();
        return admin.send("PATCH", path + "/publication",
                Map.of("published", published, "expectedRevision", revision, "reason", REASON), expected);
    }

    private void assertHidden(Browser student, UUID source, UUID topic) throws Exception {
        for (String mode : List.of("PRACTICE", "TRYOUT")) {
            student.send("GET", "/catalog/question-sets/" + source + "?mode=" + mode, null, 404);
            student.send("POST", "/question-sets/" + source + "/attempts", Map.of("mode", mode), 404);
        }
        student.send("POST", "/practice/attempts", Map.of("topicId", topic, "questionCount", 1), 409);
        assertThat(student.send("GET", "/practice/topics/" + topic, null, 200).get("questionCount").asInt()).isZero();
    }

    @Test
    void approvedSourceStaysHiddenUntilAdminPublishesIt() throws Exception {
        var staff = new Browser().register("QUESTION_STAFF");
        var admin = new Browser().register("PLATFORM_ADMIN");
        var student = new Browser().register(null);
        // Topik tersendiri supaya hitungannya tidak bercampur dengan soal demo.
        UUID topic = UUID.randomUUID();
        jdbc.update("INSERT INTO topic(id,subtest_id,name) VALUES(?,?,?)", topic, DemoDataSeeder.id("UTBK:subtest"), "Topik " + topic);
        UUID source = UUID.fromString(staff.send("POST", "/staff/question-sets", Map.of(
                "examTypeId", DemoDataSeeder.id("UTBK:type"),
                "code", "PUB_" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT),
                "sourceYear", 2026, "title", "Publication source " + topic, "usageScope", "BOTH", "reason", REASON), 201).get("id").asString());
        var question = staff.send("POST", "/staff/questions", Map.of("subtestId", DemoDataSeeder.id("UTBK:subtest"),
                "topicId", topic, "sourceTitle", "Publication fixture", "sourceYear", 2026,
                "usageScope", "BOTH", "content", content("publication " + topic)), 201).get("id").asString();
        staff.send("POST", "/staff/question-sets/" + source + "/items",
                Map.of("questionId", question, "sourceItemCode", "PUB-Q1", "reason", REASON), 200);
        staff.send("POST", "/staff/questions/" + question + "/publish", null, 200);
        assertThat(publication(admin, source, true, 409).get("code").asString()).isEqualTo("SOURCE_NOT_APPROVED");

        String releases = "/staff/question-sets/" + source + "/releases";
        String release = staff.send("POST", releases, Map.of("questionIds", List.of(question), "reason", REASON), 201).get("id").asString();
        staff.send("POST", releases + "/" + release + "/submit", Map.of("expectedRevision", 0, "reason", REASON), 200);
        admin.send("POST", "/admin/question-set-releases/" + release + "/approve", Map.of("expectedRevision", 1, "reason", REASON), 200);

        assertHidden(student, source, topic);
        var hidden = admin.send("GET", "/admin/question-sets/" + source + "/availability", null, 200);
        assertThat(hidden.get("source").get("publishedCount").asInt()).isEqualTo(1);
        assertThat(hidden.get("visibleInPracticeCatalog").asBoolean()).isFalse();

        String publicationPath = "/admin/question-sets/" + source + "/publication";
        var request = Map.of("published", true, "expectedRevision", hidden.get("source").get("revision").asLong(), "reason", REASON);
        staff.send("PATCH", publicationPath, request, 403);
        student.send("PATCH", publicationPath, request, 403);
        assertThat(publication(admin, source, true, 200).get("visibleInPracticeCatalog").asBoolean()).isTrue();
        assertThat(admin.send("PATCH", publicationPath, request, 409).get("code").asString()).isEqualTo("SOURCE_STATUS_STALE");
        assertThat(student.send("GET", "/practice/topics/" + topic, null, 200).get("questionCount").asInt()).isEqualTo(1);
        new Browser().register(null).send("POST", "/question-sets/" + source + "/attempts", Map.of("mode", "PRACTICE", "questionCount", 1), 200);
        new Browser().register(null).send("POST", "/practice/attempts", Map.of("topicId", topic, "questionCount", 1), 200);

        publication(admin, source, false, 200);
        assertHidden(student, source, topic);
        assertThat(jdbc.queryForList("SELECT action FROM audit_event WHERE entity_id=? AND entity_type='QUESTION_SET' ORDER BY occurred_at",
                String.class, source)).containsSubsequence("QUESTION_SOURCE_PUBLISHED", "QUESTION_SOURCE_UNPUBLISHED");

        // Arsip lalu aktif kembali oleh staff tidak boleh membuka lagi sumber yang pernah terbit.
        publication(admin, source, true, 200);
        for (String status : List.of("ARCHIVED", "ACTIVE")) {
            staff.send("PATCH", "/staff/question-sets/" + source + "/status", Map.of("status", status, "reason", REASON), 200);
        }
        assertHidden(student, source, topic);
    }

    // Database dipakai bersama kelas test lain: subtes tambahan tidak boleh tertinggal aktif.
    @AfterEach
    void deactivateMappingSubtests() {
        jdbc.update("UPDATE subtest SET active=false WHERE code LIKE 'MAP@_%' ESCAPE '@'");
    }

    @Test
    void adminMapsPracticeQuestionsAndStudentPicksUpToThatNumber() throws Exception {
        var staff = new Browser().register("QUESTION_STAFF");
        var admin = new Browser().register("PLATFORM_ADMIN");
        UUID source = UUID.fromString(staff.send("POST", "/staff/question-sets", Map.of(
                "examTypeId", DemoDataSeeder.id("UTBK:type"),
                "code", "MAP_" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT),
                "sourceYear", 2026, "title", "Mapped source " + UUID.randomUUID(), "usageScope", "PRACTICE", "reason", REASON), 201).get("id").asString());
        UUID mapped = DemoDataSeeder.id("UTBK:subtest");
        UUID other = UUID.randomUUID();
        jdbc.update("INSERT INTO subtest(id,exam_type_id,code,name) VALUES(?,?,?,?)", other, DemoDataSeeder.id("UTBK:type"),
                "MAP_" + other.toString().substring(0, 8), "Subtes " + other);
        var questions = new ArrayList<String>();
        for (UUID subtest : List.of(mapped, mapped, mapped, other)) {
            String id = staff.send("POST", "/staff/questions", Map.of("subtestId", subtest, "sourceTitle", "Mapping fixture",
                    "sourceYear", 2026, "usageScope", "PRACTICE", "content", content("mapping " + UUID.randomUUID())), 201).get("id").asString();
            staff.send("POST", "/staff/question-sets/" + source + "/items",
                    Map.of("questionId", id, "sourceItemCode", "MAP-Q" + (questions.size() + 1), "reason", REASON), 200);
            staff.send("POST", "/staff/questions/" + id + "/publish", null, 200);
            questions.add(id);
        }
        String releases = "/staff/question-sets/" + source + "/releases";
        String release = staff.send("POST", releases, Map.of("questionIds", questions, "reason", REASON), 201).get("id").asString();
        staff.send("POST", releases + "/" + release + "/submit", Map.of("expectedRevision", 0, "reason", REASON), 200);
        admin.send("POST", "/admin/question-set-releases/" + release + "/approve", Map.of("expectedRevision", 1, "reason", REASON), 200);

        assertThat(mapping(admin, source, true, Map.of(mapped, 4), 409).get("code").asString()).isEqualTo("PRACTICE_STOCK_CHANGED");
        assertThat(mapping(admin, source, true, Map.of(mapped, 0), 400).get("code").asString()).isEqualTo("INVALID_PRACTICE_SECTIONS");
        assertThat(mapping(admin, source, false, Map.of(mapped, 1), 400).get("code").asString()).isEqualTo("INVALID_PRACTICE_SECTIONS");
        assertThat(mapping(admin, source, true, Map.of(mapped, 2, other, 0), 200).get("source").get("practiceConfigured").asBoolean()).isTrue();

        String catalog = "/catalog/question-sets/" + source + "?mode=PRACTICE";
        var detail = new Browser().register(null).send("GET", catalog, null, 200);
        assertThat(detail.get("source").get("questionCount").asInt()).isEqualTo(2);
        assertThat(detail.get("maxPracticeQuestionCount").asInt()).isEqualTo(2);
        assertThat(detail.get("sections")).hasSize(1);
        String attempts = "/question-sets/" + source + "/attempts";
        new Browser().register(null).send("POST", attempts, Map.of("mode", "PRACTICE", "questionCount", 3), 409);
        new Browser().register(null).send("POST", attempts, Map.of("mode", "PRACTICE", "questionCount", 1), 200);

        // Mengubah jumlah pada sumber yang sudah terbit, lalu menerbitkan ulang tanpa kehilangan pengaturan.
        mapping(admin, source, true, Map.of(mapped, 3, other, 1), 200);
        publication(admin, source, false, 200);
        publication(admin, source, true, 200);
        assertThat(new Browser().register(null).send("GET", catalog, null, 200).get("maxPracticeQuestionCount").asInt()).isEqualTo(4);
        assertThat(jdbc.queryForList("SELECT action FROM audit_event WHERE entity_id=? AND entity_type='QUESTION_SET' ORDER BY occurred_at",
                String.class, source)).containsSubsequence("QUESTION_SOURCE_PUBLISHED", "QUESTION_SOURCE_PRACTICE_CHANGED", "QUESTION_SOURCE_UNPUBLISHED");
    }

    private JsonNode mapping(Browser admin, UUID source, boolean published, Map<UUID, Integer> counts, int expected) throws Exception {
        String path = "/admin/question-sets/" + source;
        long revision = admin.send("GET", path + "/availability", null, 200).get("source").get("revision").asLong();
        var sections = counts.entrySet().stream()
                .map(entry -> Map.of("subtestId", entry.getKey(), "questionCount", entry.getValue())).toList();
        return admin.send("PATCH", path + "/publication", Map.of("published", published, "practiceSections", sections,
                "expectedRevision", revision, "reason", REASON), expected);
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
        student.send("GET","/catalog/question-sets/"+source+"?mode=PRACTICE",null,404);
        publication(admin,source,true,200);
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
