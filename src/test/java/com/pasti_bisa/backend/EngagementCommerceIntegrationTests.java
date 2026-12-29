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
import com.pasti_bisa.backend.modules.exam.application.EngagementService;
import static org.assertj.core.api.Assertions.*;

@ActiveProfiles("demo")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class EngagementCommerceIntegrationTests {
    @LocalServerPort int port;@Autowired JsonMapper json;@Autowired JdbcTemplate jdbc;@Autowired EngagementService engagement;
    UUID snapshotFixtureCohort;
    @BeforeEach void resetGoalFixture(){jdbc.update("UPDATE goal_configuration SET daily_target_questions=20,daily_target_minutes=20,weekly_target_sessions=5 WHERE membership_tier='FREE'");}
    @AfterEach void restoreFixtures(){
        if(snapshotFixtureCohort!=null)jdbc.update("UPDATE leaderboard_cohort SET status='ARCHIVED' WHERE id=?",snapshotFixtureCohort);
        resetGoalFixture();
    }
    class Browser {
        final HttpClient client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build();String csrf,email;UUID id;
        JsonNode send(String method,String path,Object body,int expected,String key)throws Exception{
            var request=HttpRequest.newBuilder(URI.create("http://localhost:"+port+path));if(csrf!=null)request.header("X-CSRF-TOKEN",csrf);if(key!=null)request.header("Idempotency-Key",key);
            String encoded=body==null?null:body instanceof String s?s:json.writeValueAsString(body);if(encoded!=null)request.header("Content-Type","application/json");
            var response=client.send(request.method(method,encoded==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(encoded)).build(),HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).as(method+" "+path+" "+response.body()).isEqualTo(expected);return response.body().isBlank()?null:json.readTree(response.body());
        }
        Browser register()throws Exception{csrf=send("GET","/api/v1/csrf",null,200,null).get("token").asString();email="engagement-"+UUID.randomUUID()+"@example.com";
            var response=send("POST","/api/v1/auth/register",Map.of("email",email,"displayName","Engagement Test","password","InternalVerify123!"),201,null);id=UUID.fromString(response.get("user").get("id").asString());return this;}
        void login()throws Exception{csrf=send("GET","/api/v1/csrf",null,200,null).get("token").asString();send("POST","/api/v1/auth/login",Map.of("email",email,"password","InternalVerify123!"),200,null);}
    }
    @Test void goalsPointsRedemptionSnapshotsAndDisabledMidtransAreSafe()throws Exception{
        Browser admin=new Browser().register();jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'PLATFORM_ADMIN')",admin.id);admin.login();
        Browser student=new Browser().register();
        var dashboard=student.send("GET","/api/v1/users/current/dashboard",null,200,null);
        assertThat(dashboard.get("dailyGoal").get("targetQuestions").asInt()).isEqualTo(20);
        assertThat(dashboard.get("dailyStudyGoal").get("targetMinutes").asInt()).isEqualTo(20);
        assertThat(dashboard.get("weeklyGoal").get("targetSessions").asInt()).isEqualTo(5);
        assertThat(dashboard.get("weeklyGoal").get("days").size()).isEqualTo(7);
        assertThat(dashboard.get("points").get("balance").asInt()).isZero();
        String adjustmentKey=UUID.randomUUID().toString();admin.send("POST","/api/v1/admin/engagement/points/adjustments",Map.of("userId",student.id,"delta",200,"reason","Integration points fixture"),200,adjustmentKey);
        assertThat(student.send("GET","/api/v1/users/current/points",null,200,null).get("balance").asInt()).isEqualTo(200);
        String redemptionKey=UUID.randomUUID().toString();var redeemed=student.send("POST","/api/v1/points/redemptions",Map.of("productCode","TRYOUT_PLUS_1"),200,redemptionKey);
        assertThat(redeemed.get("balance").asInt()).isEqualTo(100);
        assertThat(student.send("POST","/api/v1/points/redemptions",Map.of("productCode","TRYOUT_PLUS_1"),200,redemptionKey).get("ledgerId")).isEqualTo(redeemed.get("ledgerId"));
        UUID plan=UUID.randomUUID();
        String planCode="COMMERCE-"+plan;
        jdbc.update("""
            INSERT INTO plan(
                id,code,name,months,amount_minor,currency,benefits,active,family_code,revision
            ) VALUES(?,?,'Commerce fixture',1,50000,'IDR','{}',true,?,1)
            """,plan,planCode,planCode);
        assertThat(student.send("POST","/api/v1/checkout-sessions",Map.of("planId",plan),503,UUID.randomUUID().toString()).get("code").asString()).isEqualTo("PAYMENT_PROVIDER_NOT_CONFIGURED");
        UUID form=UUID.randomUUID();
        jdbc.update("INSERT INTO exam_form(id,blueprint_version_id,label,status) VALUES(?,?,?,'PUBLISHED')",
                form,DemoDataSeeder.id("UTBK:blueprint-version"),"Engagement snapshot "+form);
        UUID cohort=UUID.randomUUID();snapshotFixtureCohort=cohort;
        jdbc.update("INSERT INTO leaderboard_cohort(id,form_id,scoring_policy_id,period_start,period_end,attempt_policy,status) VALUES(?,?,?,now(),now()+interval '1 day','BEST','ACTIVE')",
                cohort,form,DemoDataSeeder.id("policy"));
        var snapshot=admin.send("POST","/api/v1/admin/engagement/leaderboards/"+cohort+"/snapshots",null,200,null);
        assertThat(admin.send("POST","/api/v1/admin/engagement/leaderboards/"+cohort+"/snapshots",null,200,null).get("id")).isEqualTo(snapshot.get("id"));
        admin.send("POST","/api/v1/admin/engagement/goals",Map.of("membershipTier","FREE","dailyTargetQuestions",25,"weeklyTargetSessions",6,"reason","Integration config"),200,null);
        assertThat(student.send("GET","/api/v1/users/current/dashboard",null,200,null).get("dailyGoal").get("targetQuestions").asInt()).isEqualTo(25);
        var anonymous=HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/v1/payments/webhooks/midtrans")).header("Content-Type","application/json")
            .POST(HttpRequest.BodyPublishers.ofString("{\"order_id\":\"invalid\",\"transaction_status\":\"settlement\"}")).build(),HttpResponse.BodyHandlers.ofString());
        assertThat(anonymous.statusCode()).isEqualTo(400);assertThat(json.readTree(anonymous.body()).get("code").asString()).isEqualTo("VALIDATION_FAILED");
        String oversized="{\"order_id\":\""+"x".repeat(17000)+"\"}";
        var rejected=HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/v1/payments/webhooks/midtrans")).header("Content-Type","application/json")
            .POST(HttpRequest.BodyPublishers.ofString(oversized)).build(),HttpResponse.BodyHandlers.ofString());
        assertThat(rejected.statusCode()).isEqualTo(413);assertThat(json.readTree(rejected.body()).get("code").asString()).isEqualTo("PAYLOAD_TOO_LARGE");
    }
    @Test void freeGoalRewardsUseStudyMinutesAndAreIdempotent()throws Exception{
        Browser student=new Browser().register();
        jdbc.update("UPDATE goal_configuration SET daily_target_minutes=20,weekly_target_sessions=1 WHERE membership_tier='FREE' AND active");
        UUID attempt=UUID.randomUUID();
        jdbc.update("""
            INSERT INTO attempt(id,user_id,blueprint_version_id,mode,status,idempotency_key,started_at,deadline_at,
              finalized_at,last_activity_at,terminal_reason)
            VALUES(?,?,?,'TRYOUT','COMPLETED',?,now()-interval '20 minutes',now()+interval '30 minutes',now(),now(),'SUBMITTED')
            """,attempt,student.id,DemoDataSeeder.id("UTBK:blueprint-version"),"goal-"+attempt);
        engagement.awardAttempt(attempt);engagement.awardAttempt(attempt);
        var points=student.send("GET","/api/v1/users/current/points",null,200,null);
        assertThat(points.get("balance").asInt()).isEqualTo(90);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM points_ledger WHERE user_id=?",Integer.class,student.id)).isEqualTo(3);
        var dashboard=student.send("GET","/api/v1/users/current/dashboard",null,200,null);
        assertThat(dashboard.get("dailyStudyGoal").get("completed").asBoolean()).isTrue();
        assertThat(dashboard.get("weeklyGoal").get("completed").asBoolean()).isTrue();
    }
}
