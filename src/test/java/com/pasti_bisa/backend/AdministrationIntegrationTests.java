package com.pasti_bisa.backend;

import java.net.*;
import java.net.http.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.content.adapter.out.demo.DemoDataSeeder;
import com.pasti_bisa.backend.modules.exam.application.ExamService;
import static org.assertj.core.api.Assertions.*;

@ActiveProfiles("demo")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AdministrationIntegrationTests {
    @LocalServerPort int port;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired ExamService exams;
    Browser admin;
    private class Browser {
        final HttpClient client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build();
        String csrf,email;UUID id;
        JsonNode send(String method,String path,String body,int expected) throws Exception { return send(method,path,body,expected,null); }
        JsonNode send(String method,String path,String body,int expected,String key) throws Exception {
            var request=HttpRequest.newBuilder(URI.create("http://localhost:"+port+path));
            if(csrf!=null) request.header("X-CSRF-TOKEN",csrf);
            if(key!=null) request.header("Idempotency-Key",key);
            if(body!=null) request.header("Content-Type","application/json");
            var response=client.send(request.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).as(method+" "+path+" "+response.body()).isEqualTo(expected);
            assertThat(response.headers().firstValue("X-Request-ID")).isPresent();
            return response.body().isBlank()?null:json.readTree(response.body());
        }
        Browser register() throws Exception {
            csrf=send("GET","/api/v1/csrf",null,200).get("token").asString();email="internal-verify-"+UUID.randomUUID()+"@example.com";
            var response=send("POST","/api/v1/auth/register",json.writeValueAsString(Map.of("email",email,"displayName","Internal API Test","password","InternalVerify123!")),201);
            id=UUID.fromString(response.get("user").get("id").asString());return this;
        }
        void login() throws Exception {
            csrf=send("GET","/api/v1/csrf",null,200).get("token").asString();
            send("POST","/api/v1/auth/login",json.writeValueAsString(Map.of("email",email,"password","InternalVerify123!")),200);
        }
    }
    @BeforeAll void bootstrapTestAdmin() throws Exception {
        admin=new Browser().register();jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'PLATFORM_ADMIN')",admin.id);admin.login();
    }
    private UUID demo(String key) { return DemoDataSeeder.id(key); }
    private String body(Object value) { return json.writeValueAsString(value); }
    private String reason() { return "{\"reason\":\"Integration verification\"}"; }
    private JsonNode policy(String code) throws Exception { return admin.send("POST","/api/v1/admin/scoring-policies",body(Map.of("code",code,"method","BINARY","scale",100,"rules",Map.of("correctPoints",1,"wrongPoints",0,"emptyPoints",0),"reason","Scoring policy deletion fixture")),201); }
    private Map<String,Object> content(String stem) {
        return Map.of("stemText",stem,"options",List.of(Map.of("code","A","text","2","correct",true,"weight",1),Map.of("code","B","text","3","correct",false,"weight",0)),"explanation","One plus one equals two.","shuffleAllowed",false);
    }
    @Test void roleBoundariesLastAdminAndRevokedSessions() throws Exception {
        Browser student=new Browser().register();Browser staff=new Browser().register();
        admin.send("PUT","/api/v1/admin/users/"+staff.id+"/roles",body(Map.of("roles",List.of("QUESTION_STAFF"),"reason","Assign test staff")),200);
        staff.send("GET","/api/v1/users/current",null,401);staff.login();
        for(String path:List.of("/api/v1/admin/users","/api/v1/admin/orders","/api/v1/admin/roles","/api/v1/admin/audit","/api/v1/admin/dashboard")) {
            student.send("GET",path,null,403);staff.send("GET",path,null,403);
        }
        student.send("GET","/api/v1/staff/question-bank",null,403);admin.send("GET","/api/v1/staff/question-bank",null,403);
        staff.send("GET","/api/v1/staff/question-bank",null,200);
        assertThat(admin.send("PATCH","/api/v1/admin/users/"+admin.id+"/status","{\"status\":\"SUSPENDED\",\"reason\":\"Last admin guard\"}",409).get("code").asString()).isEqualTo("LAST_ACTIVE_ADMIN");
        admin.send("PUT","/api/v1/admin/users/"+admin.id+"/roles","{\"roles\":[\"CUSTOMER\"],\"reason\":\"Last admin guard\"}",409);
        admin.send("PATCH","/api/v1/admin/users/"+student.id+"/status","{\"status\":\"SUSPENDED\",\"reason\":\"Test suspension\"}",200);
        student.send("GET","/api/v1/users/current",null,401);
        admin.send("PATCH","/api/v1/admin/users/"+student.id+"/status","{\"status\":\"ACTIVE\",\"reason\":\"Test restoration\"}",200);
        student.send("GET","/api/v1/users/current",null,401);student.login();student.send("GET","/api/v1/users/current",null,200);
        var detail=admin.send("GET","/api/v1/admin/users/"+student.id+"?reason=Support-check",null,200);
        assertThat(detail.toString()).doesNotContain("password_hash","passwordHash","auth_revision","provider_subject");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_event WHERE entity_id=? AND action='USER_SUPPORT_VIEWED' AND request_id IS NOT NULL",Long.class,student.id)).isEqualTo(1);
        admin.send("GET","/api/v1/admin/users?offset=-1",null,400);admin.send("GET","/api/v1/admin/users?limit=101",null,400);
        admin.send("GET","/api/v1/admin/users/not-a-uuid?reason=Support",null,400);
    }
    @Test void internalAccountIsSsoOnlyAndAudited() throws Exception {
        String email="new-staff-"+UUID.randomUUID()+"@example.com";
        var account=admin.send("POST","/api/v1/admin/users",body(Map.of("email",email,"displayName","New test staff","roles",List.of("QUESTION_STAFF"),"reason","Provision test internal account")),201);
        assertThat(account.get("userType").asString()).isEqualTo("INTERNAL");
        assertThat(account.get("roles").toString()).isEqualTo("[\"QUESTION_STAFF\"]");
        assertThat(jdbc.queryForObject("SELECT password_hash FROM app_user WHERE email_canonical=?",String.class,email)).isNull();
        admin.send("POST","/api/v1/admin/users",body(Map.of("email",email,"displayName","Duplicate","roles",List.of("QUESTION_STAFF"),"reason","Duplicate verification")),409);
        admin.send("POST","/api/v1/admin/users",body(Map.of("email","bad@example.com","displayName","Invalid","roles",List.of("CUSTOMER"),"reason","Invalid role test")),400);
        assertThat(admin.send("GET","/api/v1/admin/roles",null,200)).hasSize(3);
    }
    @Test void concurrentStatusChangesCannotSuspendBothAdmins() throws Exception {
        Browser second=new Browser().register();
        admin.send("PUT","/api/v1/admin/users/"+second.id+"/roles","{\"roles\":[\"PLATFORM_ADMIN\"],\"reason\":\"Concurrent guard fixture\"}",200);second.login();
        java.util.function.Function<Browser,Integer> suspend=browser->{
            try {
                var request=HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/v1/admin/users/"+browser.id+"/status"))
                    .header("X-CSRF-TOKEN",browser.csrf).header("Content-Type","application/json")
                    .method("PATCH",HttpRequest.BodyPublishers.ofString("{\"status\":\"SUSPENDED\",\"reason\":\"Concurrent last admin check\"}")).build();
                return browser.client.send(request,HttpResponse.BodyHandlers.ofString()).statusCode();
            } catch(Exception e) { throw new RuntimeException(e); }
        };
        var first=java.util.concurrent.CompletableFuture.supplyAsync(()->suspend.apply(admin));
        var other=java.util.concurrent.CompletableFuture.supplyAsync(()->suspend.apply(second));
        int firstStatus=first.get(),secondStatus=other.get();assertThat(List.of(firstStatus,secondStatus)).containsExactlyInAnyOrder(200,409);
        if(firstStatus==200) {
            second.send("PATCH","/api/v1/admin/users/"+admin.id+"/status","{\"status\":\"ACTIVE\",\"reason\":\"Restore test administrator\"}",200);admin.login();
        }
        admin.send("PUT","/api/v1/admin/users/"+second.id+"/roles","{\"roles\":[\"CUSTOMER\"],\"reason\":\"Remove temporary test admin role\"}",200);
    }
    @Test void staffSearchDraftRevisionAndImmutablePublishedVersion() throws Exception {
        Browser staff=new Browser().register();jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'QUESTION_STAFF')",staff.id);staff.login();
        var taxonomy=staff.send("GET","/api/v1/staff/taxonomy",null,200);var scope=taxonomy.get(0);
        String subtest=scope.get("subtestId").asString(),topic=scope.get("topicId").asString();
        var created=staff.send("POST","/api/v1/staff/questions",body(Map.of("subtestId",subtest,"topicId",topic,"sourceTitle","Integration source unique","sourceYear",2026,"content",content("What is one plus one?"))),201);
        String id=created.get("id").asString(),version=created.get("versionId").asString();
        String root="/api/v1/staff/questions/"+id;
        var draft=staff.send("GET",root+"/draft",null,200);assertThat(draft.get("revision").asLong()).isZero();
        staff.send("PUT",root+"/draft",body(Map.of("expectedVersionId",version,"content",content("Missing revision"),"reason","Validation test")),400);
        staff.send("PUT",root+"/draft",body(Map.of("expectedVersionId",version,"expectedRevision",0,"content",Map.of("stemText","Null option","options",Arrays.asList(null,Map.of("code","B","text","3","correct",false,"weight",0)),"shuffleAllowed",false),"reason","Validation test")),400);
        String update=body(Map.of("expectedVersionId",version,"expectedRevision",0,"content",content("Edited one plus one?"),"reason","Fix draft wording"));
        assertThat(staff.send("PUT",root+"/draft",update,200).get("revision").asLong()).isEqualTo(1);
        staff.send("PUT",root+"/draft",update,409);
        staff.send("POST",root+"/publish",null,200);
        staff.send("PUT",root+"/draft",body(Map.of("expectedVersionId",version,"expectedRevision",1,"content",content("Must not overwrite"),"reason","Immutable verification")),409);
        staff.send("POST",root+"/versions",body(content("Next draft version")),200);
        var old=staff.send("GET",root+"/versions/"+version,null,200);
        assertThat(old.get("content").get("stemText").asString()).isEqualTo("Edited one plus one?");
        assertThat(staff.send("GET",root+"/versions",null,200)).hasSize(2);
        var results=staff.send("GET","/api/v1/staff/question-bank?subtestId="+subtest+"&topicId="+topic+"&sourceYear=2026&status=DRAFT&search=Integration%20source%20unique&limit=10",null,200);
        assertThat(results.get("total").asLong()).isEqualTo(1);assertThat(results.get("items").get(0).get("id").asString()).isEqualTo(id);
        staff.send("POST",root+"/archive",null,200);
        assertThat(staff.send("GET","/api/v1/staff/question-bank?status=ARCHIVED&search="+created.get("code").asString(),null,200).get("total").asLong()).isEqualTo(1);
        staff.send("GET","/api/v1/staff/dashboard",null,200);staff.send("GET","/api/v1/staff/import-history",null,200);staff.send("GET","/api/v1/staff/audit",null,200);staff.send("GET","/api/v1/staff/pool-requirements",null,200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_event WHERE entity_id=? AND action='QUESTION_DRAFT_UPDATED' AND request_id IS NOT NULL",Long.class,UUID.fromString(id))).isEqualTo(1);
    }
    @Test void taxonomyPriceAndBlueprintVersioningProtectOldSnapshots() throws Exception {
        var taxonomy=admin.send("GET","/api/v1/admin/taxonomy",null,200);
        assertThat(taxonomy.get("examTypes").toString()).doesNotContain("\"DEMO\"","Tes Numerik Contoh");
        var productScopes=jdbc.queryForList("""
            SELECT c.code||':'||e.code||':'||s.code
            FROM exam_category c JOIN exam_type e ON e.category_id=c.id AND e.active
            JOIN subtest s ON s.exam_type_id=e.id AND s.active
            WHERE c.active AND e.code<>'DEMO'
            """,String.class);
        assertThat(productScopes).contains(
            "UTBK:SNBT:PU","UTBK:SNBT:PPU","UTBK:SNBT:PBM","UTBK:SNBT:PK",
            "UTBK:SNBT:LBI","UTBK:SNBT:LBE","UTBK:SNBT:PM",
            "CPNS:SKD:TWK","CPNS:SKD:TIU","CPNS:SKD:TKP",
            "KEDINASAN:SKD:TWK","KEDINASAN:SKD:TIU","KEDINASAN:SKD:TKP","KEDINASAN:SKD:BING",
            "SEKOLAH:TKA_SMA:BAHASA_INDONESIA","SEKOLAH:TKA_SMA:MATEMATIKA","SEKOLAH:TKA_SMA:BAHASA_INGGRIS",
            "SEKOLAH:TKA_SMP:MATEMATIKA_SMP","SEKOLAH:TKA_SD:MATEMATIKA_SD","SEKOLAH:TKA_SMA_MIPA:FISIKA","SEKOLAH:TKA_SMA_IPS:EKONOMI")
            .doesNotContain("SEKOLAH:SMA_XII:MATEMATIKA");
        assertThat(admin.send("GET","/api/v1/admin/blueprints?search=DEMO_TRYOUT",null,200).get("total").asLong()).isZero();
        assertThat(admin.send("GET","/api/v1/admin/scoring-policies?search=DEMO_BINARY",null,200).get("total").asLong()).isZero();
        // Demo IDs are stable, avoiding dependence on list order.
        UUID typeId=jdbc.queryForObject("SELECT exam_type_id FROM blueprint WHERE id=?",UUID.class,demo("UTBK:blueprint"));
        UUID subtest=jdbc.queryForObject("SELECT subtest_id FROM blueprint_section WHERE blueprint_version_id=(SELECT active_version_id FROM blueprint WHERE id=?) LIMIT 1",UUID.class,demo("UTBK:blueprint"));
        String code="VERIFY_"+UUID.randomUUID().toString().replace("-","").toUpperCase();
        var policy=admin.send("POST","/api/v1/admin/scoring-policies",body(Map.of("code",code,"method","BINARY","scale",100,"rules",Map.of("correctPoints",1,"wrongPoints",0,"emptyPoints",0),"reason","Integration scoring policy")),201);
        var master=admin.send("POST","/api/v1/admin/blueprints",body(Map.of("examTypeId",typeId,"code",code,"title","Integration tryout","reason","Create test blueprint")),201);
        String id=master.get("id").asString();
        var insufficient=admin.send("POST","/api/v1/admin/blueprints/"+id+"/versions",body(Map.of("durationSeconds",600,"scoringPolicyId",policy.get("id").asString(),"sections",List.of(Map.of("subtestId",subtest,"questionCount",500)),"reason","Insufficient stock test")),201);
        assertThat(insufficient.get("ready").asBoolean()).isFalse();
        admin.send("POST","/api/v1/admin/blueprints/"+id+"/versions/"+insufficient.get("id").asString()+"/publish",reason(),409);
        var version=admin.send("POST","/api/v1/admin/blueprints/"+id+"/versions",body(Map.of("durationSeconds",600,"scoringPolicyId",policy.get("id").asString(),"sections",List.of(Map.of("subtestId",subtest,"questionCount",2)),"reason","Ready stock test")),201);
        String versionId=version.get("id").asString();assertThat(version.get("ready").asBoolean()).isTrue();
        admin.send("POST","/api/v1/admin/blueprints/"+id+"/versions/"+versionId+"/publish",reason(),200);
        Browser student=new Browser().register();var attempt=student.send("POST","/api/v1/attempts",body(Map.of("tryoutId",id)),200,UUID.randomUUID().toString());
        var next=admin.send("POST","/api/v1/admin/blueprints/"+id+"/versions",body(Map.of("durationSeconds",1200,"scoringPolicyId",policy.get("id").asString(),"sections",List.of(Map.of("subtestId",subtest,"questionCount",3)),"reason","New composition")),201);
        admin.send("POST","/api/v1/admin/blueprints/"+id+"/versions/"+next.get("id").asString()+"/publish",reason(),409);
        admin.send("POST","/api/v1/admin/blueprints/"+id+"/versions/"+next.get("id").asString()+"/publish",body(Map.of("expectedActiveVersionId",versionId,"reason","Publish version two")),200);
        var session=student.send("GET","/api/v1/users/current/attempts/"+attempt.get("attemptId").asString(),null,200);
        assertThat(session.get("questions")).hasSize(2);
        assertThat(jdbc.queryForObject("SELECT blueprint_version_id FROM attempt WHERE id=?",UUID.class,UUID.fromString(attempt.get("attemptId").asString()))).isEqualTo(UUID.fromString(versionId));
        var planBody=Map.of("code",code,"name","Integration premium","months",1,"amountMinor",39000,"currency","IDR","benefits",Map.of("fullLeaderboard",true),"reason","Price revision test");
        var plan=admin.send("POST","/api/v1/admin/plans",body(planBody),201);
        var changed=new HashMap<String,Object>(planBody);changed.put("amountMinor",49000);
        var newer=admin.send("POST","/api/v1/admin/plans/"+plan.get("id").asString()+"/versions",body(changed),201);
        assertThat(newer.get("revision").asInt()).isEqualTo(2);
        var oldPlan=admin.send("GET","/api/v1/admin/plans/"+plan.get("id").asString(),null,200);
        assertThat(oldPlan.get("amountMinor").asLong()).isEqualTo(39000);assertThat(oldPlan.get("active").asBoolean()).isFalse();
        admin.send("PATCH","/api/v1/admin/plans/"+plan.get("id").asString()+"/availability","{\"active\":true,\"reason\":\"Old revision must not sell\"}",409);
        String topicId=demo("UTBK:topic").toString();
        // Hierarchy cannot be moved after creation, even when it has no FK consumers yet.
        UUID otherSubtest=jdbc.queryForObject("SELECT subtest_id FROM topic WHERE id=?",UUID.class,demo("CPNS:topic"));
        String topicCode=jdbc.queryForObject("SELECT code FROM topic WHERE id=?",String.class,demo("UTBK:topic"));
        admin.send("PATCH","/api/v1/admin/topics/"+topicId,body(Map.of("subtestId",otherSubtest,"code",topicCode,"name","Wrong scope","active",true,"reason","Cross-scope test")),409);
        long revision=admin.send("GET","/api/v1/admin/blueprints/"+id,null,200).get("blueprint").get("revision").asLong();
        admin.send("PATCH","/api/v1/admin/blueprints/"+id+"/status",body(Map.of("status","ARCHIVED","reason","Hide test catalog from independent demo fixtures","expectedRevision",revision)),200);
    }
    @Test void previewVisibilityStatusRevisionAndCatalogIdempotency() throws Exception {
        String code="CAT_"+UUID.randomUUID().toString().replace("-","").toUpperCase();
        var create=Map.of("examTypeId",demo("UTBK:type"),"code",code,"title","Admin safety "+code,"reason","Verify catalog safety");
        String createKey=UUID.randomUUID().toString();
        var master=admin.send("POST","/api/v1/admin/blueprints",body(create),201,createKey);String id=master.get("id").asString();
        assertThat(admin.send("POST","/api/v1/admin/blueprints",body(create),201,createKey)).isEqualTo(master);
        var changed=new HashMap<String,Object>(create);changed.put("title","Different");
        admin.send("POST","/api/v1/admin/blueprints",body(changed),409,createKey);
        var hidden=admin.send("GET","/api/v1/admin/blueprints/"+id+"/visibility",null,200);
        assertThat(hidden.get("visibleInCatalog").asBoolean()).isFalse();
        assertThat(hidden.get("reasons").toString()).contains("NO_ACTIVE_VERSION");
        var composition=new HashMap<String,Object>();composition.put("durationSeconds",600);composition.put("scoringPolicyId",demo("policy"));
        composition.put("sections",List.of(Map.of("subtestId",demo("UTBK:subtest"),"questionCount",2,"repeatPolicy","RECYCLE_OLDEST")));
        long before=jdbc.queryForObject("SELECT count(*) FROM blueprint_version WHERE blueprint_id=?",Long.class,UUID.fromString(id));
        var preview=admin.send("POST","/api/v1/admin/blueprints/"+id+"/preview-readiness",body(composition),200);
        assertThat(preview.get("ready").asBoolean()).isTrue();
        assertThat(preview.get("validationIssues").isEmpty()).isTrue();
        assertThat(preview.get("sections").get(0).get("difficultyReadiness").size()).isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM blueprint_version WHERE blueprint_id=?",Long.class,UUID.fromString(id))).isEqualTo(before);
        var invalidComposition=new HashMap<String,Object>(composition);
        invalidComposition.put("sections",List.of(Map.of("subtestId",demo("UTBK:subtest"),"questionCount",2,
                "difficultyQuotas",List.of(Map.of("difficulty","EASY","count",1)),"repeatPolicy","RECYCLE_OLDEST")));
        var invalidPreview=admin.send("POST","/api/v1/admin/blueprints/"+id+"/preview-readiness",body(invalidComposition),200);
        assertThat(invalidPreview.get("ready").asBoolean()).isFalse();
        assertThat(invalidPreview.get("validationIssues").toString()).contains("DIFFICULTY_TOTAL_MISMATCH");
        invalidComposition.put("reason","Reject mismatched difficulty total");
        var invalidVersion=admin.send("POST","/api/v1/admin/blueprints/"+id+"/versions",body(invalidComposition),400,UUID.randomUUID().toString());
        assertThat(invalidVersion.get("code").asString()).isEqualTo("INVALID_DIFFICULTY_ALLOCATION");
        assertThat(invalidVersion.get("fieldErrors").has("sections[0].difficultyQuotas")).isTrue();
        composition.put("reason","Verify safe version creation");String versionKey=UUID.randomUUID().toString();
        var version=admin.send("POST","/api/v1/admin/blueprints/"+id+"/versions",body(composition),201,versionKey);
        assertThat(admin.send("POST","/api/v1/admin/blueprints/"+id+"/versions",body(composition),201,versionKey)).isEqualTo(version);
        assertThat(version.get("scoringPolicy").get("code").asString()).isEqualTo("DEMO_BINARY");
        assertThat(version.get("sections").get(0).get("available").asLong()).isEqualTo(preview.get("sections").get(0).get("available").asLong());
        var published=admin.send("POST","/api/v1/admin/blueprints/"+id+"/versions/"+version.get("id").asString()+"/publish",reason(),200);
        var visible=admin.send("GET","/api/v1/admin/blueprints/"+id+"/visibility",null,200);
        assertThat(visible.get("visibleInCatalog").asBoolean()).isTrue();assertThat(visible.get("globalPoolReady").asBoolean()).isTrue();
        assertThat(visible.get("personallyChecked").asBoolean()).isFalse();
        String statusPath="/api/v1/admin/blueprints/"+id+"/status";
        admin.send("PATCH",statusPath,body(Map.of("status","ARCHIVED","reason","Missing token")),400);
        admin.send("PATCH",statusPath,body(Map.of("status","ARCHIVED","reason","Stale view","expectedRevision",master.get("revision").asLong())),409);
        var archived=admin.send("PATCH",statusPath,body(Map.of("status","ARCHIVED","reason","Archive fixture","expectedRevision",published.get("blueprint").get("revision").asLong())),200);
        assertThat(archived.get("blueprint").get("revision").asLong()).isGreaterThan(published.get("blueprint").get("revision").asLong());
        UUID source=UUID.randomUUID(),automatic=UUID.randomUUID();
        jdbc.update("INSERT INTO question_set(id,exam_type_id,code,source_year,title) VALUES(?,?,?,2026,'Internal source fixture')",source,demo("UTBK:type"),"SRC_"+source);
        jdbc.update("INSERT INTO blueprint(id,exam_type_id,code,title,source_question_set_id) VALUES(?,?,?,'Internal source session',?)",automatic,demo("UTBK:type"),"AUTO_"+automatic,source);
        assertThat(admin.send("GET","/api/v1/admin/blueprints?search=AUTO_"+automatic,null,200).get("total").asInt()).isZero();
        admin.send("GET","/api/v1/admin/blueprints/"+automatic,null,404);
        new Browser().register().send("GET","/api/v1/admin/blueprints/"+id+"/visibility",null,403);
    }
    @Test void adminQuestionSourceAvailabilityUsesRevisionAuditAndPreservesExistingAttempt() throws Exception {
        UUID source=demo("UTBK:source"),blueprint=null;
        jdbc.update("UPDATE question_set SET status='ACTIVE' WHERE id=? AND status<>'ACTIVE'",source);
        try {
            var initial=admin.send("GET","/api/v1/admin/question-sets/"+source+"/availability",null,200);
            assertThat(initial.get("source").get("status").asString()).isEqualTo("ACTIVE");
            assertThat(initial.get("source").get("publishedCount").asLong()).isPositive();
            assertThat(initial.get("visibleInPracticeCatalog").asBoolean()).isTrue();
            assertThat(initial.get("warnings").toString()).contains("AFFECTS_PRACTICE_CATALOG");

            String code="SOURCE_AVAIL_"+UUID.randomUUID().toString().replace("-","").toUpperCase(Locale.ROOT);
            var master=admin.send("POST","/api/v1/admin/blueprints",body(Map.of(
                    "examTypeId",demo("UTBK:type"),"code",code,"title","Source availability fixture","reason","Create source availability fixture")),201);
            blueprint=UUID.fromString(master.get("id").asString());
            var version=admin.send("POST","/api/v1/admin/blueprints/"+blueprint+"/versions",body(Map.of(
                    "durationSeconds",600,"scoringPolicyId",demo("policy"),"sections",List.of(Map.of(
                            "subtestId",demo("UTBK:subtest"),"questionCount",2,"questionSetIds",List.of(source))),
                    "reason","Reference source from active tryout")),201);
            admin.send("POST","/api/v1/admin/blueprints/"+blueprint+"/versions/"+version.get("id").asString()+"/publish",reason(),200);

            Browser student=new Browser().register();
            var attempt=student.send("POST","/api/v1/attempts",body(Map.of("tryoutId",blueprint)),200,UUID.randomUUID().toString());
            var impact=admin.send("GET","/api/v1/admin/question-sets/"+source+"/availability",null,200);
            assertThat(impact.get("referencingActiveTryoutCount").asLong()).isEqualTo(1);
            assertThat(impact.get("warnings").toString()).contains("AFFECTS_ACTIVE_TRYOUTS");
            long baseline=impact.get("source").get("revision").asLong();
            String mutation=body(Map.of("status","ARCHIVED","expectedRevision",baseline,"reason","Concurrent source availability verification"));
            java.util.function.Supplier<HttpResponse<String>> archive=()->{
                try {
                    var request=HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/v1/admin/question-sets/"+source+"/status"))
                            .header("X-CSRF-TOKEN",admin.csrf).header("Content-Type","application/json")
                            .method("PATCH",HttpRequest.BodyPublishers.ofString(mutation)).build();
                    return admin.client.send(request,HttpResponse.BodyHandlers.ofString());
                } catch(Exception exception) { throw new RuntimeException(exception); }
            };
            var first=java.util.concurrent.CompletableFuture.supplyAsync(archive);
            var second=java.util.concurrent.CompletableFuture.supplyAsync(archive);
            var responses=List.of(first.get(),second.get());
            assertThat(responses.stream().map(HttpResponse::statusCode).toList()).containsExactlyInAnyOrder(200,409);
            var stale=responses.stream().filter(response->response.statusCode()==409).findFirst().orElseThrow();
            assertThat(json.readTree(stale.body()).get("code").asString()).isEqualTo("SOURCE_STATUS_STALE");

            var archived=admin.send("GET","/api/v1/admin/question-sets/"+source+"/availability",null,200);
            assertThat(archived.get("source").get("status").asString()).isEqualTo("ARCHIVED");
            assertThat(archived.get("source").get("revision").asLong()).isEqualTo(baseline+1);
            assertThat(archived.get("visibleInPracticeCatalog").asBoolean()).isFalse();
            assertThat(student.send("GET","/api/v1/catalog/question-sets?mode=PRACTICE&search="+URLEncoder.encode("Sumber Contoh UTBK",java.nio.charset.StandardCharsets.UTF_8),null,200).get("items")).isEmpty();
            assertThat(admin.send("GET","/api/v1/admin/blueprints/"+blueprint+"/visibility",null,200).get("globalPoolReady").asBoolean()).isFalse();
            assertThat(student.send("GET","/api/v1/users/current/attempts/"+attempt.get("attemptId").asString(),null,200).get("questions")).hasSize(2);

            Browser staff=new Browser().register();jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'QUESTION_STAFF')",staff.id);staff.login();
            staff.send("GET","/api/v1/admin/question-sets/"+source+"/availability",null,403);
            student.send("PATCH","/api/v1/admin/question-sets/"+source+"/status",body(Map.of(
                    "status","ACTIVE","expectedRevision",archived.get("source").get("revision").asLong(),"reason","Unauthorized restoration")),403);

            admin.send("PATCH","/api/v1/admin/question-sets/"+source+"/status",body(Map.of(
                    "status","ACTIVE","expectedRevision",archived.get("source").get("revision").asLong(),"reason","Restore source after availability verification")),200);
            // Mengaktifkan kembali sumber tidak menerbitkannya lagi ke siswa.
            assertThat(admin.send("GET","/api/v1/admin/question-sets/"+source+"/availability",null,200)
                    .get("source").get("publishedToStudents").asBoolean()).isFalse();
            var audit=jdbc.queryForMap("""
                SELECT reason,request_id,before_redacted::text AS before_state,after_redacted::text AS after_state
                FROM audit_event WHERE entity_id=? AND entity_type='QUESTION_SET' AND action='QUESTION_SOURCE_STATUS_CHANGED'
                ORDER BY occurred_at DESC LIMIT 1
                """,source);
            assertThat(audit.get("reason")).isEqualTo("Restore source after availability verification");
            assertThat(audit.get("request_id")).isNotNull();
            assertThat(audit.get("before_state").toString()).contains("ARCHIVED");
            assertThat(audit.get("after_state").toString()).contains("ACTIVE");
        } finally {
            jdbc.update("UPDATE question_set SET status='ACTIVE',student_published_at=now() WHERE id=?",source);
            if(blueprint!=null)jdbc.update("UPDATE blueprint SET status='ARCHIVED' WHERE id=?",blueprint);
        }
    }
    @Test void financeReadAndRefundRequestsNeverFakeGatewaySuccess() throws Exception {
        Browser buyer=new Browser().register();UUID planId=UUID.randomUUID(),order=UUID.randomUUID();
        jdbc.update("INSERT INTO plan(id,code,family_code,name,months,amount_minor,currency,benefits) VALUES(?,?,?,'Finance test',1,50000,'IDR','{}')",planId,"FIN-"+planId,"FIN-"+planId);
        jdbc.update("INSERT INTO purchase_order(id,user_id,plan_id,amount_minor,currency,status,idempotency_key,plan_code_snapshot,months_snapshot,benefits_snapshot) VALUES(?,?,?,50000,'IDR','PAID',?,'FINANCE_TEST',1,'{}')",order,buyer.id,planId,UUID.randomUUID().toString());
        admin.send("GET","/api/v1/admin/orders?userId="+buyer.id,null,200);
        admin.send("POST","/api/v1/admin/orders/"+order+"/reconcile",reason(),503);
        String key=UUID.randomUUID().toString();String request="{\"amountMinor\":30000,\"reason\":\"Test partial refund\"}";
        var refund=admin.send("POST","/api/v1/admin/orders/"+order+"/refunds",request,202,key);
        assertThat(refund.get("status").asString()).isEqualTo("PENDING_PROVIDER");
        assertThat(admin.send("POST","/api/v1/admin/orders/"+order+"/refunds",request,202,key).get("id").asString()).isEqualTo(refund.get("id").asString());
        admin.send("POST","/api/v1/admin/orders/"+order+"/refunds","{\"amountMinor\":25000,\"reason\":\"Excess\"}",409,UUID.randomUUID().toString());
        admin.send("POST","/api/v1/admin/orders/"+order+"/refunds","{\"amountMinor\":20000,\"reason\":\"Changed request\"}",409,key);
        assertThat(jdbc.queryForObject("SELECT status FROM purchase_order WHERE id=?",String.class,order)).isEqualTo("PAID");
        assertThat(admin.send("GET","/api/v1/admin/orders/"+order,null,200).get("refunds")).hasSize(1);
        var dashboard=admin.send("GET","/api/v1/admin/dashboard",null,200);assertThat(dashboard.get("paymentProviderConfigured").asBoolean()).isFalse();
        for(var revenue:dashboard.get("revenue")) if(revenue.get("currency").asString().equals("IDR")) assertThat(revenue.get("refundedMinor").asLong()).isZero();
        admin.send("GET","/api/v1/admin/subscriptions",null,200);admin.send("GET","/api/v1/admin/jobs",null,200);admin.send("GET","/api/v1/admin/audit?limit=1",null,200);
    }
    @Test void initialAssessmentUsesTwelvePublishedMasterQuestionsAndCanOnlyCompleteOnce() throws Exception {
        Browser staff=new Browser().register();jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'QUESTION_STAFF')",staff.id);staff.login();
        var scope=staff.send("GET","/api/v1/staff/taxonomy",null,200).get(0);
        String subtest=scope.get("subtestId").asString(),topic=scope.get("topicId").asString();
        String marker="Assessment "+UUID.randomUUID();var versionIds=new ArrayList<String>();var questionIds=new ArrayList<String>();
        String sourceId=staff.send("POST","/api/v1/staff/question-sets",body(Map.of(
            "examTypeId",scope.get("examTypeId").asString(),"code","ASSESSMENT_"+UUID.randomUUID().toString().replace("-","").toUpperCase(Locale.ROOT),
            "usageScope","BOTH","sourceYear",2026,"title",marker,"reason","Assessment approval fixture")),201).get("id").asString();
        for(int index=1;index<=12;index++){
            var created=staff.send("POST","/api/v1/staff/questions",body(Map.of(
                "subtestId",subtest,"topicId",topic,"sourceTitle",marker,"sourceYear",2026,
                "content",content(marker+" question "+index))),201);
            questionIds.add(created.get("id").asString());
            staff.send("POST","/api/v1/staff/question-sets/"+sourceId+"/items",body(Map.of(
                "questionId",created.get("id").asString(),"sourceItemCode","ASSESSMENT-Q"+index,"reason","Assessment approval fixture")),200);
            staff.send("POST","/api/v1/staff/questions/"+created.get("id").asString()+"/publish",null,200);
            versionIds.add(created.get("versionId").asString());
        }
        var release=staff.send("POST","/api/v1/staff/question-sets/"+sourceId+"/releases",body(Map.of(
            "questionIds",questionIds,"reason","Submit assessment questions for distribution")),201);
        staff.send("POST","/api/v1/staff/question-sets/"+sourceId+"/releases/"+release.get("id").asString()+"/submit",body(Map.of(
            "expectedRevision",release.get("revision").asLong(),"reason","Submit assessment questions for distribution")),200);
        admin.send("POST","/api/v1/admin/question-set-releases/"+release.get("id").asString()+"/approve",body(Map.of(
            "expectedRevision",1,"reason","Approve assessment question collection")),200);
        admin.send("GET","/api/v1/staff/initial-assessments/question-options?limit=20",null,403);
        var options=staff.send("GET","/api/v1/staff/initial-assessments/question-options?search="+URLEncoder.encode(marker,java.nio.charset.StandardCharsets.UTF_8)+"&limit=20",null,200);
        assertThat(options.get("total").asInt()).isEqualTo(12);assertThat(options.get("items")).hasSize(12);
        var invalid=staff.send("POST","/api/v1/staff/initial-assessments",body(Map.of(
            "title","Invalid assessment","durationSeconds",900,"scoringPolicyId",demo("policy"),
            "questionVersionIds",versionIds.subList(0,11),"reason","Validate exact question count")),400);
        assertThat(invalid.get("code").asString()).isEqualTo("VALIDATION_FAILED");
        var created=staff.send("POST","/api/v1/staff/initial-assessments",body(Map.of(
            "title","Initial assessment","durationSeconds",900,"scoringPolicyId",demo("policy"),
            "questionVersionIds",versionIds,"reason","Publish assessment fixture")),201);
        String assessmentId=created.get("id").asString();assertThat(created.get("questions")).hasSize(12);
        staff.send("POST","/api/v1/staff/initial-assessments/"+assessmentId+"/publish",body(Map.of(
            "expectedRevision",created.get("revision").asLong(),"reason","Activate assessment fixture")),200);
        admin.send("GET","/api/v1/admin/initial-assessments/"+assessmentId,null,200);
        Browser student=new Browser().register();
        assertThat(student.send("GET","/api/v1/users/current/initial-assessment",null,200).get("status").asString()).isEqualTo("NOT_STARTED");
        String key=UUID.randomUUID().toString();var attempt=student.send("POST","/api/v1/initial-assessments/attempts",null,200,key);
        String attemptId=attempt.get("attemptId").asString();assertThat(attempt.get("questions")).hasSize(12);
        assertThat(student.send("POST","/api/v1/initial-assessments/attempts",null,200,key).get("attemptId").asString()).isEqualTo(attemptId);
        var question=student.send("GET","/api/v1/users/current/attempts/"+attemptId+"/questions/1",null,200);
        student.send("PUT","/api/v1/initial-assessments/attempts/"+attemptId+"/answers/1",body(Map.of(
            "selectedOptionId",question.get("options").get(0).get("id").asString(),"expectedRevision",0,"flagged",false)),200);
        student.send("POST","/api/v1/initial-assessments/attempts/"+attemptId+"/finalize",null,200);
        exams.score(UUID.fromString(attemptId));
        var status=student.send("GET","/api/v1/users/current/initial-assessment",null,200);
        assertThat(status.get("status").asString()).isEqualTo("COMPLETED");assertThat(status.get("result")).isNotNull();
        student.send("GET","/api/v1/initial-assessments/attempts/"+attemptId+"/result",null,200);
        assertThat(student.send("POST","/api/v1/initial-assessments/attempts",null,409,UUID.randomUUID().toString()).get("code").asString()).isEqualTo("ASSESSMENT_ALREADY_COMPLETED");
    }
    @Test void assessmentGroupsSubtestsAndTellsStudentsWhetherItIsReady() throws Exception {
        Browser staff=new Browser().register();jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'QUESTION_STAFF')",staff.id);staff.login();
        UUID type=UUID.randomUUID();
        jdbc.update("INSERT INTO exam_type(id,category_id,code,name) SELECT ?,category_id,?,'Assessment order' FROM exam_type WHERE id=?",
                type,"ORDER_"+type.toString().substring(0,8),demo("UTBK:type"));
        var subtests=List.of(UUID.randomUUID(),UUID.randomUUID());
        for(int n=0;n<2;n++)jdbc.update("INSERT INTO subtest(id,exam_type_id,code,name) VALUES(?,?,?,?)",subtests.get(n),type,"S"+n,"Subtes "+n);
        String statusPath="/api/v1/users/current/initial-assessments/"+type;
        try{
            Browser student=new Browser().register();
            var missing=student.send("GET",statusPath,null,200).get("availability");
            assertThat(missing.get("ready").asBoolean()).isFalse();
            assertThat(missing.get("reasonCode").asString()).isEqualTo("NO_ACTIVE_VERSION");

            String sourceId=staff.send("POST","/api/v1/staff/question-sets",body(Map.of("examTypeId",type,
                "code","ORDER_"+UUID.randomUUID().toString().replace("-","").toUpperCase(Locale.ROOT),"usageScope","BOTH",
                "sourceYear",2026,"title","Order "+type,"reason","Assessment order fixture")),201).get("id").asString();
            var versionIds=new ArrayList<String>();var questionIds=new ArrayList<String>();
            for(int n=0;n<12;n++){
                var question=staff.send("POST","/api/v1/staff/questions",body(Map.of("subtestId",subtests.get(n%2),
                    "sourceTitle","Order fixture","sourceYear",2026,"content",content("Order "+type+" "+n))),201);
                String id=question.get("id").asString();questionIds.add(id);versionIds.add(question.get("versionId").asString());
                staff.send("POST","/api/v1/staff/question-sets/"+sourceId+"/items",body(Map.of("questionId",id,"sourceItemCode","ORDER-Q"+n,"reason","Assessment order fixture")),200);
                staff.send("POST","/api/v1/staff/questions/"+id+"/publish",null,200);
            }
            String releases="/api/v1/staff/question-sets/"+sourceId+"/releases";
            String release=staff.send("POST",releases,body(Map.of("questionIds",questionIds,"reason","Assessment order fixture")),201).get("id").asString();
            staff.send("POST",releases+"/"+release+"/submit",body(Map.of("expectedRevision",0,"reason","Assessment order fixture")),200);
            admin.send("POST","/api/v1/admin/question-set-releases/"+release+"/approve",body(Map.of("expectedRevision",1,"reason","Assessment order fixture")),200);
            var created=staff.send("POST","/api/v1/staff/initial-assessments",body(Map.of("title","Order assessment","durationSeconds",900,
                "scoringPolicyId",demo("policy"),"questionVersionIds",versionIds,"reason","Assessment order fixture")),201);
            UUID assessment=UUID.fromString(created.get("id").asString());
            assertGrouped(created.get("questions").valueStream().map(question->question.get("subtestId").asString()).toList());

            // Paket lama menyimpan urutan yang bercampur. Siswa tetap menerimanya per subtes.
            var stored=jdbc.queryForList("SELECT question_id,question_version_id,section_id FROM initial_assessment_item WHERE assessment_version_id=? ORDER BY position",assessment);
            jdbc.update("DELETE FROM initial_assessment_item WHERE assessment_version_id=?",assessment);
            for(int n=0;n<12;n++){
                var row=stored.get(n%2==0?n/2:6+n/2);
                jdbc.update("INSERT INTO initial_assessment_item(assessment_version_id,position,question_id,question_version_id,section_id) VALUES(?,?,?,?,?)",
                    assessment,n+1,row.get("question_id"),row.get("question_version_id"),row.get("section_id"));
            }
            staff.send("POST","/api/v1/staff/initial-assessments/"+assessment+"/publish",body(Map.of(
                "expectedRevision",created.get("revision").asLong(),"reason","Assessment order fixture")),200);

            var availability=student.send("GET",statusPath,null,200).get("availability");
            assertThat(availability.get("ready").asBoolean()).isTrue();
            assertThat(availability.get("reasonCode").isNull()).isTrue();
            assertThat(availability.get("questionCount").asInt()).isEqualTo(12);
            assertThat(availability.get("durationSeconds").asInt()).isEqualTo(900);
            assertThat(availability.get("versionId").asString()).isEqualTo(assessment.toString());
            assertThat(availability.get("sections")).hasSize(2);
            UUID attempt=UUID.fromString(student.send("POST","/api/v1/initial-assessments/"+type+"/attempts",null,200,UUID.randomUUID().toString()).get("attemptId").asString());
            var order=jdbc.queryForList("SELECT q.subtest_id::text FROM attempt_item i JOIN question q ON q.id=i.question_id WHERE i.attempt_id=? ORDER BY i.position",String.class,attempt);
            assertGrouped(order);
            var sections=student.send("GET","/api/v1/initial-assessments/attempts/"+attempt,null,200).get("context").get("sections");
            assertThat(sections.get(0).get("subtestId").asString()).isEqualTo(order.getFirst());
            assertThat(availability.get("sections").get(0).get("subtestId").asString()).isEqualTo(order.getFirst());
        }finally{
            jdbc.update("UPDATE initial_assessment_track SET active=false WHERE exam_type_id=?",type);
            jdbc.update("UPDATE subtest SET active=false WHERE exam_type_id=?",type);
            jdbc.update("UPDATE exam_type SET active=false WHERE id=?",type);
        }
    }
    @Test void assessmentFollowsTheTargetExamOfTheStudent() throws Exception {
        Browser staff=new Browser().register();jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'QUESTION_STAFF')",staff.id);staff.login();
        String path="/api/v1/users/current/initial-assessment",start="/api/v1/initial-assessments/attempts";
        // Asesmen dari test lain dimatikan sementara, supaya hanya yang dibuat di sini yang aktif.
        var others=jdbc.queryForList("SELECT id FROM initial_assessment_track WHERE active",UUID.class);
        jdbc.update("UPDATE initial_assessment_track SET active=false");
        var types=new ArrayList<UUID>();
        try{
            UUID utbk=publishAssessment(staff,"UTBK",types),cpns=publishAssessment(staff,"CPNS",types);

            Browser student=new Browser().register();
            var undecided=student.send("GET",path,null,200);
            assertThat(undecided.get("availability").get("reasonCode").asString()).isEqualTo("EXAM_TYPE_REQUIRED");
            assertThat(undecided.get("available")).hasSize(2);
            assertThat(student.send("POST",start,null,400,UUID.randomUUID().toString()).get("code").asString()).isEqualTo("ASSESSMENT_EXAM_TYPE_REQUIRED");

            target(student,"CPNS");
            var ready=student.send("GET",path,null,200);
            assertThat(ready.get("status").asString()).isEqualTo("NOT_STARTED");
            assertThat(ready.get("examTypeId").asString()).isEqualTo(cpns.toString());
            assertThat(ready.get("availability").get("ready").asBoolean()).isTrue();
            assertThat(ready.get("available")).hasSize(1);
            var choice=ready.get("available").get(0);
            assertThat(choice.get("examTypeId").asString()).isEqualTo(cpns.toString());
            assertThat(choice.get("category").asString()).isEqualTo("CPNS");
            assertThat(choice.get("questionCount").asInt()).isEqualTo(12);
            assertThat(choice.get("durationSeconds").asInt()).isEqualTo(900);
            UUID attempt=UUID.fromString(student.send("POST",start,null,200,UUID.randomUUID().toString()).get("attemptId").asString());
            assertThat(jdbc.queryForList("""
                SELECT DISTINCT s.exam_type_id FROM attempt_item i JOIN question q ON q.id=i.question_id
                JOIN subtest s ON s.id=q.subtest_id WHERE i.attempt_id=?
                """,UUID.class,attempt)).containsExactly(cpns);

            // Sesi yang sudah berjalan tetap dilanjutkan walau target diganti.
            target(student,"UTBK");
            assertThat(student.send("GET",path,null,200).get("attemptId").asString()).isEqualTo(attempt.toString());
            assertThat(student.send("POST",start,null,200,UUID.randomUUID().toString()).get("attemptId").asString()).isEqualTo(attempt.toString());
            student.send("POST",start+"/"+attempt+"/finalize",null,200);exams.score(attempt);
            var next=student.send("GET",path,null,200);
            assertThat(next.get("status").asString()).isEqualTo("NOT_STARTED");
            assertThat(next.get("examTypeId").asString()).isEqualTo(utbk.toString());
            target(student,"CPNS");
            assertThat(student.send("GET",path,null,200).get("status").asString()).isEqualTo("COMPLETED");

            Browser cadet=new Browser().register();target(cadet,"KEDINASAN");
            var missing=cadet.send("GET",path,null,200);
            assertThat(missing.get("availability").get("ready").asBoolean()).isFalse();
            assertThat(missing.get("availability").get("reasonCode").asString()).isEqualTo("NO_ACTIVE_VERSION");
            assertThat(missing.get("available")).isEmpty();
            assertThat(cadet.send("POST",start,null,409,UUID.randomUUID().toString()).get("code").asString()).isEqualTo("ASSESSMENT_NOT_READY");

            // Dua jenis ujian di satu kategori: siswa memilih dari daftar.
            UUID second=publishAssessment(staff,"CPNS",types);
            Browser chooser=new Browser().register();target(chooser,"CPNS");
            var choices=chooser.send("GET",path,null,200);
            assertThat(choices.get("availability").get("reasonCode").asString()).isEqualTo("EXAM_TYPE_REQUIRED");
            assertThat(choices.get("available")).hasSize(2);
            chooser.send("POST",start,null,400,UUID.randomUUID().toString());
            chooser.send("POST","/api/v1/initial-assessments/"+second+"/attempts",null,200,UUID.randomUUID().toString());
        }finally{
            for(UUID type:types){
                jdbc.update("UPDATE initial_assessment_track SET active=false WHERE exam_type_id=?",type);
                jdbc.update("UPDATE subtest SET active=false WHERE exam_type_id=?",type);
                jdbc.update("UPDATE exam_type SET active=false WHERE id=?",type);
            }
            for(UUID track:others)jdbc.update("UPDATE initial_assessment_track SET active=true WHERE id=?",track);
        }
    }
    private void target(Browser student,String category) throws Exception {
        student.send("PATCH","/api/v1/users/current/profile",body(Map.of("targetCategory",category)),200);
    }
    /** Membuat jenis ujian baru di satu kategori beserta asesmen 12 soal yang sudah terbit. */
    private UUID publishAssessment(Browser staff,String category,List<UUID> types) throws Exception {
        UUID type=UUID.randomUUID(),subtest=UUID.randomUUID();
        jdbc.update("INSERT INTO exam_type(id,category_id,code,name) SELECT ?,id,?,? FROM exam_category WHERE code=?",
            type,"TARGET_"+type.toString().substring(0,8),"Target "+type,category);
        types.add(type);
        jdbc.update("INSERT INTO subtest(id,exam_type_id,code,name) VALUES(?,?,'S0','Subtes target')",subtest,type);
        String reason="Assessment target fixture";
        String source="/api/v1/staff/question-sets/"+staff.send("POST","/api/v1/staff/question-sets",body(Map.of("examTypeId",type,
            "code","TARGET_"+type.toString().replace("-","").toUpperCase(Locale.ROOT),"usageScope","BOTH","sourceYear",2026,"title","Target "+type,"reason",reason)),201).get("id").asString();
        var versions=new ArrayList<String>();var questions=new ArrayList<String>();
        for(int n=0;n<12;n++){
            var question=staff.send("POST","/api/v1/staff/questions",body(Map.of("subtestId",subtest,"sourceTitle","Target fixture",
                "sourceYear",2026,"content",content("Target "+type+" "+n))),201);
            String id=question.get("id").asString();questions.add(id);versions.add(question.get("versionId").asString());
            staff.send("POST",source+"/items",body(Map.of("questionId",id,"sourceItemCode","TARGET-Q"+n,"reason",reason)),200);
            staff.send("POST","/api/v1/staff/questions/"+id+"/publish",null,200);
        }
        String release=staff.send("POST",source+"/releases",body(Map.of("questionIds",questions,"reason",reason)),201).get("id").asString();
        staff.send("POST",source+"/releases/"+release+"/submit",body(Map.of("expectedRevision",0,"reason",reason)),200);
        admin.send("POST","/api/v1/admin/question-set-releases/"+release+"/approve",body(Map.of("expectedRevision",1,"reason",reason)),200);
        var assessment=staff.send("POST","/api/v1/staff/initial-assessments",body(Map.of("title","Target assessment","durationSeconds",900,
            "scoringPolicyId",demo("policy"),"questionVersionIds",versions,"reason",reason)),201);
        staff.send("POST","/api/v1/staff/initial-assessments/"+assessment.get("id").asString()+"/publish",body(Map.of(
            "expectedRevision",assessment.get("revision").asLong(),"reason",reason)),200);
        return type;
    }
    private static void assertGrouped(List<String> subtests){
        assertThat(subtests).hasSize(12);
        assertThat(new HashSet<>(subtests.subList(0,6))).hasSize(1);
        assertThat(new HashSet<>(subtests.subList(6,12))).hasSize(1);
        assertThat(subtests.getFirst()).isNotEqualTo(subtests.getLast());
    }
    @Test void failedImportRetryKeepsDedupAndRejectsActiveLease() throws Exception {
        Browser staff=new Browser().register();jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'QUESTION_STAFF')",staff.id);staff.login();
        UUID file=UUID.randomUUID(),batch=UUID.randomUUID(),job=UUID.randomUUID();
        jdbc.update("INSERT INTO stored_file(id,relative_path,sha256,size_bytes,mime_type,uploaded_by,purpose) VALUES(?,?,?,1,'application/pdf',?,'IMPORT_SOURCE')",file,"test/"+file+".pdf","a".repeat(64),staff.id);
        jdbc.update("INSERT INTO import_batch(id,file_id,uploader_id,status,subtest_id,source_title) VALUES(?,?,?,'FAILED',(SELECT id FROM subtest LIMIT 1),'Retry test')",batch,file,staff.id);
        jdbc.update("INSERT INTO job(id,type,dedup_key,payload,status,retry_count) VALUES(?,'IMPORT_PDF',?,?::jsonb,'FAILED',5)",job,"import:"+batch,"{\"batchId\":\""+batch+"\"}");
        assertThat(staff.send("POST","/api/v1/staff/imports/"+batch+"/retry",reason(),200).get("jobStatus").asString()).isEqualTo("QUEUED");
        staff.send("POST","/api/v1/staff/imports/"+batch+"/retry",reason(),409);
        admin.send("POST","/api/v1/admin/jobs/"+job+"/retry",reason(),409);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM job WHERE dedup_key=?",Long.class,"import:"+batch)).isEqualTo(1);
        // Prevent another test's job drainer from trying a deliberately absent test PDF.
        jdbc.update("UPDATE job SET status='SUCCEEDED' WHERE id=?",job);
    }
    @Test void scoringPolicyDeletionReportsUsageGuardsReferencesAndAuditsSuccess() throws Exception {
        String suffix=UUID.randomUUID().toString().replace("-","").substring(0,10).toUpperCase(Locale.ROOT);
        var unused=policy("DELETE_UNUSED_"+suffix);UUID unusedId=UUID.fromString(unused.get("id").asString());
        var listed=admin.send("GET","/api/v1/admin/scoring-policies?search="+unused.get("code").asString(),null,200).get("items").get(0);
        assertThat(listed.get("deletable").asBoolean()).isTrue();assertThat(listed.get("usage").get("total").asLong()).isZero();
        admin.send("DELETE","/api/v1/admin/scoring-policies/"+unusedId,body(Map.of("reason","  Remove unused integration policy  ")),204);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM scoring_policy WHERE id=?",Long.class,unusedId)).isZero();
        var audit=json.readTree(jdbc.queryForObject("SELECT before_redacted::text FROM audit_event WHERE entity_id=? AND action='SCORING_POLICY_DELETED'",String.class,unusedId));
        assertThat(audit.get("code").asString()).isEqualTo(unused.get("code").asString());assertThat(audit.get("version").asInt()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT reason FROM audit_event WHERE entity_id=? AND action='SCORING_POLICY_DELETED'",String.class,unusedId)).isEqualTo("Remove unused integration policy");
        assertThat(admin.send("DELETE","/api/v1/admin/scoring-policies/"+unusedId,reason(),404).get("code").asString()).isEqualTo("SCORING_POLICY_NOT_FOUND");
        var invalid=policy("DELETE_INVALID_"+suffix);assertThat(admin.send("DELETE","/api/v1/admin/scoring-policies/"+invalid.get("id").asString(),"{\"reason\":\"   \"}",400).get("code").asString()).isEqualTo("VALIDATION_ERROR");

        var blueprintPolicy=policy("DELETE_BLUEPRINT_"+suffix);UUID blueprintPolicyId=UUID.fromString(blueprintPolicy.get("id").asString());
        UUID blueprint=UUID.randomUUID(),blueprintVersion=UUID.randomUUID();
        jdbc.update("INSERT INTO blueprint(id,exam_type_id,code,title,mode,status) VALUES(?,?,?,'Delete guard','TRYOUT','DRAFT')",blueprint,demo("UTBK:type"),"DELETE_GUARD_"+suffix);
        jdbc.update("INSERT INTO blueprint_version(id,blueprint_id,version,duration_seconds,scoring_policy,scoring_policy_id) VALUES(?,?,1,600,'{}',?)",blueprintVersion,blueprint,blueprintPolicyId);
        assertUsageConflict(blueprintPolicyId,1,0,0,0);

        var assessmentPolicy=policy("DELETE_ASSESSMENT_"+suffix);UUID assessmentPolicyId=UUID.fromString(assessmentPolicy.get("id").asString());
        UUID assessmentBlueprint=UUID.randomUUID(),assessmentBlueprintVersion=UUID.randomUUID(),assessment=UUID.randomUUID();
        jdbc.update("INSERT INTO blueprint(id,exam_type_id,code,title,mode,status) VALUES(?,?,?,'Assessment guard','ASSESSMENT','DRAFT')",assessmentBlueprint,demo("UTBK:type"),"DELETE_ASSESSMENT_"+suffix);
        jdbc.update("INSERT INTO blueprint_version(id,blueprint_id,version,duration_seconds,scoring_policy,scoring_policy_id) VALUES(?,?,1,600,'{}',?)",assessmentBlueprintVersion,assessmentBlueprint,demo("policy"));
        jdbc.update("INSERT INTO initial_assessment_track(id,exam_type_id,code,title) SELECT gen_random_uuid(),e.id,c.code||'_'||e.code,e.name||' Initial Assessment' FROM exam_type e JOIN exam_category c ON c.id=e.category_id WHERE e.id=? ON CONFLICT(exam_type_id) DO NOTHING",demo("UTBK:type"));
        UUID assessmentTrack=jdbc.queryForObject("SELECT id FROM initial_assessment_track WHERE exam_type_id=?",UUID.class,demo("UTBK:type"));
        int assessmentVersion=jdbc.queryForObject("SELECT coalesce(max(version),0)+1 FROM initial_assessment_version WHERE track_id=?",Integer.class,assessmentTrack);
        jdbc.update("INSERT INTO initial_assessment_version(id,track_id,version,title,duration_seconds,scoring_policy_id,blueprint_id,blueprint_version_id,status,created_by) VALUES(?,?,?, 'Delete guard',600,?,?,?,'DRAFT',?)",assessment,assessmentTrack,assessmentVersion,assessmentPolicyId,assessmentBlueprint,assessmentBlueprintVersion,admin.id);
        assertUsageConflict(assessmentPolicyId,0,1,0,0);

        var scorePolicy=policy("DELETE_SCORE_"+suffix);UUID scorePolicyId=UUID.fromString(scorePolicy.get("id").asString()),attempt=UUID.randomUUID();
        jdbc.update("INSERT INTO attempt(id,user_id,blueprint_version_id,mode,status,idempotency_key,started_at,deadline_at,finalized_at) VALUES(?,?,?,'TRYOUT','COMPLETED',?,now()-interval '2 minutes',now()-interval '1 minute',now())",attempt,admin.id,demo("UTBK:blueprint-version"),"delete-score-"+suffix);
        jdbc.update("INSERT INTO score_run(id,attempt_id,policy_version,input_hash,total_score,details,scoring_policy_id) VALUES(?,?,?,'delete-guard',0,'{}',?)",UUID.randomUUID(),attempt,"DELETE_SCORE_"+suffix+":1",scorePolicyId);
        assertUsageConflict(scorePolicyId,0,0,1,0);

        var leaderboardPolicy=policy("DELETE_LEADERBOARD_"+suffix);UUID leaderboardPolicyId=UUID.fromString(leaderboardPolicy.get("id").asString()),form=UUID.randomUUID();
        jdbc.update("INSERT INTO exam_form(id,blueprint_version_id,label,status) VALUES(?,?,?,'DRAFT')",form,demo("UTBK:blueprint-version"),"Delete guard "+suffix);
        jdbc.update("INSERT INTO leaderboard_cohort(id,form_id,scoring_policy_id,period_start,period_end,attempt_policy,status) VALUES(?,?,?,now(),now()+interval '1 day','BEST','DRAFT')",UUID.randomUUID(),form,leaderboardPolicyId);
        assertUsageConflict(leaderboardPolicyId,0,0,0,1);
    }
    private void assertUsageConflict(UUID id,long blueprints,long assessments,long scores,long cohorts)throws Exception{
        var error=admin.send("DELETE","/api/v1/admin/scoring-policies/"+id,reason(),409);assertThat(error.get("code").asString()).isEqualTo("SCORING_POLICY_IN_USE");
        var usage=error.get("usage");assertThat(usage.get("blueprintVersions").asLong()).isEqualTo(blueprints);assertThat(usage.get("assessmentVersions").asLong()).isEqualTo(assessments);
        assertThat(usage.get("scoreRuns").asLong()).isEqualTo(scores);assertThat(usage.get("leaderboardCohorts").asLong()).isEqualTo(cohorts);assertThat(usage.get("total").asLong()).isEqualTo(blueprints+assessments+scores+cohorts);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM scoring_policy WHERE id=?",Long.class,id)).isOne();
    }
}
