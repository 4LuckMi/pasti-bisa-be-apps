package com.pasti_bisa.backend;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.content.adapter.out.demo.DemoDataSeeder;
import com.pasti_bisa.backend.modules.exam.application.EngagementService;
import com.pasti_bisa.backend.modules.exam.application.LeaderboardEventService;
import com.pasti_bisa.backend.modules.exam.application.dto.EngagementDtos.*;
import com.pasti_bisa.backend.modules.exam.application.dto.LeaderboardEventDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Every exam admin mutation leaves one audit record, and only when it commits. */
@ActiveProfiles("demo")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ExamAdminAuditIntegrationTests {
    private static final String LEADERBOARDS = "/api/v1/admin/leaderboards";
    private static final String ENGAGEMENT = "/api/v1/admin/engagement";
    private static final String PASSWORD = "InternalVerify123!";

    @LocalServerPort int port;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired LeaderboardEventService leaderboards;
    @Autowired EngagementService engagement;
    @Autowired PlatformTransactionManager transactions;

    private final List<UUID> cohorts = new ArrayList<>();
    private Browser admin;
    private Browser student;

    private record Reply(JsonNode body, String requestId) {}

    private record Audit(UUID actor, String action, String entityType, String reason, String requestId, JsonNode before, JsonNode after) {}

    private class Browser {
        final HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();
        String csrf;
        String email;
        UUID id;

        Reply send(String method, String path, Object body, int expected, String key) throws Exception {
            var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
            if (csrf != null) request.header("X-CSRF-TOKEN", csrf);
            if (key != null) request.header("Idempotency-Key", key);
            if (body != null) request.header("Content-Type", "application/json");
            var publisher = body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body));
            var response = client.send(request.method(method, publisher).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).as(method + " " + path + " " + response.body()).isEqualTo(expected);
            return new Reply(response.body().isBlank() ? null : json.readTree(response.body()),
                response.headers().firstValue("X-Request-ID").orElse(null));
        }

        Reply post(String path, Object body) throws Exception {
            return send("POST", path, body, 200, null);
        }

        Browser register() throws Exception {
            refreshCsrf();
            email = "exam-audit-" + UUID.randomUUID() + "@example.com";
            var account = send("POST", "/api/v1/auth/register",
                Map.of("email", email, "displayName", "Exam Audit Test", "password", PASSWORD), 201, null);
            id = UUID.fromString(account.body().get("user").get("id").asString());
            return this;
        }

        void login() throws Exception {
            refreshCsrf();
            send("POST", "/api/v1/auth/login", Map.of("email", email, "password", PASSWORD), 200, null);
        }

        private void refreshCsrf() throws Exception {
            csrf = send("GET", "/api/v1/csrf", null, 200, null).body().get("token").asString();
        }
    }

    @BeforeEach
    void actors() throws Exception {
        admin = new Browser().register();
        jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,'PLATFORM_ADMIN')", admin.id);
        admin.login();
        student = new Browser().register();
    }

    @AfterEach
    void restoreFixtures() {
        // Other suites share this database: leave no active cohort or second admin behind.
        cohorts.forEach(id -> jdbc.update("UPDATE leaderboard_cohort SET status='ARCHIVED' WHERE id=?", id));
        jdbc.update("DELETE FROM user_role WHERE user_id=? AND role_code='PLATFORM_ADMIN'", admin.id);
        jdbc.update("""
            UPDATE goal_configuration
            SET daily_target_questions=20,daily_target_minutes=20,weekly_target_sessions=5
            WHERE membership_tier='FREE' AND active
            """);
    }

    @Test
    void eventLifecycleIsAudited() throws Exception {
        var request = eventRequest();
        var created = admin.post(LEADERBOARDS, request);
        UUID cohort = track(created.body());
        var creation = onlyAudit(cohort, "LEADERBOARD_EVENT_CREATED");
        assertRecorded(creation, created, "LEADERBOARD_COHORT");
        assertThat(creation.before()).isNull();
        assertThat(creation.after().get("code").asString()).isEqualTo(request.code());

        assertTransition(cohort, "/open", "LEADERBOARD_EVENT_OPENED", "DRAFT", "OPEN");
        finishAttempt(cohort);
        assertTransition(cohort, "/close", "LEADERBOARD_EVENT_CLOSED", "OPEN", "CLOSED");
        assertTransition(cohort, "/recalculate", "LEADERBOARD_RANKING_RECALCULATED", "CLOSED", "REVIEWING");

        String participant = LEADERBOARDS + "/" + cohort + "/participants/" + student.id;
        var disqualified = admin.post(participant + "/disqualify", Map.of("reason", "Pelanggaran terbukti"));
        var disqualification = onlyAudit(cohort, "LEADERBOARD_PARTICIPANT_DISQUALIFIED");
        assertRecorded(disqualification, disqualified, "LEADERBOARD_COHORT");
        assertThat(disqualification.reason()).isEqualTo("Pelanggaran terbukti");
        assertThat(disqualification.before().get("decision").asString()).isEqualTo("APPROVED");
        assertThat(disqualification.after().get("decision").asString()).isEqualTo("DISQUALIFIED");
        assertThat(disqualification.after().get("participantStatus").asString()).isEqualTo("DISQUALIFIED");
        assertThat(disqualification.after().get("userId").asString()).isEqualTo(student.id.toString());

        var approved = admin.post(participant + "/approve", Map.of("reason", "Banding diterima"));
        var approval = onlyAudit(cohort, "LEADERBOARD_PARTICIPANT_APPROVED");
        assertRecorded(approval, approved, "LEADERBOARD_COHORT");
        assertThat(approval.reason()).isEqualTo("Banding diterima");
        assertThat(approval.before().get("decision").asString()).isEqualTo("DISQUALIFIED");
        assertThat(approval.after().get("decision").asString()).isEqualTo("APPROVED");

        assertTransition(cohort, "/publish", "LEADERBOARD_RANKING_PUBLISHED", "REVIEWING", "PUBLISHED");
        assertThat(auditCount(cohort)).isEqualTo(7);
    }

    @Test
    void weeklyChallengeCreationIsAudited() throws Exception {
        var request = weeklyRequest(balancedFormSet());
        var created = admin.post(LEADERBOARDS + "/weekly-challenges", request);
        UUID cohort = track(created.body());
        var audit = onlyAudit(cohort, "WEEKLY_CHALLENGE_CREATED");
        assertRecorded(audit, created, "LEADERBOARD_COHORT");
        assertThat(audit.after().get("formSetId").asString()).isEqualTo(request.formSetId().toString());
    }

    @Test
    void goalConfigurationIsAudited() throws Exception {
        int previous = activeGoalVersion();
        var response = admin.post(ENGAGEMENT + "/goals", goalRequest());
        UUID id = jdbc.queryForObject("SELECT id FROM goal_configuration WHERE membership_tier='FREE' AND active", UUID.class);
        var audit = onlyAudit(id, "GOAL_CONFIGURED");
        assertRecorded(audit, response, "GOAL_CONFIGURATION");
        assertThat(audit.reason()).isEqualTo("Audit goal");
        assertThat(audit.before().get("version").asInt()).isEqualTo(previous);
        assertThat(audit.after().get("version").asInt()).isEqualTo(previous + 1);
        assertThat(audit.after().get("dailyTargetQuestions").asInt()).isEqualTo(25);
    }

    @Test
    void snapshotIsAuditedOnceWhenRepeated() throws Exception {
        UUID cohort = createEvent();
        String path = ENGAGEMENT + "/leaderboards/" + cohort + "/snapshots";
        var created = admin.post(path, null);
        var repeated = admin.post(path, null);
        assertThat(repeated.body().get("id")).isEqualTo(created.body().get("id"));
        var audit = onlyAudit(cohort, "LEADERBOARD_SNAPSHOT_CREATED");
        assertRecorded(audit, created, "LEADERBOARD_COHORT");
        assertThat(audit.after().get("id")).isEqualTo(created.body().get("id"));
    }

    @Test
    void pointsAdjustmentIsAuditedOnceWhenReplayed() throws Exception {
        String key = UUID.randomUUID().toString();
        var request = new PointsAdjustmentRequest(student.id, 200, "Audit points");
        var adjusted = admin.send("POST", ENGAGEMENT + "/points/adjustments", request, 200, key);
        admin.send("POST", ENGAGEMENT + "/points/adjustments", request, 200, key);
        var audit = onlyAudit(student.id, "POINTS_ADJUSTED");
        assertRecorded(audit, adjusted, "POINTS_ACCOUNT");
        assertThat(audit.reason()).isEqualTo("Audit points");
        assertThat(audit.before()).isEqualTo(json.readTree("{\"balance\":0}"));
        assertThat(audit.after()).isEqualTo(json.readTree("{\"balance\":200}"));

        admin.send("POST", ENGAGEMENT + "/points/adjustments", new PointsAdjustmentRequest(student.id, -500, "Too much"), 409,
            UUID.randomUUID().toString());
        assertThat(auditCount(student.id)).isEqualTo(1);
    }

    @Test
    void servicesRejectCallersWithoutAnActiveAdminRole() throws Exception {
        UUID cohort = createEvent();
        long before = totalAudits();
        List<ThrowingCallable> mutations = List.of(
            () -> leaderboards.create(student.email, eventRequest(), "denied"),
            () -> leaderboards.createWeekly(student.email, weeklyRequest(UUID.randomUUID()), "denied"),
            () -> leaderboards.open(student.email, cohort, "denied"),
            () -> leaderboards.close(student.email, cohort, "denied"),
            () -> leaderboards.recalculate(student.email, cohort, "denied"),
            () -> leaderboards.publish(student.email, cohort, "denied"),
            () -> leaderboards.decide(student.email, cohort, student.id, true, "denied", "denied"),
            () -> engagement.configureGoal(student.email, goalRequest(), "denied"),
            () -> engagement.snapshot(student.email, cohort, "denied"),
            () -> engagement.adjust(student.email, new PointsAdjustmentRequest(student.id, 10, "denied"), "denied-key", "denied"));
        assertThat(mutations).allSatisfy(mutation -> assertThatThrownBy(mutation)
            .isInstanceOfSatisfying(BusinessException.class, error -> assertThat(error.code()).isEqualTo("ACCESS_DENIED")));
        student.send("POST", LEADERBOARDS + "/" + cohort + "/open", null, 403, null);
        assertThat(totalAudits()).isEqualTo(before);
        assertThat(eventStatus(cohort)).isEqualTo("DRAFT");
    }

    @Test
    void rejectedMutationsKeepTheirErrorsAndLeaveNoAudit() throws Exception {
        UUID missing = UUID.randomUUID();
        assertError(admin.send("POST", LEADERBOARDS + "/" + missing + "/open", null, 409, null), "EVENT_CANNOT_OPEN");
        assertError(admin.send("POST", LEADERBOARDS + "/" + missing + "/close", null, 409, null), "EVENT_CANNOT_CLOSE");
        assertError(admin.send("POST", LEADERBOARDS + "/" + missing + "/recalculate", null, 409, null), "EVENT_NOT_READY_FOR_RANKING");
        assertError(admin.send("POST", LEADERBOARDS + "/" + missing + "/publish", null, 409, null), "EVENT_NOT_READY_TO_PUBLISH");
        assertError(admin.send("POST", LEADERBOARDS + "/" + missing + "/participants/" + student.id + "/approve",
            Map.of("reason", "Missing"), 404, null), "INTEGRITY_REVIEW_NOT_FOUND");
        assertThat(auditCount(missing)).isZero();
    }

    @Test
    void rollbackRemovesTheMutationAndItsAudit() throws Exception {
        UUID cohort = createEvent();
        long before = totalAudits();
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            leaderboards.open(admin.email, cohort, "rolled-back");
            engagement.adjust(admin.email, new PointsAdjustmentRequest(student.id, 50, "Rolled back"), "rolled-back-key", "rolled-back");
            assertThat(totalAudits()).isEqualTo(before + 2);
            status.setRollbackOnly();
        });
        assertThat(totalAudits()).isEqualTo(before);
        assertThat(eventStatus(cohort)).isEqualTo("DRAFT");
        assertThat(engagement.points(student.email).balance()).isZero();
    }

    @Test
    void failedAuditRollsBackTheMutation() throws Exception {
        UUID cohort = createEvent();
        int goalVersion = activeGoalVersion();
        String invalidRequestId = "x".repeat(101); // audit_event.request_id holds 100 characters
        assertThatThrownBy(() -> leaderboards.open(admin.email, cohort, invalidRequestId)).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> engagement.configureGoal(admin.email, goalRequest(), invalidRequestId))
            .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> engagement.adjust(admin.email, new PointsAdjustmentRequest(student.id, 50, "No audit"),
            "failed-audit-key", invalidRequestId)).isInstanceOf(DataAccessException.class);
        assertThat(eventStatus(cohort)).isEqualTo("DRAFT");
        assertThat(activeGoalVersion()).isEqualTo(goalVersion);
        assertThat(engagement.points(student.email).balance()).isZero();
    }

    private void assertTransition(UUID cohort, String path, String action, String from, String to) throws Exception {
        var response = admin.post(LEADERBOARDS + "/" + cohort + path, null);
        var audit = onlyAudit(cohort, action);
        assertRecorded(audit, response, "LEADERBOARD_COHORT");
        assertThat(audit.before().get("status").asString()).isEqualTo(from);
        assertThat(audit.after().get("status").asString()).isEqualTo(to);
    }

    private void assertRecorded(Audit audit, Reply response, String entityType) {
        assertThat(audit.actor()).isEqualTo(admin.id);
        assertThat(audit.entityType()).isEqualTo(entityType);
        assertThat(audit.reason()).isNotBlank();
        assertThat(audit.requestId()).isNotBlank().isEqualTo(response.requestId());
    }

    private static void assertError(Reply response, String code) {
        assertThat(response.body().get("code").asString()).isEqualTo(code);
    }

    private Audit onlyAudit(UUID entity, String action) {
        var found = jdbc.query("""
            SELECT actor_id,action,entity_type,reason,request_id,before_redacted::text,after_redacted::text
            FROM audit_event WHERE entity_id=? AND action=?
            """, (r, n) -> new Audit(r.getObject("actor_id", UUID.class), r.getString("action"), r.getString("entity_type"),
                r.getString("reason"), r.getString("request_id"), tree(r.getString("before_redacted")), tree(r.getString("after_redacted"))),
            entity, action);
        assertThat(found).as(action).hasSize(1);
        return found.getFirst();
    }

    private JsonNode tree(String value) {
        return value == null ? null : json.readTree(value);
    }

    private long auditCount(UUID entity) {
        return jdbc.queryForObject("SELECT count(*) FROM audit_event WHERE entity_id=?", Long.class, entity);
    }

    private long totalAudits() {
        return jdbc.queryForObject("SELECT count(*) FROM audit_event", Long.class);
    }

    private String eventStatus(UUID cohort) {
        return jdbc.queryForObject("SELECT event_status FROM leaderboard_cohort WHERE id=?", String.class, cohort);
    }

    private int activeGoalVersion() {
        return jdbc.queryForObject("SELECT version FROM goal_configuration WHERE membership_tier='FREE' AND active", Integer.class);
    }

    private static GoalConfigurationRequest goalRequest() {
        return new GoalConfigurationRequest("FREE", 25, 30, 6, "Audit goal");
    }

    private UUID createEvent() throws Exception {
        return track(admin.post(LEADERBOARDS, eventRequest()).body());
    }

    private UUID track(JsonNode build) {
        UUID cohort = UUID.fromString(build.get("cohortId").asString());
        cohorts.add(cohort);
        return cohort;
    }

    private CreateEventRequest eventRequest() {
        UUID form = UUID.randomUUID();
        jdbc.update("INSERT INTO exam_form(id,blueprint_version_id,label,status) VALUES(?,?,?,'PUBLISHED')",
            form, DemoDataSeeder.id("UTBK:blueprint-version"), "Audit event " + form);
        Instant now = Instant.now();
        return new CreateEventRequest("AUDIT-" + form, "Audit event", form, DemoDataSeeder.id("policy"), now.minusSeconds(3600),
            now.plusSeconds(3600), now.minusSeconds(60), now.plusSeconds(7200), now.plusSeconds(10800));
    }

    private static CreateWeeklyChallengeRequest weeklyRequest(UUID formSet) {
        Instant now = Instant.now();
        return new CreateWeeklyChallengeRequest("AUDIT-" + formSet, "Audit challenge", formSet, now.minusSeconds(3600),
            now.plusSeconds(3600), now.minusSeconds(60), now.plusSeconds(7200), now.plusSeconds(10800));
    }

    private UUID balancedFormSet() {
        UUID set = UUID.randomUUID();
        UUID version = DemoDataSeeder.id("UTBK:blueprint-version");
        jdbc.update("""
            INSERT INTO exam_form_set(id,blueprint_version_id,delivery_mode,variant_count,composition_signature,
              generation_seed,status,created_by,published_at)
            VALUES(?,?,'BALANCED_VARIANTS',1,?,?,'PUBLISHED',?,now())
            """, set, version, "a".repeat(64), "audit-" + set, admin.id);
        jdbc.update("""
            INSERT INTO exam_form(id,blueprint_version_id,label,status,form_set_id,variant_number,composition_signature)
            VALUES(?,?,?,'PUBLISHED',?,1,?)
            """, UUID.randomUUID(), version, "Audit variant " + set, set, "a".repeat(64));
        return set;
    }

    /** Gives the student one scored attempt and moves every event window into the past. */
    private void finishAttempt(UUID cohort) {
        UUID attempt = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO attempt(id,user_id,blueprint_version_id,form_id,leaderboard_cohort_id,mode,status,idempotency_key,
              started_at,deadline_at,finalized_at,terminal_reason)
            SELECT ?,?,f.blueprint_version_id,f.id,h.id,'TRYOUT','COMPLETED',?,now()-interval '20 minutes',
              now()+interval '30 minutes',now(),'SUBMITTED'
            FROM leaderboard_cohort h JOIN exam_form f ON f.id=h.form_id WHERE h.id=?
            """, attempt, student.id, attempt.toString(), cohort);
        jdbc.update("""
            INSERT INTO score_run(id,attempt_id,policy_version,input_hash,total_score,details,scoring_policy_id)
            VALUES(?,?,'DEMO_BINARY:1',?,88,'{"correct":8}'::jsonb,?)
            """, UUID.randomUUID(), attempt, "3".repeat(64), DemoDataSeeder.id("policy"));
        jdbc.update("INSERT INTO leaderboard_participant(cohort_id,user_id,status,attempt_id) VALUES(?,?,'STARTED',?)",
            cohort, student.id, attempt);
        jdbc.update("UPDATE user_profile SET leaderboard_opt_in=true WHERE user_id=?", student.id);
        jdbc.update("""
            UPDATE leaderboard_cohort
            SET registration_end=now()-interval '2 seconds',attempt_end=now()-interval '1 second',
              period_end=now()-interval '1 second',publication_at=now()
            WHERE id=?
            """, cohort);
    }
}
