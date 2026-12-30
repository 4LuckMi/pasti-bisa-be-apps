package com.pasti_bisa.backend;

import java.net.*;
import java.net.http.*;
import java.time.*;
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
import com.pasti_bisa.backend.modules.exam.application.ExamFormSetService;
import com.pasti_bisa.backend.modules.exam.application.LeaderboardEventService;
import com.pasti_bisa.backend.modules.exam.application.StudentExperienceRepository;
import com.pasti_bisa.backend.modules.exam.application.dto.LeaderboardEventDtos.CreateEventRequest;
import com.pasti_bisa.backend.modules.exam.application.dto.LeaderboardEventDtos.CreateWeeklyChallengeRequest;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamFormSetDtos.GenerateFormSetRequest;
import static org.assertj.core.api.Assertions.*;

@ActiveProfiles("demo")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties={"springdoc.api-docs.enabled=true","springdoc.swagger-ui.enabled=false"})
class StudentExperienceIntegrationTests {
    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired LeaderboardEventService leaderboardEvents;
    @Autowired ExamFormSetService formSets;
    @Autowired StudentExperienceRepository studentExperience;
    private class Browser {
        final HttpClient client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build();
        String token,email; UUID id;
        JsonNode send(String method,String path,String body,int expected)throws Exception{
            var request=HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/v1"+path));
            if(token!=null)request.header("X-CSRF-TOKEN",token);
            if(body!=null)request.header("Content-Type","application/json");
            if(path.equals("/attempts")||path.matches("/leaderboards/cohorts/[^/]+/attempts"))request.header("Idempotency-Key",UUID.randomUUID().toString());
            var response=client.send(request.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).as(method+" "+path+" "+response.body()).isEqualTo(expected);
            return response.body().isBlank()?null:json.readTree(response.body());
        }
        Browser register()throws Exception{
            token=send("GET","/csrf",null,200).get("token").asString(); email="experience-"+UUID.randomUUID()+"@example.com";
            var account=send("POST","/auth/register",json.writeValueAsString(Map.of("email",email,"displayName","Test Student","password","ExperienceTest123!")),201);
            id=UUID.fromString(account.get("user").get("id").asString());return this;
        }
    }
    private String adminEmail() throws Exception {
        var admin = new Browser().register();
        jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'PLATFORM_ADMIN')", admin.id);
        return admin.email;
    }
    private UUID completed(Browser b,String category,Instant at,UUID form,int points){
        UUID attempt=UUID.randomUUID(),score=UUID.randomUUID();
        jdbc.update("""
                INSERT INTO attempt(id,user_id,blueprint_version_id,mode,status,idempotency_key,started_at,deadline_at,finalized_at,terminal_reason,form_id)
                VALUES (?,?,?,'TRYOUT','COMPLETED',?,?,?,?,'SUBMITTED',?)
                """,attempt,b.id,DemoDataSeeder.id(category+":blueprint-version"),attempt.toString(),
                OffsetDateTime.ofInstant(at.minusSeconds(60),ZoneOffset.UTC),OffsetDateTime.ofInstant(at.plusSeconds(300),ZoneOffset.UTC),OffsetDateTime.ofInstant(at,ZoneOffset.UTC),form);
        jdbc.update("""
                INSERT INTO score_run(id,attempt_id,policy_version,input_hash,total_score,details,scoring_policy_id)
                VALUES (?,?,'DEMO_BINARY:1',?,?, '{}',?)
                """,score,attempt,"1".repeat(64),points,DemoDataSeeder.id("policy"));return score;
    }
    private UUID paid(Browser b,boolean full){
        UUID plan=UUID.randomUUID(),order=UUID.randomUUID();
        jdbc.update("INSERT INTO plan(id,code,family_code,name,months,amount_minor,currency,benefits) VALUES (?,?,?,'Test plan',1,39000,'IDR',?::jsonb)",
                plan,"TEST-"+plan,"TEST-"+plan,"{\"fullLeaderboard\":"+full+"}");
        jdbc.update("""
                INSERT INTO purchase_order(id,user_id,plan_id,amount_minor,currency,status,idempotency_key,plan_code_snapshot,months_snapshot,benefits_snapshot)
                VALUES (?,?,?,39000,'IDR','PAID',?,?,1,?::jsonb)
                """,order,b.id,plan,order.toString(),"TEST-"+plan,"{\"fullLeaderboard\":"+full+"}");
        jdbc.update("INSERT INTO entitlement_grant(id,user_id,order_id,starts_at,ends_at) VALUES (?,?,?,now()-interval '1 day',now()+interval '1 month')",UUID.randomUUID(),b.id,order);
        return plan;
    }
    private record TestGrant(UUID planId,UUID orderId,UUID grantId,Instant startsAt,Instant endsAt,String code) {}
    private TestGrant grant(Browser b,String label,int months,boolean full,String orderStatus,Instant startsAt,Instant endsAt){
        return grant(b,label,months,full,orderStatus,startsAt,endsAt,null,false);
    }
    private TestGrant grant(Browser b,String label,int months,boolean full,String orderStatus,Instant startsAt,Instant endsAt,
            String subscriptionStatus,boolean revoked){
        UUID plan=UUID.randomUUID(),order=UUID.randomUUID(),grant=UUID.randomUUID();
        String code="TIMELINE-"+label+"-"+plan;
        jdbc.update("INSERT INTO plan(id,code,family_code,name,months,amount_minor,currency,benefits) VALUES (?,?,?,?,?,39000,'IDR',?::jsonb)",
                plan,code,code,"Plan "+label,months,"{\"fullLeaderboard\":"+full+"}");
        jdbc.update("""
                INSERT INTO purchase_order(id,user_id,plan_id,amount_minor,currency,status,idempotency_key,plan_code_snapshot,months_snapshot,benefits_snapshot)
                VALUES (?,?,?,39000,'IDR',?,?,?,?,?::jsonb)
                """,order,b.id,plan,orderStatus,order.toString(),code,months,"{\"fullLeaderboard\":"+full+"}");
        UUID subscription=null;
        if(subscriptionStatus!=null){
            subscription=UUID.randomUUID();
            jdbc.update("INSERT INTO subscription(id,user_id,starts_at,ends_at,status) VALUES (?,?,?,?,?)",subscription,b.id,
                    OffsetDateTime.ofInstant(startsAt,ZoneOffset.UTC),OffsetDateTime.ofInstant(endsAt,ZoneOffset.UTC),subscriptionStatus);
        }
        jdbc.update("INSERT INTO entitlement_grant(id,user_id,order_id,subscription_id,starts_at,ends_at,revoked_at) VALUES (?,?,?,?,?,?,?)",
                grant,b.id,order,subscription,OffsetDateTime.ofInstant(startsAt,ZoneOffset.UTC),OffsetDateTime.ofInstant(endsAt,ZoneOffset.UTC),
                revoked?OffsetDateTime.now(ZoneOffset.UTC):null);
        return new TestGrant(plan,order,grant,startsAt,endsAt,code);
    }
    @Test void openApiKeepsStudentAndAdminDashboardContractsSeparate()throws Exception{
        var uri=URI.create("http://localhost:"+port+"/api-docs");
        var anonymous=HttpClient.newHttpClient().send(HttpRequest.newBuilder(uri).GET().build(),HttpResponse.BodyHandlers.ofString());
        assertThat(anonymous.statusCode()).isEqualTo(401);
        var admin=new Browser().register();
        jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'PLATFORM_ADMIN')",admin.id);
        admin.send("POST","/auth/login",json.writeValueAsString(Map.of("email",admin.email,"password","ExperienceTest123!")),200);
        var response=admin.client.send(HttpRequest.newBuilder(uri).GET().build(),HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        var spec=json.readTree(response.body());
        assertThat(spec.get("components").get("schemas").get("StudentDashboard").get("properties").has("scoreGroups")).isTrue();
        assertThat(spec.get("components").get("schemas").get("Dashboard").get("properties").has("activeAccounts")).isTrue();
        var membership=spec.get("components").get("schemas").get("Membership").get("properties");
        assertThat(membership.has("accessEndsAt")).isTrue();
        assertThat(membership.has("scheduledRenewals")).isTrue();
        new Browser().send("GET","/users/current/dashboard",null,401);
    }
    @Test void historyAndDashboardUseAllRowsAndCategoryAndWibDates()throws Exception{
        var b=new Browser().register();Instant now=Instant.now();
        for(int n=0;n<103;n++)completed(b,"UTBK",now.minusSeconds(n*100L),null,80);
        completed(b,"CPNS",now,null,20);
        var stranger=new Browser().register();completed(stranger,"UTBK",now,null,5);
        var page=b.send("GET","/users/current/learning-history?category=UTBK&limit=6&offset=102",null,200);
        assertThat(page.get("total").asLong()).isEqualTo(103);assertThat(page.get("items").size()).isEqualTo(1);
        assertThat(page.get("summary").get("completed").asLong()).isEqualTo(103);
        var dashboard=b.send("GET","/users/current/dashboard?category=CPNS&mode=TRYOUT",null,200);
        assertThat(dashboard.get("totalTryouts").asLong()).isEqualTo(1);
        assertThat(dashboard.get("scoreGroups").size()).isEqualTo(1);
        assertThat(dashboard.get("scoreGroups").get(0).get("average").asInt()).isEqualTo(20);
        assertThat(dashboard.get("elapsedSeconds").asLong()).isEqualTo(60);
        assertThat(dashboard.get("currentStreakDays").asInt()).isEqualTo(1);
        var mixed=b.send("GET","/users/current/dashboard",null,200);assertThat(mixed.get("scoreGroups").size()).isEqualTo(2);
        String today=LocalDate.now(ZoneId.of("Asia/Jakarta")).toString();
        assertThat(b.send("GET","/users/current/learning-history?category=CPNS&from="+today+"&to="+today,null,200).get("total").asLong()).isEqualTo(1);
        b.send("GET","/users/current/learning-history?period=WEEK&from="+today,null,400);
        b.send("GET","/users/current/learning-history?limit=101",null,400);
        b.send("GET","/users/current/learning-history?from=2026-12-01&to=2026-01-01",null,400);
        assertThat(b.send("GET","/users/current/attempts?limit=1",null,200).isArray()).isTrue();
    }
    @Test void profilePatchPreservesOmittedFieldsAndPrivacyRequiresExplicitConsent()throws Exception{
        var b=new Browser().register();
        var profile=b.send("PATCH","/users/current/profile","{\"targetCategory\":\"CPNS\",\"targetInstitution\":\"Kementerian Contoh\"}",200);
        assertThat(profile.get("schoolName").isNull()).isTrue();
        assertThat(profile.get("targetKind").asString()).isEqualTo("CIVIL_SERVICE");
        profile=b.send("PATCH","/users/current/profile","{\"displayName\":\"Nama Baru\"}",200);
        assertThat(profile.get("targetInstitution").asString()).isEqualTo("Kementerian Contoh");
        var campus=b.send("PATCH","/users/current/profile","{\"targetCategory\":\"UTBK\",\"targetInstitution\":\"Kampus\"}",200);
        assertThat(campus.get("schoolName").isNull()).isTrue();
        assertThat(campus.get("targetInstitution").asString()).isEqualTo("Kampus");
        // Kategori boleh disimpan dulu, instansinya menyusul.
        for(String category:List.of("UTBK","CPNS","KEDINASAN","SEKOLAH")){
            var fresh=new Browser().register();
            var target=fresh.send("PATCH","/users/current/profile","{\"targetCategory\":\""+category+"\"}",200);
            assertThat(target.get("targetInstitution").isNull()).isTrue();
            assertThat(fresh.send("GET","/users/current/profile",null,200).get("targetKind").isNull()).isFalse();
        }
        b.send("PATCH","/users/current/profile","{\"displayName\":null}",400);
        assertThat(b.send("PATCH","/users/current/profile","{\"targetCategory\":null}",200).get("targetKind").isNull()).isTrue();
        assertThat(b.send("GET","/users/current/privacy",null,200).get("leaderboardOptIn").asBoolean()).isFalse();
        var privacy=b.send("PATCH","/users/current/privacy","{\"leaderboardOptIn\":true}",200);
        assertThat(privacy.get("leaderboardOptIn").asBoolean()).isTrue();assertThat(privacy.get("updatedAt").isNull()).isFalse();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_event WHERE actor_id=? AND action='STUDENT_PRIVACY_UPDATED'",Long.class,b.id)).isEqualTo(1);
        b.send("PATCH","/users/current/privacy","{}",400);
    }
    @Test void catalogFiltersByAttemptStatusAndCountsEveryCategory()throws Exception{
        var b=new Browser().register();completed(b,"UTBK",Instant.now(),null,80);
        var all=b.send("GET","/catalog/tryouts?sort=POPULAR&limit=100",null,200);
        var done=b.send("GET","/catalog/tryouts?status=COMPLETED",null,200);
        var open=b.send("GET","/catalog/tryouts?status=NOT_STARTED&limit=100",null,200);
        assertThat(done.get("total").asInt()).isEqualTo(1);
        assertThat(done.get("items").get(0).get("attemptCount").asInt()).isEqualTo(1);
        assertThat(open.get("total").asInt()).isEqualTo(all.get("total").asInt()-1);
        for(var card:open.get("items"))assertThat(card.get("attemptCount").asInt()).isZero();
        var filtered=b.send("GET","/catalog/tryouts?category=CPNS&status=COMPLETED",null,200);
        assertThat(filtered.get("total").asInt()).isZero();
        assertThat(filtered.get("counts")).isEqualTo(all.get("counts"));
        long sum=0;for(var count:all.get("counts"))sum+=count.asLong();
        assertThat(sum).isEqualTo(all.get("total").asLong());
        assertThat(b.send("GET","/catalog/tryouts?search=no-such-"+UUID.randomUUID(),null,200).get("counts").isEmpty()).isTrue();
        b.send("GET","/catalog/tryouts?status=OTHER",null,400);
        b.send("GET","/catalog/practice-topics?sort=POPULAR",null,400);
        b.send("GET","/catalog/practice-topics?status=COMPLETED",null,400);
    }
    @Test void quotaFollowsTheActivePlan()throws Exception{
        var b=new Browser().register();
        assertThat(b.send("GET","/users/current/tryout-quota",null,200).get("limit").asInt()).isEqualTo(2);
        paid(b,true);
        var quota=b.send("GET","/users/current/tryout-quota",null,200);
        assertThat(quota.get("limit").asInt()).isEqualTo(5);
        assertThat(quota.get("remaining").asInt()).isEqualTo(5);
        assertThat(b.send("GET","/users/current/dashboard",null,200).get("quota").get("limit").asInt()).isEqualTo(5);
    }
    @Test void weeklyGoalUsesWibDatesAndLeavesEmptyDaysAtZero()throws Exception{
        var b=new Browser().register();
        LocalDate today=LocalDate.now(ZoneId.of("Asia/Jakarta")),monday=today.with(DayOfWeek.MONDAY);
        var empty=b.send("GET","/users/current/dashboard",null,200).get("weeklyGoal").get("days");
        assertThat(empty).hasSize(7);
        for(int n=0;n<7;n++){
            assertThat(empty.get(n).get("date").asString()).isEqualTo(monday.plusDays(n).toString());
            assertThat(empty.get(n).get("studySeconds").asLong()).isZero();
            assertThat(empty.get(n).get("active").asBoolean()).isEqualTo(monday.plusDays(n).equals(today));
        }
        // Satu sesi 60 detik pada Senin siang WIB hanya mengisi hari Senin.
        completed(b,"UTBK",monday.atTime(12,0).atZone(ZoneId.of("Asia/Jakarta")).toInstant(),null,80);
        jdbc.update("UPDATE attempt SET last_activity_at=finalized_at WHERE user_id=?",b.id);
        var days=b.send("GET","/users/current/dashboard",null,200).get("weeklyGoal").get("days");
        assertThat(days.get(0).get("studySeconds").asLong()).isEqualTo(60);
        assertThat(days.get(0).get("completedSessions").asInt()).isEqualTo(1);
        for(int n=1;n<7;n++)assertThat(days.get(n).get("studySeconds").asLong()).isZero();
    }
    @Test void dashboardSuggestsAReadyTryoutForTheTargetExam()throws Exception{
        var b=new Browser().register();
        assertSuggested(b,"/catalog/tryouts?ready=true&sort=NEWEST&limit=1");
        b.send("PATCH","/users/current/profile","{\"targetCategory\":\"CPNS\"}",200);
        assertSuggested(b,"/catalog/tryouts?category=CPNS&ready=true&sort=NEWEST&limit=1");
    }
    private void assertSuggested(Browser b,String catalogPath)throws Exception{
        var expected=b.send("GET",catalogPath,null,200).get("items");
        assertThat(expected).hasSize(1);
        var suggestion=b.send("GET","/users/current/dashboard",null,200).get("recommendation");
        assertThat(suggestion.get("reasonCode").asString()).isEqualTo("START_TRYOUT");
        assertThat(suggestion.get("resourceId").asString()).isEqualTo(expected.get(0).get("id").asString());
    }
    @Test void registrationRejectsCommonPasswordsWithAFieldMessage()throws Exception{
        var visitor=new Browser();visitor.token=visitor.send("GET","/csrf",null,200).get("token").asString();
        for(String password:List.of("Password123","1234567")){
            var error=visitor.send("POST","/auth/register",json.writeValueAsString(Map.of("email","weak-"+UUID.randomUUID()+"@example.com",
                "displayName","Test Student","password",password)),400);
            assertThat(error.get("code").asString()).isEqualTo("VALIDATION_FAILED");
            assertThat(error.get("fieldErrors").has("password")).isTrue();
        }
    }
    @Test void onlyThePlanListIsReadableWithoutLogin()throws Exception{
        UUID plan=paid(new Browser().register(),false);
        var visitor=new Browser();
        assertThat(visitor.send("GET","/plans?limit=100",null,200).get("total").asInt()).isPositive();
        visitor.send("GET","/plans/"+plan,null,401);
        visitor.send("GET","/catalog/tryouts",null,401);
        visitor.send("GET","/users/current/voucher-offers",null,401);
        visitor.send("GET","/practice/categories",null,401);
    }
    @Test void firstTrialResultIsKeptPerAccount()throws Exception{
        String path="/users/current/trial-result";
        var b=new Browser().register();var other=new Browser().register();
        assertThat(b.send("GET",path,null,204)).isNull();
        var now=Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        b.send("PUT",path,trial("CPNS",now.minus(Duration.ofDays(8)),5),400);
        b.send("PUT",path,trial("CPNS",now.plus(Duration.ofHours(1)),5),400);
        b.send("PUT",path,trial("CPNS",now,4),400);
        b.send("PUT",path,trial("OTHER",now,5),400);
        var saved=b.send("PUT",path,trial("CPNS",now.minusSeconds(60),5),200);
        assertThat(saved.get("items")).hasSize(5);
        assertThat(saved.get("items").get(1).get("correct").asBoolean()).isFalse();
        assertThat(b.send("PUT",path,trial("UTBK",now,5),200)).isEqualTo(saved);
        assertThat(b.send("GET",path,null,200)).isEqualTo(saved);
        assertThat(other.send("GET",path,null,204)).isNull();
        assertThat(b.send("GET","/users/current/learning-history",null,200).get("total").asInt()).isZero();
        new Browser().send("GET",path,null,401);
    }
    private String trial(String category,Instant completedAt,int count){
        var items=new ArrayList<Map<String,Object>>();
        for(int n=0;n<count;n++)items.add(Map.of("topic","TIU","correct",n%2==0));
        return json.writeValueAsString(Map.of("category",category,"completedAt",completedAt.toString(),"items",items));
    }
    @Test void catalogPlansAndMembershipUsePersistedValues()throws Exception{
        var b=new Browser().register();
        var cards=b.send("GET","/catalog/tryouts?category=UTBK&ready=true&limit=1",null,200);
        assertThat(cards.get("total").asInt()).isGreaterThanOrEqualTo(1);assertThat(cards.get("items").get(0).get("ready").asBoolean()).isTrue();
        var topics=b.send("GET","/catalog/practice-topics?category=CPNS&ready=true",null,200);
        assertThat(topics.get("items").get(0).get("category").asString()).isEqualTo("CPNS");
        assertThat(b.send("GET","/catalog/tryouts?search=no-such-"+UUID.randomUUID(),null,200).get("total").asInt()).isZero();
        assertThat(b.send("GET","/users/current/membership",null,200).get("tier").asString()).isEqualTo("FREE");
        UUID plan=paid(b,true);
        var membership=b.send("GET","/users/current/membership",null,200);
        assertThat(membership.get("tier").asString()).isEqualTo("PREMIUM");
        assertThat(membership.get("benefits").get("fullLeaderboard").asBoolean()).isTrue();
        assertThat(membership.get("plan").get("amountMinor").asLong()).isEqualTo(39000);
        assertThat(membership.get("accessEndsAt").asText()).isEqualTo(membership.get("endsAt").asText());
        assertThat(membership.get("scheduledRenewals").isEmpty()).isTrue();
        assertThat(b.send("GET","/plans/"+plan,null,200).get("id").asString()).isEqualTo(plan.toString());
        b.send("GET","/plans?limit=1",null,200);
        jdbc.update("UPDATE plan SET active=false WHERE id=?",plan);
        b.send("GET","/plans/"+plan,null,404);
        var inactivePlanMembership=b.send("GET","/users/current/membership",null,200);
        assertThat(inactivePlanMembership.get("tier").asString()).isEqualTo("PREMIUM");
        assertThat(inactivePlanMembership.get("plan").get("name").asString()).isEqualTo("Test plan");
        jdbc.update("UPDATE entitlement_grant SET revoked_at=now() WHERE user_id=?",b.id);
        assertThat(b.send("GET","/users/current/membership",null,200).get("tier").asString()).isEqualTo("FREE");
    }
    @Test void membershipProjectsOnlyContinuousPaidRenewalsAndKeepsCurrentPlan()throws Exception{
        var b=new Browser().register();
        Instant now=Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        Instant currentEnd=now.plus(1,java.time.temporal.ChronoUnit.DAYS);
        Instant renewalEnd=currentEnd.atZone(ZoneOffset.UTC).plusMonths(3).toInstant();
        var current=grant(b,"CURRENT",1,false,"PAID",now.minus(1,java.time.temporal.ChronoUnit.DAYS),currentEnd);
        var renewal=grant(b,"RENEWAL",3,true,"PAID",currentEnd,renewalEnd);
        grant(b,"PENDING",1,true,"PENDING",currentEnd,renewalEnd);
        grant(b,"EXPIRED",1,true,"EXPIRED",currentEnd,renewalEnd);
        grant(b,"CANCELLED",1,true,"CANCELLED",currentEnd,renewalEnd);
        grant(b,"INVALID-SUBSCRIPTION",1,true,"PAID",currentEnd,renewalEnd,"CANCELLED",false);
        grant(b,"GAPPED",1,true,"PAID",renewalEnd.plus(1,java.time.temporal.ChronoUnit.DAYS),
                renewalEnd.atZone(ZoneOffset.UTC).plusMonths(1).plusDays(1).toInstant());
        jdbc.update("UPDATE plan SET active=false WHERE id=?",renewal.planId());

        var membership=b.send("GET","/users/current/membership",null,200);
        assertThat(membership.get("tier").asString()).isEqualTo("PREMIUM");
        assertThat(Instant.parse(membership.get("endsAt").asString())).isEqualTo(currentEnd);
        assertThat(Instant.parse(membership.get("accessEndsAt").asString())).isEqualTo(renewalEnd);
        assertThat(membership.get("plan").get("code").asString()).isEqualTo(current.code());
        assertThat(membership.get("benefits").get("fullLeaderboard").asBoolean()).isFalse();
        assertThat(membership.get("scheduledRenewals")).hasSize(1);
        assertThat(membership.get("scheduledRenewals").get(0).get("plan").get("code").asString()).isEqualTo(renewal.code());

        jdbc.update("UPDATE entitlement_grant SET revoked_at=now() WHERE id=?",renewal.grantId());
        var revoked=b.send("GET","/users/current/membership",null,200);
        assertThat(Instant.parse(revoked.get("accessEndsAt").asString())).isEqualTo(currentEnd);
        assertThat(revoked.get("scheduledRenewals").isEmpty()).isTrue();
    }
    @Test void membershipPromotesRenewalAtExactBoundary()throws Exception{
        var b=new Browser().register();
        Instant boundary=Instant.parse("2030-01-15T00:00:00Z");
        Instant finalEnd=Instant.parse("2030-04-15T00:00:00Z");
        var current=grant(b,"BOUNDARY-CURRENT",1,false,"PAID",Instant.parse("2029-12-15T00:00:00Z"),boundary);
        var renewal=grant(b,"BOUNDARY-RENEWAL",3,true,"PAID",boundary,finalEnd);

        var before=studentExperience.membership(b.email,boundary.minusSeconds(1));
        assertThat(before.plan().code()).isEqualTo(current.code());
        assertThat(before.endsAt()).isEqualTo(boundary);
        assertThat(before.accessEndsAt()).isEqualTo(finalEnd);
        assertThat(before.scheduledRenewals()).hasSize(1);

        var atBoundary=studentExperience.membership(b.email,boundary);
        assertThat(atBoundary.plan().code()).isEqualTo(renewal.code());
        assertThat(atBoundary.startsAt()).isEqualTo(boundary);
        assertThat(atBoundary.endsAt()).isEqualTo(finalEnd);
        assertThat(atBoundary.accessEndsAt()).isEqualTo(finalEnd);
        assertThat(atBoundary.scheduledRenewals()).isEmpty();
        assertThat(atBoundary.benefits().fullLeaderboard()).isTrue();
    }
    @Test void scoringFailureIsVisibleAndDoesNotAskFrontendToPollForever()throws Exception{
        var b=new Browser().register();
        var start=b.send("POST","/attempts","{\"tryoutId\":\""+DemoDataSeeder.id("UTBK:blueprint")+"\"}",200);
        String id=start.get("attemptId").asString();
        b.send("POST","/users/current/attempts/"+id+"/finalize","{}",200);
        var waiting=b.send("GET","/users/current/attempts/"+id+"/result",null,200);
        assertThat(waiting.get("processing").get("poll").asBoolean()).isTrue();
        jdbc.update("UPDATE job SET status='FAILED',retry_count=max_attempts,last_error='Internal secret must not leak' WHERE dedup_key=?","score:"+id);
        var failed=b.send("GET","/users/current/attempts/"+id+"/result",null,200);
        assertThat(failed.get("processing").get("state").asString()).isEqualTo("FAILED");
        assertThat(failed.get("processing").get("poll").asBoolean()).isFalse();
        assertThat(failed.toString()).doesNotContain("Internal secret");
        assertThat(b.send("GET","/users/current/learning-history",null,200).get("summary").get("scoringFailed").asInt()).isEqualTo(1);
        var stranger=new Browser().register();stranger.send("GET","/users/current/attempts/"+id+"/result",null,404);
    }
    @Test void leaderboardIsCohortScopedAndPreviewCannotBeBypassed()throws Exception{
        var viewer=new Browser().register();UUID form=UUID.randomUUID(),cohort=UUID.randomUUID();
        jdbc.update("INSERT INTO exam_form(id,blueprint_version_id,label,status) VALUES (?,?,?,'ACTIVE')",form,DemoDataSeeder.id("UTBK:blueprint-version"),"Test "+form);
        jdbc.update("INSERT INTO leaderboard_cohort(id,form_id,scoring_policy_id,period_start,period_end,attempt_policy,status) VALUES (?,?,?,now()-interval '1 hour',now()+interval '1 day','BEST','ACTIVE')",cohort,form,DemoDataSeeder.id("policy"));
        for(int rank=1;rank<=5;rank++){
            var participant=rank==5?viewer:new Browser().register();
            participant.send("PATCH","/users/current/privacy","{\"leaderboardOptIn\":true}",200);
            UUID score=completed(participant,"UTBK",Instant.now(),form,100-rank);
            jdbc.update("INSERT INTO leaderboard_entry(cohort_id,user_id,score_run_id,rank,display_name_snapshot) VALUES (?,?,?,?,'Siswa')",cohort,participant.id,score,rank);
        }
        String route="/leaderboards/cohorts/"+cohort+"/entries";
        var preview=viewer.send("GET",route,null,200);
        assertThat(preview.get("items").size()).isEqualTo(3);assertThat(preview.get("ownRank").get("rank").asInt()).isEqualTo(5);
        assertThat(preview.toString()).doesNotContain("@example.com");
        assertThat(viewer.send("GET",route+"?offset=3",null,200).get("items").isEmpty()).isTrue();
        viewer.send("GET",route+"?targetKind=CAMPUS",null,403);
        assertThat(viewer.send("GET","/leaderboard?category=UTBK",null,200).size()).isEqualTo(3);
        UUID plan=paid(viewer,true);
        assertThat(viewer.send("GET",route+"?offset=3",null,200).get("items").size()).isEqualTo(2);
        assertThat(viewer.send("GET",route+"?targetKind=CAMPUS",null,200).get("items").isEmpty()).isTrue();
        viewer.send("PATCH","/users/current/privacy","{\"leaderboardOptIn\":false}",200);
        var hidden=viewer.send("GET",route,null,200);assertThat(hidden.get("ownRank").isNull()).isTrue();assertThat(hidden.get("totalParticipants").asInt()).isEqualTo(4);
        viewer.send("GET","/leaderboards/cohorts?category=UTBK",null,200);
        jdbc.update("UPDATE leaderboard_cohort SET period_start=now()+interval '2 days',period_end=now()+interval '3 days' WHERE id=?",cohort);
        viewer.send("GET",route,null,404);
        jdbc.update("UPDATE leaderboard_cohort SET status='ARCHIVED' WHERE id=?",cohort);
        jdbc.update("UPDATE plan SET active=false WHERE id=?",plan);
    }
    @Test void competitiveEventRequiresRegistrationUsesOneFixedAttemptAndPublishesRanking()throws Exception{
        String admin=adminEmail();
        var participant=new Browser().register();
        var source=participant.send("POST","/attempts","{\"tryoutId\":\""+DemoDataSeeder.id("UTBK:blueprint")+"\"}",200);
        UUID sourceAttempt=UUID.fromString(source.get("attemptId").asString()),form=UUID.randomUUID();
        // Selesai sebelum periode lomba, supaya tidak ikut dihitung berapa pun lamanya test berjalan.
        jdbc.update("UPDATE attempt SET status='COMPLETED',terminal_reason='SUBMITTED',started_at=now()-interval '10 minutes',finalized_at=now()-interval '5 minutes' WHERE id=?",sourceAttempt);
        jdbc.update("INSERT INTO exam_form(id,blueprint_version_id,label,status) VALUES (?,?,?,'DRAFT')",form,DemoDataSeeder.id("UTBK:blueprint-version"),"Competition "+form);
        jdbc.update("""
                INSERT INTO exam_form_item(form_id,question_version_id,section_id,position)
                SELECT ?,question_version_id,section_id,position FROM attempt_item WHERE attempt_id=? ORDER BY position
                """,form,sourceAttempt);
        jdbc.update("UPDATE exam_form SET status='ACTIVE' WHERE id=?",form);
        Instant now=Instant.now();
        var created=leaderboardEvents.create(admin,new CreateEventRequest("EVENT-"+UUID.randomUUID(),"Tryout Bersama",form,DemoDataSeeder.id("policy"),
                now.minusSeconds(3600),now.plusSeconds(3600),now.minusSeconds(60),now.plusSeconds(7200),now.plusSeconds(10800)),"test-request");
        UUID cohort=created.cohortId();leaderboardEvents.open(admin, cohort, "test-request");
        assertThat(participant.send("POST","/leaderboards/cohorts/"+cohort+"/registrations",null,200).get("status").asString()).isEqualTo("REGISTERED");
        var eventAttempt=participant.send("POST","/leaderboards/cohorts/"+cohort+"/attempts",null,200);
        UUID attempt=UUID.fromString(eventAttempt.get("attemptId").asString());
        assertThat(participant.send("POST","/leaderboards/cohorts/"+cohort+"/attempts",null,200).get("attemptId").asString()).isEqualTo(attempt.toString());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM attempt WHERE leaderboard_cohort_id=?",Integer.class,cohort)).isEqualTo(1);
        UUID score=UUID.randomUUID();
        jdbc.update("UPDATE attempt SET status='COMPLETED',terminal_reason='SUBMITTED',finalized_at=started_at+interval '20 minutes' WHERE id=?",attempt);
        jdbc.update("INSERT INTO score_run(id,attempt_id,policy_version,input_hash,total_score,details,scoring_policy_id) VALUES (?,?,'DEMO_BINARY:1',?,88,'{\"correct\":8}'::jsonb,?)",
                score,attempt,"2".repeat(64),DemoDataSeeder.id("policy"));
        assertCompetitionResultWithheld(participant,attempt);
        jdbc.update("UPDATE leaderboard_cohort SET registration_end=now()-interval '2 seconds',attempt_end=now()-interval '1 second',period_end=now()-interval '1 second',publication_at=now() WHERE id=?",cohort);
        leaderboardEvents.close(admin, cohort, "test-request");var ranking=leaderboardEvents.recalculate(admin, cohort, "test-request");
        assertThat(ranking.rankedCount()).isEqualTo(1);leaderboardEvents.recalculate(admin, cohort, "test-request");
        var withheld=participant.send("GET","/leaderboards/cohorts/"+cohort+"/entries",null,409);
        assertThat(withheld.get("code").asString()).isEqualTo("LEADERBOARD_NOT_PUBLISHED");
        int streak=assertCompetitionResultWithheld(participant,attempt);
        leaderboardEvents.publish(admin, cohort, "test-request");
        assertCompetitionResultReleased(participant,attempt,88,streak);
        var entries=participant.send("GET","/leaderboards/cohorts/"+cohort+"/entries",null,200);
        assertThat(entries.get("items").get(0).get("rank").asInt()).isEqualTo(1);
        assertThat(entries.get("items").get(0).get("totalScore").asInt()).isEqualTo(88);
        assertThat(entries.get("items").get(0).get("rankMovement").asString()).isEqualTo("SAME");
        assertThat(entries.get("items").get(0).get("comparisonAt").isNull()).isFalse();
        assertThat(entries.get("items").get(0).get("completedAttempts").asInt()).isEqualTo(1);
        assertThat(entries.get("scope").get("type").asString()).isEqualTo("GLOBAL");
        assertThat(entries.get("statistics").get("rankedParticipants").asInt()).isEqualTo(1);
        assertThat(entries.get("statistics").get("averageScore").asInt()).isEqualTo(88);
        assertThat(entries.get("rankingPolicy").get("tieBreakers").size()).isEqualTo(4);
        assertThat(entries.get("calculatedAt").isNull()).isFalse();
        assertThat(entries.get("publishedAt").isNull()).isFalse();
    }
    @Test
    void weeklyChallengeRankingIsWithheldUntilPublished() throws Exception {
        String admin = adminEmail();
        var staff = new Browser().register();
        jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'QUESTION_STAFF')", staff.id);
        var set = formSets.generate(staff.email, DemoDataSeeder.id("UTBK:blueprint"), DemoDataSeeder.id("UTBK:blueprint-version"),
                new GenerateFormSetRequest("BALANCED_VARIANTS", 2, "weekly-" + UUID.randomUUID(), "Publication check"));
        Instant now = Instant.now();
        UUID cohort = leaderboardEvents.createWeekly(admin, new CreateWeeklyChallengeRequest("WEEKLY-" + UUID.randomUUID(), "Tantangan Mingguan",
                set.id(), now.minusSeconds(3600), now.plusSeconds(3600), now.minusSeconds(60), now.plusSeconds(7200),
                now.plusSeconds(10800)), "test-request").cohortId();
        leaderboardEvents.open(admin, cohort, "test-request");
        var participant = new Browser().register();
        String route = "/leaderboards/cohorts/" + cohort;
        participant.send("POST", route + "/registrations", null, 200);
        UUID attempt = UUID.fromString(participant.send("POST", route + "/attempts", null, 200).get("attemptId").asString());
        jdbc.update("""
                UPDATE attempt SET status='COMPLETED',terminal_reason='SUBMITTED',finalized_at=started_at+interval '20 minutes'
                WHERE id=?
                """, attempt);
        jdbc.update("""
                INSERT INTO score_run(id,attempt_id,policy_version,input_hash,total_score,details,scoring_policy_id)
                VALUES (?,?,'DEMO_BINARY:1',?,77,'{"correct":7}'::jsonb,?)
                """, UUID.randomUUID(), attempt, "3".repeat(64), DemoDataSeeder.id("policy"));
        // period_end stays in the future so the legacy endpoint is held back by publication, not by the period.
        jdbc.update("""
                UPDATE leaderboard_cohort SET registration_end=now()-interval '2 seconds',attempt_end=now()-interval '1 second',
                  publication_at=now() WHERE id=?
                """, cohort);
        leaderboardEvents.close(admin, cohort, "test-request");
        assertThat(leaderboardEvents.recalculate(admin, cohort, "test-request").rankedCount()).isEqualTo(1);

        assertThat(participant.send("GET", "/leaderboard?category=UTBK", null, 200).isEmpty()).isTrue();
        var withheld = participant.send("GET", route + "/entries", null, 409);
        assertThat(withheld.get("code").asString()).isEqualTo("LEADERBOARD_NOT_PUBLISHED");

        int streak = assertCompetitionResultWithheld(participant, attempt);
        leaderboardEvents.publish(admin, cohort, "test-request");
        assertCompetitionResultReleased(participant, attempt, 77, streak);
        var entries = participant.send("GET", route + "/entries", null, 200);
        assertThat(entries.get("items").get(0).get("totalScore").asInt()).isEqualTo(77);
        var policy = entries.get("rankingPolicy");
        assertThat(policy.get("attemptPolicy").asString()).isEqualTo("SINGLE_ATTEMPT");
        assertThat(policy.get("scorePolicy").asString()).isEqualTo("BALANCED_VARIANT_FORMS");
        assertThat(policy.get("tieBreakers").size()).isEqualTo(4);
        assertThat(policy.get("integrityReviewRequired").asBoolean()).isTrue();
        assertThat(participant.send("GET", "/leaderboard?category=UTBK", null, 200).size()).isEqualTo(1);
        jdbc.update("UPDATE leaderboard_cohort SET status='ARCHIVED' WHERE id=?", cohort);
    }

    @Test
    void weeklyChallengeRanksEveryAssignedVariantAndRejectsFormsOutsideTheSet() throws Exception {
        String admin = adminEmail();
        var staff = new Browser().register();
        jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'QUESTION_STAFF')", staff.id);
        var set = formSets.generate(staff.email, DemoDataSeeder.id("UTBK:blueprint"), DemoDataSeeder.id("UTBK:blueprint-version"),
                new GenerateFormSetRequest("BALANCED_VARIANTS", 2, "variants-" + UUID.randomUUID(), "Variant ranking check"));
        Instant now = Instant.now();
        UUID cohort = leaderboardEvents.createWeekly(admin, new CreateWeeklyChallengeRequest("WEEKLY-" + UUID.randomUUID(), "Tantangan Varian",
                set.id(), now.minusSeconds(3600), now.plusSeconds(3600), now.minusSeconds(60), now.plusSeconds(7200),
                now.plusSeconds(10800)), "test-request").cohortId();
        leaderboardEvents.open(admin, cohort, "test-request");
        var first = new Browser().register();
        var second = new Browser().register();
        finishWeeklyVariant(first, cohort, set.id(), 1, 90);
        finishWeeklyVariant(second, cohort, set.id(), 2, 70);
        jdbc.update("""
                UPDATE leaderboard_cohort SET registration_end=now()-interval '2 seconds',attempt_end=now()-interval '1 second',
                  publication_at=now() WHERE id=?
                """, cohort);
        leaderboardEvents.close(admin, cohort, "test-request");

        assertThat(leaderboardEvents.recalculate(admin, cohort, "test-request").rankedCount()).isEqualTo(2);
        assertThat(jdbc.queryForList("SELECT user_id FROM leaderboard_entry WHERE cohort_id=? ORDER BY rank", UUID.class, cohort))
                .containsExactly(first.id, second.id);

        var outsider = new Browser().register();
        outsider.send("PATCH", "/users/current/privacy", "{\"leaderboardOptIn\":true}", 200);
        UUID otherForm = UUID.randomUUID();
        jdbc.update("INSERT INTO exam_form(id,blueprint_version_id,label,status) VALUES (?,?,?,'ACTIVE')",
                otherForm, DemoDataSeeder.id("UTBK:blueprint-version"), "Outside set " + otherForm);
        for (UUID form : Arrays.asList(otherForm, null)) {
            UUID score = completed(outsider, "UTBK", Instant.now(), form, 99);
            assertThatThrownBy(() -> jdbc.update("""
                    INSERT INTO leaderboard_entry(cohort_id,user_id,score_run_id,rank,display_name_snapshot)
                    VALUES (?,?,?,3,'Siswa')
                    """, cohort, outsider.id, score))
                    .hasMessageContaining("Leaderboard entry requires a matching result");
        }
        jdbc.update("UPDATE leaderboard_cohort SET status='ARCHIVED' WHERE id=?", cohort);
    }

    /** Returns the current streak, which must not change when the result is released. */
    private int assertCompetitionResultWithheld(Browser participant, UUID attempt) throws Exception {
        String route = "/users/current/attempts/" + attempt;
        assertThat(participant.send("GET", route + "/result", null, 409).get("code").asString()).isEqualTo("RESULT_EMBARGOED");
        assertThat(participant.send("GET", route + "/review", null, 409).get("code").asString()).isEqualTo("RESULT_EMBARGOED");
        var question = participant.send("GET", route + "/questions/1", null, 200);
        assertThat(question.get("explanation").isNull()).isTrue();
        assertThat(question.get("options").get(0).get("correct").isNull()).isTrue();
        var history = item(participant.send("GET", "/users/current/attempts", null, 200), "id", attempt);
        assertThat(history.get("total_score").isNull()).isTrue();
        assertThat(history.get("details").isNull()).isTrue();
        assertThat(item(participant.send("GET", "/users/current/learning-history", null, 200).get("items"), "attemptId", attempt)
                .get("totalScore").isNull()).isTrue();
        UUID tryout = DemoDataSeeder.id("UTBK:blueprint");
        assertThat(item(participant.send("GET", "/tryouts", null, 200), "id", tryout).get("latest_score").isNull()).isTrue();
        assertThat(item(participant.send("GET", "/catalog/tryouts?category=UTBK&limit=100", null, 200).get("items"), "id", tryout)
                .get("latestScore").isNull()).isTrue();
        var dashboard = participant.send("GET", "/users/current/dashboard", null, 200);
        assertThat(dashboard.get("scoreGroups").isEmpty()).isTrue();
        return dashboard.get("currentStreakDays").asInt();
    }

    private void assertCompetitionResultReleased(Browser participant, UUID attempt, int score, int streak) throws Exception {
        String route = "/users/current/attempts/" + attempt;
        assertThat(participant.send("GET", route + "/result", null, 200).get("totalScore").asInt()).isEqualTo(score);
        assertThat(participant.send("GET", route + "/review", null, 200).isEmpty()).isFalse();
        assertThat(participant.send("GET", route + "/questions/1", null, 200).get("options").get(0).get("correct").isNull()).isFalse();
        assertThat(item(participant.send("GET", "/users/current/attempts", null, 200), "id", attempt)
                .get("total_score").asInt()).isEqualTo(score);
        assertThat(item(participant.send("GET", "/users/current/learning-history", null, 200).get("items"), "attemptId", attempt)
                .get("totalScore").asInt()).isEqualTo(score);
        UUID tryout = DemoDataSeeder.id("UTBK:blueprint");
        assertThat(item(participant.send("GET", "/tryouts", null, 200), "id", tryout).get("latest_score").asInt()).isEqualTo(score);
        assertThat(item(participant.send("GET", "/catalog/tryouts?category=UTBK&limit=100", null, 200).get("items"), "id", tryout)
                .get("latestScore").asInt()).isEqualTo(score);
        var dashboard = participant.send("GET", "/users/current/dashboard", null, 200);
        assertThat(dashboard.get("scoreGroups").get(0).get("average").asInt()).isEqualTo(score);
        assertThat(dashboard.get("currentStreakDays").asInt()).isEqualTo(streak);
    }

    private static JsonNode item(JsonNode items, String key, UUID id) {
        for (var item : items) if (item.get(key).asString().equals(id.toString())) return item;
        throw new AssertionError("Missing " + key + " " + id);
    }

    /** Pins the variant before the attempt starts, because the service otherwise picks it from a hash. */
    private void finishWeeklyVariant(Browser participant, UUID cohort, UUID formSet, int variant, int points) throws Exception {
        String route = "/leaderboards/cohorts/" + cohort;
        participant.send("POST", route + "/registrations", null, 200);
        UUID form = jdbc.queryForObject("SELECT id FROM exam_form WHERE form_set_id=? AND variant_number=?", UUID.class, formSet, variant);
        jdbc.update("INSERT INTO leaderboard_form_assignment(cohort_id,user_id,form_id) VALUES (?,?,?)", cohort, participant.id, form);
        UUID attempt = UUID.fromString(participant.send("POST", route + "/attempts", null, 200).get("attemptId").asString());
        assertThat(jdbc.queryForObject("SELECT form_id FROM attempt WHERE id=?", UUID.class, attempt)).isEqualTo(form);
        jdbc.update("""
                UPDATE attempt SET status='COMPLETED',terminal_reason='SUBMITTED',finalized_at=started_at+interval '20 minutes'
                WHERE id=?
                """, attempt);
        jdbc.update("""
                INSERT INTO score_run(id,attempt_id,policy_version,input_hash,total_score,details,scoring_policy_id)
                VALUES (?,?,'DEMO_BINARY:1',?,?,'{"correct":7}'::jsonb,?)
                """, UUID.randomUUID(), attempt, "4".repeat(64), points, DemoDataSeeder.id("policy"));
    }

    @Test
    void weeklyPerformanceRankingIsReadableWithoutPublication() throws Exception {
        var viewer = new Browser().register();
        viewer.send("PATCH", "/users/current/privacy", "{\"leaderboardOptIn\":true}", 200);
        UUID form = UUID.randomUUID();
        UUID cohort = UUID.randomUUID();
        jdbc.update("INSERT INTO exam_form(id,blueprint_version_id,label,status) VALUES (?,?,?,'ACTIVE')",
                form, DemoDataSeeder.id("UTBK:blueprint-version"), "Performance " + form);
        jdbc.update("""
                INSERT INTO leaderboard_cohort(id,form_id,scoring_policy_id,period_start,period_end,attempt_policy,status,
                  cohort_type,publication_at)
                VALUES (?,?,?,now()-interval '1 hour',now()+interval '1 day','BEST','ACTIVE','WEEKLY_PERFORMANCE',now()+interval '2 days')
                """, cohort, form, DemoDataSeeder.id("policy"));
        UUID score = completed(viewer, "UTBK", Instant.now(), form, 66);
        jdbc.update("INSERT INTO leaderboard_entry(cohort_id,user_id,score_run_id,rank,display_name_snapshot) VALUES (?,?,?,1,'Siswa')",
                cohort, viewer.id, score);

        var entries = viewer.send("GET", "/leaderboards/cohorts/" + cohort + "/entries", null, 200);
        assertThat(entries.get("items").get(0).get("totalScore").asInt()).isEqualTo(66);
        var policy = entries.get("rankingPolicy");
        assertThat(policy.get("attemptPolicy").asString()).isEqualTo("BEST");
        assertThat(policy.get("scorePolicy").asString()).isEqualTo("COHORT_SCORE");
        assertThat(policy.get("integrityReviewRequired").asBoolean()).isFalse();
        assertThat(viewer.send("GET", "/leaderboard?category=UTBK", null, 200).size()).isEqualTo(1);
        jdbc.update("UPDATE leaderboard_cohort SET status='ARCHIVED' WHERE id=?", cohort);
    }
}
