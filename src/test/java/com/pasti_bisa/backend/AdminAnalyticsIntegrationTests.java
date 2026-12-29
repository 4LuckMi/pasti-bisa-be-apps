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
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;
import com.pasti_bisa.backend.shared.security.RequestRateLimiter;
import com.pasti_bisa.backend.modules.operations.adapter.in.worker.DataRetentionWorker;

@ActiveProfiles("demo")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class AdminAnalyticsIntegrationTests {
    @LocalServerPort int port;@Autowired JdbcTemplate jdbc;@Autowired NamedParameterJdbcTemplate namedJdbc;@Autowired JsonMapper json;
    class Browser {
        final HttpClient client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build();String csrf,email;UUID id;
        JsonNode send(String method,String path,Object body,int expected)throws Exception{
            var request=HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/v1"+path));if(csrf!=null)request.header("X-CSRF-TOKEN",csrf);
            byte[] encoded=body==null?null:json.writeValueAsBytes(body);if(encoded!=null)request.header("Content-Type","application/json");
            var response=client.send(request.method(method,encoded==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofByteArray(encoded)).build(),HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).as(method+" "+path+" "+response.body()).isEqualTo(expected);return response.body().isBlank()?null:json.readTree(response.body());
        }
        Browser register()throws Exception{csrf=send("GET","/csrf",null,200).get("token").asString();email="analytics-"+UUID.randomUUID()+"@example.com";var response=send("POST","/auth/register",Map.of("email",email,"displayName","Analytics Test","password","AnalyticsVerify123!"),201);id=UUID.fromString(response.get("user").get("id").asString());return this;}
        void admin()throws Exception{jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'PLATFORM_ADMIN')",id);send("POST","/auth/login",Map.of("email",email,"password","AnalyticsVerify123!"),200);}
    }
    @Test void analyticsAreAuthoritativePrivateAndCurrencySafe()throws Exception{
        Browser customer=new Browser().register(),admin=new Browser().register();admin.admin();
        Instant now=Instant.now(),from=now.minus(Duration.ofDays(2)),to=now.plus(Duration.ofMinutes(1));UUID plan=UUID.randomUUID();String code="AN-"+plan,source="campaign-"+UUID.randomUUID();
        jdbc.update("INSERT INTO plan(id,code,name,months,amount_minor,currency,benefits,active,family_code,revision) VALUES(?,?,'Analytics plan',1,99000,'IDR','{}',true,?,1)",plan,code,code);
        UUID paidIdr=order(customer.id,plan,code,"IDR",99000,"PAID"),paidUsd=order(customer.id,plan,code,"USD",1200,"PAID");
        Map<String,Object> access=Map.of("clientEventId",UUID.randomUUID(),"visitorId","browser-private-id","source",source,"type","ACCESS","path","/");
        var accepted=customer.send("POST","/visitor-events",access,202);assertThat(accepted.get("replayed").asBoolean()).isFalse();
        assertThat(customer.send("POST","/visitor-events",access,202).get("replayed").asBoolean()).isTrue();
        customer.send("POST","/visitor-events",Map.of("clientEventId",UUID.randomUUID(),"visitorId","browser-private-id","source",source,"type","CHECKOUT","path","/premium","orderId",paidIdr),202);
        customer.send("POST","/visitor-events",Map.of("clientEventId",UUID.randomUUID(),"visitorId","browser-private-id","source",source,"type","EXAM_SESSION","path","/tryout"),202);
        String period="?from="+from+"&to="+to+"&timezone=Asia/Jakarta";
        var overview=admin.send("GET","/admin/analytics/overview"+period,null,200);
        assertThat(overview.get("amountDistribution").valueStream().map(n->n.get("currency").asString())).contains("IDR","USD");
        assertThat(overview.get("amountDistribution").valueStream().filter(n->n.get("currency").asString().equals("IDR")).findFirst().orElseThrow().get("currencyExponent").asInt()).isZero();
        var summary=admin.send("GET","/admin/visitor-analytics/summary"+period+"&source="+source,null,200);
        assertThat(summary.get("totals").get("accessEvents").asLong()).isEqualTo(1);assertThat(summary.get("totals").get("uniqueVisitors").asLong()).isEqualTo(1);
        var events=admin.send("GET","/admin/visitor-analytics/events?from="+from+"&to="+to+"&source="+source+"&type=ACCESS&offset=0&limit=20",null,200);
        assertThat(events.get("total").asLong()).isEqualTo(1);assertThat(events.get("items").get(0).get("visitorId").asString()).hasSize(16).doesNotContain("browser-private-id");
        var users=admin.send("GET","/admin/user-analysis?search="+customer.email+"&role=CUSTOMER&offset=0&limit=20",null,200);
        assertThat(users.get("total").asLong()).isEqualTo(1);
        assertThat(users.get("items").get(0).get("orders").valueStream().map(n->n.get("currency").asString())).containsExactlyInAnyOrder("IDR","USD");
        new Browser().register().send("GET","/admin/analytics/overview"+period,null,403);
        assertThat(paidUsd).isNotNull();
    }
    @Test void publicRateLimitUsesASharedDatabaseWindow(){
        var limiter=new RequestRateLimiter(namedJdbc,Clock.fixed(Instant.parse("2026-12-21T00:00:00Z"),ZoneOffset.UTC),"rate-limit-test-secret-32-characters",true);
        String subject="integration-"+UUID.randomUUID();
        assertThat(limiter.acquire("test",subject,2,Duration.ofMinutes(1)).allowed()).isTrue();
        assertThat(limiter.acquire("test",subject,2,Duration.ofMinutes(1)).allowed()).isTrue();
        var rejected=limiter.acquire("test",subject,2,Duration.ofMinutes(1));
        assertThat(rejected.allowed()).isFalse();assertThat(rejected.retryAfterSeconds()).isEqualTo(60);
    }
    @Test void retentionWorkerPurgesExpiredAnalyticsInBatches(){
        UUID old=UUID.randomUUID(),recent=UUID.randomUUID();
        jdbc.update("INSERT INTO visitor_event(id,client_event_id,visitor_hash,source,event_type,path,occurred_at) VALUES(?,?,?,'retention-test','ACCESS','/',now()-interval '396 days')",old,UUID.randomUUID(),"a".repeat(64));
        jdbc.update("INSERT INTO visitor_event(id,client_event_id,visitor_hash,source,event_type,path,occurred_at) VALUES(?,?,?,'retention-test','ACCESS','/',now())",recent,UUID.randomUUID(),"b".repeat(64));
        try{
            new DataRetentionWorker(namedJdbc,395,100).purge();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM visitor_event WHERE id=?",Integer.class,old)).isZero();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM visitor_event WHERE id=?",Integer.class,recent)).isEqualTo(1);
        }finally{jdbc.update("DELETE FROM visitor_event WHERE id IN (?,?)",old,recent);}
    }
    private UUID order(UUID user,UUID plan,String code,String currency,long amount,String status){UUID id=UUID.randomUUID();jdbc.update("INSERT INTO purchase_order(id,user_id,plan_id,amount_minor,currency,status,idempotency_key,plan_code_snapshot,months_snapshot,benefits_snapshot,provider,updated_at) VALUES(?,?,?,?,?,?,?, ?,1,'{}','TEST',now())",id,user,plan,amount,currency,status,"analytics-"+id,code);return id;}
}
