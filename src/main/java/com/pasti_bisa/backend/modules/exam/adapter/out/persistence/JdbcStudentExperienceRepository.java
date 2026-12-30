package com.pasti_bisa.backend.modules.exam.adapter.out.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.modules.exam.application.MembershipTimelineProjector;
import com.pasti_bisa.backend.modules.exam.application.StudentExperienceRepository;
import com.pasti_bisa.backend.modules.exam.application.ScoringProgress;
import com.pasti_bisa.backend.modules.exam.application.dto.StudentExperienceDtos.*;
import com.pasti_bisa.backend.modules.exam.application.dto.StudentLearningDtos.QuotaResponse;
import com.pasti_bisa.backend.shared.web.*;

/** Read models only. Exam writes and frozen scoring snapshots remain in ExamRepository. */
@Repository
public class JdbcStudentExperienceRepository implements StudentExperienceRepository {
    private final NamedParameterJdbcTemplate jdbc;
    private static final ZoneId WIB=ZoneId.of("Asia/Jakarta");
    public JdbcStudentExperienceRepository(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}
    private static Instant time(ResultSet r,String key)throws SQLException{
        var t=r.getObject(key,OffsetDateTime.class);return t==null?null:t.toInstant();
    }
    private static final String HISTORY="""
            FROM attempt a JOIN app_user u ON u.id=a.user_id
            JOIN blueprint_version v ON v.id=a.blueprint_version_id
            JOIN blueprint b ON b.id=v.blueprint_id JOIN exam_type e ON e.id=b.exam_type_id
            JOIN exam_category c ON c.id=e.category_id
            LEFT JOIN LATERAL (SELECT (s.filters->>'topicId')::uuid AS topic_id FROM blueprint_section s
              WHERE s.blueprint_version_id=v.id AND a.mode='PRACTICE' ORDER BY s.position LIMIT 1) scope ON true
            LEFT JOIN topic t ON t.id=scope.topic_id
            LEFT JOIN LATERAL (SELECT total_score,policy_version,computed_at FROM score_run
              WHERE attempt_id=a.id AND
                """ + CompetitionEmbargoSql.resultReleased("a.id") + """
              ORDER BY computed_at DESC,id DESC LIMIT 1) score ON true
            LEFT JOIN job j ON j.dedup_key='score:'||a.id::text AND j.type='SCORE_ATTEMPT'
            WHERE u.email_canonical=:email
              AND (:category::varchar IS NULL OR c.code=:category)
              AND (:mode::varchar IS NULL OR a.mode=:mode)
              AND (:status::varchar IS NULL OR a.status=:status)
              AND (:search::varchar IS NULL OR position(lower(:search) IN lower(b.title||' '||coalesce(t.name,'')))>0)
              AND (:tryoutId::uuid IS NULL OR (a.mode='TRYOUT' AND b.id=:tryoutId))
              AND (:topicId::uuid IS NULL OR (a.mode='PRACTICE' AND t.id=:topicId))
              AND (:from::timestamptz IS NULL OR a.started_at>=:from)
              AND (:to::timestamptz IS NULL OR a.started_at<:to)
            """;
    private MapSqlParameterSource historyParams(String email,LearningQuery q,Instant from,Instant to){
        return new MapSqlParameterSource("email",email).addValue("category",q.category()).addValue("mode",q.mode())
            .addValue("status",q.status()).addValue("search",q.search()).addValue("tryoutId",q.tryoutId())
            .addValue("topicId",q.topicId()).addValue("from",offset(from)).addValue("to",offset(to))
            .addValue("offset",q.offset()).addValue("limit",q.limit());
    }
    private static OffsetDateTime offset(Instant t){return t==null?null:t.atOffset(ZoneOffset.UTC);}
    private static final RowMapper<HistoryEntry> ENTRY=(r,n)->new HistoryEntry(r.getObject("id",UUID.class),
            r.getObject("blueprint_id",UUID.class),r.getString("title"),r.getString("category"),r.getString("mode"),
            r.getString("status"),r.getString("terminal_reason"),r.getObject("topic_id",UUID.class),r.getString("topic_name"),
            time(r,"started_at"),time(r,"finalized_at"),r.getBigDecimal("total_score"),r.getInt("question_count"),
            r.getInt("duration_seconds"),ScoringProgress.from(r.getString("status"),r.getString("job_status")));
    private static final String ENTRY_COLUMNS="""
            SELECT a.id,b.id AS blueprint_id,b.title,c.code AS category,a.mode,a.status,a.terminal_reason,
              scope.topic_id,t.name AS topic_name,a.started_at,a.finalized_at,score.total_score,v.duration_seconds,
              (SELECT count(*) FROM attempt_item i WHERE i.attempt_id=a.id) AS question_count,j.status AS job_status
            """;
    @Override public HistoryPage history(String email,LearningQuery q,Instant from,Instant to){
        var p=historyParams(email,q,from,to);
        var summary=jdbc.queryForObject("""
                SELECT count(*) AS total,count(*) FILTER(WHERE a.status='COMPLETED') AS completed,
                count(*) FILTER(WHERE a.status='IN_PROGRESS') AS in_progress,
                count(*) FILTER(WHERE a.status='FINALIZING') AS scoring,
                count(*) FILTER(WHERE a.status='FINALIZING' AND (j.status IS NULL OR j.status IN ('FAILED','SUCCEEDED'))) AS failed
                """+HISTORY,p,(r,n)->new HistorySummary(r.getLong("total"),r.getLong("completed"),r.getLong("in_progress"),r.getLong("scoring"),r.getLong("failed")));
        var items=jdbc.query(ENTRY_COLUMNS+HISTORY+" ORDER BY a.started_at DESC,a.id DESC LIMIT :limit OFFSET :offset",p,ENTRY);
        return new HistoryPage(items,summary.total(),q.offset(),q.limit(),summary);
    }
    private record Totals(long tryouts,long practices,long completed,long elapsed){}
    private record ScoreScope(UUID id,String name,String policy,long count,java.math.BigDecimal average){}
    @Override public Dashboard dashboard(String email,LearningQuery q,Instant now){
        var p=historyParams(email,q,null,null).addValue("now",offset(now));
        var totals=jdbc.queryForObject("""
                SELECT count(*) FILTER(WHERE a.mode='TRYOUT') AS tryouts,count(*) FILTER(WHERE a.mode='PRACTICE') AS practices,
                count(*) FILTER(WHERE a.status='COMPLETED' AND a.terminal_reason IN ('SUBMITTED','TIMED_OUT')) AS completed,
                coalesce(sum(greatest(0,extract(epoch FROM least(coalesce(a.finalized_at,:now),a.deadline_at,:now)-a.started_at))),0)::bigint AS elapsed
                """+HISTORY,p,(r,n)->new Totals(r.getLong("tryouts"),r.getLong("practices"),r.getLong("completed"),r.getLong("elapsed")));
        // The streak counts finished sessions even while a competition score is withheld.
        String finished = " AND a.status='COMPLETED' AND a.terminal_reason IN ('SUBMITTED','TIMED_OUT')";
        String eligible = finished + " AND score.total_score IS NOT NULL";
        var scopes=jdbc.query("SELECT e.id,e.name,score.policy_version,count(*) AS count,round(avg(score.total_score),2) AS average "+HISTORY+eligible+
                " GROUP BY e.id,e.name,score.policy_version ORDER BY e.name,score.policy_version",p,(r,n)->new ScoreScope(r.getObject("id",UUID.class),r.getString("name"),r.getString("policy_version"),r.getLong("count"),r.getBigDecimal("average")));
        var groups=scopes.stream().map(s->{
            var points=jdbc.query("SELECT a.id,a.finalized_at,score.total_score "+HISTORY+eligible+
                    " AND e.id=:exam AND score.policy_version=:policy ORDER BY a.finalized_at DESC,a.id DESC LIMIT 12",
                    new MapSqlParameterSource(p.getValues()).addValue("exam",s.id()).addValue("policy",s.policy()),
                    (r,n)->new ScorePoint(r.getObject("id",UUID.class),time(r,"finalized_at"),r.getBigDecimal("total_score")));
            return new ScoreGroup(s.id(),s.name(),s.policy(),s.count(),s.average(),points.reversed());
        }).toList();
        var days=jdbc.query("SELECT DISTINCT (a.finalized_at AT TIME ZONE 'Asia/Jakarta')::date AS day "+HISTORY+finished+
                " ORDER BY day DESC",p,(r,n)->r.getObject("day",LocalDate.class));
        LocalDate day=now.atZone(WIB).toLocalDate(),expected=day;int streak=0;
        if(!days.isEmpty()&&days.getFirst().equals(day.minusDays(1)))expected=day.minusDays(1);
        for(var completed:days){if(!completed.equals(expected))break;streak++;expected=expected.minusDays(1);}
        int used=jdbc.query("SELECT used_count FROM quota_day WHERE user_id=(SELECT id FROM app_user WHERE email_canonical=:email) AND day_wib=:day",
                new MapSqlParameterSource("email",email).addValue("day",day),(r,n)->r.getInt(1)).stream().findFirst().orElse(0);
        var membership=membership(email,now);String tier=membership.tier();
        var goal=jdbc.queryForObject("""
            SELECT daily_target_questions,daily_target_minutes,weekly_target_sessions FROM goal_configuration
            WHERE membership_tier=:tier AND active ORDER BY version DESC LIMIT 1
            """,new MapSqlParameterSource("tier",tier),(r,n)->new int[]{r.getInt(1),r.getInt(2),r.getInt(3)});
        LocalDate weekStart=day.with(java.time.DayOfWeek.MONDAY),weekEnd=weekStart.plusDays(6);
        var goalParams=new MapSqlParameterSource("email",email)
            .addValue("dayStart",day.atStartOfDay(WIB).toOffsetDateTime()).addValue("dayEnd",day.plusDays(1).atStartOfDay(WIB).toOffsetDateTime())
            .addValue("weekStart",weekStart.atStartOfDay(WIB).toOffsetDateTime()).addValue("weekEnd",weekEnd.plusDays(1).atStartOfDay(WIB).toOffsetDateTime());
        int answered=jdbc.queryForObject("""
            SELECT count(DISTINCT i.id) FROM answer ans JOIN attempt_item i ON i.id=ans.attempt_item_id
            JOIN attempt a ON a.id=i.attempt_id JOIN app_user u ON u.id=a.user_id
            WHERE u.email_canonical=:email AND ans.received_at>=:dayStart AND ans.received_at<:dayEnd
            """,goalParams,Integer.class);
        int weekly=jdbc.queryForObject("""
            SELECT count(*) FROM attempt a JOIN app_user u ON u.id=a.user_id
            WHERE u.email_canonical=:email AND a.status='COMPLETED' AND a.terminal_reason IN ('SUBMITTED','TIMED_OUT')
              AND a.leaderboard_cohort_id IS NULL AND a.finalized_at>=:weekStart AND a.finalized_at<:weekEnd
            """,goalParams,Integer.class);
        long dailySeconds=jdbc.queryForObject("""
            SELECT coalesce(sum(greatest(0,extract(epoch from
              least(coalesce(a.last_activity_at,a.finalized_at,a.started_at),a.deadline_at,:now)
                -greatest(a.started_at,:dayStart)))),0)::bigint
            FROM attempt a JOIN app_user u ON u.id=a.user_id WHERE u.email_canonical=:email
              AND a.started_at<:dayEnd AND coalesce(a.last_activity_at,a.finalized_at,:now)>=:dayStart
            """,goalParams.addValue("now",offset(now)),Long.class);
        var dailyBreakdown=jdbc.query("""
            SELECT (day AT TIME ZONE 'Asia/Jakarta')::date AS day_wib,
              count(a.id) FILTER(WHERE a.status='COMPLETED' AND a.terminal_reason IN ('SUBMITTED','TIMED_OUT') AND a.leaderboard_cohort_id IS NULL) sessions,
              coalesce(sum(greatest(0,extract(epoch from least(coalesce(a.last_activity_at,a.finalized_at,a.started_at),a.deadline_at,day+interval '1 day')
                -greatest(a.started_at,day)))) FILTER(WHERE a.id IS NOT NULL),0)::bigint seconds
            FROM generate_series(:weekStart::timestamptz,(:weekEnd::timestamptz-interval '1 day'),interval '1 day') day
            LEFT JOIN attempt a ON a.user_id=(SELECT id FROM app_user WHERE email_canonical=:email)
              AND a.started_at<day+interval '1 day' AND coalesce(a.last_activity_at,a.finalized_at,a.started_at)>=day
            GROUP BY day ORDER BY day
            """,goalParams,(r,n)->{
                LocalDate date=r.getObject("day_wib",LocalDate.class);
                return new WeeklyDay(date,date.getDayOfWeek().name(),r.getInt("sessions"),r.getLong("seconds"),date.equals(day));
            });
        var points=jdbc.query("""
            SELECT b.balance,b.updated_at FROM points_balance b JOIN app_user u ON u.id=b.user_id WHERE u.email_canonical=:email
            """,new MapSqlParameterSource("email",email),(r,n)->new PointsSummary(r.getInt(1),time(r,"updated_at"))).stream()
            .findFirst().orElse(new PointsSummary(0,null));
        int dailyPercentage=Math.min(100,(int)(dailySeconds*100/(goal[1]*60L)));
        int weeklyPercentage=Math.min(100,weekly*100/goal[2]);boolean free="FREE".equals(tier);
        var recommendation=recommendation(email);
        return new Dashboard(q.category(),q.mode(),totals.tryouts(),totals.practices(),totals.completed(),totals.elapsed(),streak,groups,
                jdbc.query(ENTRY_COLUMNS+HISTORY+" ORDER BY a.started_at DESC,a.id DESC LIMIT 5",p,ENTRY),
                new QuotaResponse(day,used,membership.dailyTryoutLimit(),Math.max(0,membership.dailyTryoutLimit()-used)),membership,
                new DailyGoal(goal[0],answered,answered>=goal[0]),
                new WeeklyGoal(goal[2],weekly,weekStart,weekEnd,weeklyPercentage,weekly>=goal[2],free,dailyBreakdown),
                new DailyStudyGoal(day,goal[1],dailySeconds,(int)(dailySeconds/60),dailyPercentage,dailySeconds>=goal[1]*60L,free),
                points,recommendation);
    }
    private Recommendation recommendation(String email){
        var active=jdbc.query("""
            SELECT a.id,b.title FROM attempt a JOIN app_user u ON u.id=a.user_id
            JOIN blueprint_version v ON v.id=a.blueprint_version_id JOIN blueprint b ON b.id=v.blueprint_id
            WHERE u.email_canonical=:email AND a.status='IN_PROGRESS' ORDER BY a.started_at DESC LIMIT 1
            """,new MapSqlParameterSource("email",email),(r,n)->new Recommendation("ATTEMPT",r.getObject(1,UUID.class),r.getString(2),"RESUME_ATTEMPT","Lanjutkan sesi yang sedang berjalan"));
        if(!active.isEmpty())return active.getFirst();
        // Hanya paket yang bisa langsung dimulai. Siswa yang punya target hanya disarankan paket kategorinya.
        var filters = catalogParams(new CatalogQuery(null, null, null, null, null, null, null, null, null))
                .addValue("email", email);
        return jdbc.query(TRYOUT_CTE + "SELECT id,title FROM cards WHERE ready AND category=coalesce("
                + StudentTargetSql.CATEGORY + ",category) ORDER BY created_at DESC,id LIMIT 1", filters,(r,n)->new Recommendation("TRYOUT",r.getObject(1,UUID.class),r.getString(2),"START_TRYOUT","Mulai tryout yang tersedia"))
            .stream().findFirst().orElse(null);
    }
    @Override public Membership membership(String email,Instant now){
        var p=new MapSqlParameterSource("email",email).addValue("now",offset(now));
        var grants=jdbc.query("""
                SELECT g.id,g.starts_at,g.ends_at,o.plan_id,o.plan_code_snapshot,p.name AS plan_name,o.months_snapshot,
                o.amount_minor,o.currency,coalesce((o.benefits_snapshot->>'fullLeaderboard')::boolean,false) AS full_leaderboard,
                (SELECT daily_tryout_limit FROM quota_configuration WHERE membership_tier='PREMIUM') AS daily_limit
                FROM entitlement_grant g JOIN purchase_order o ON o.id=g.order_id
                JOIN plan p ON p.id=o.plan_id JOIN app_user u ON u.id=g.user_id LEFT JOIN subscription s ON s.id=g.subscription_id
                WHERE u.email_canonical=:email AND o.user_id=g.user_id AND o.status='PAID' AND g.revoked_at IS NULL
                AND g.ends_at>:now AND (g.subscription_id IS NULL OR (s.status='ACTIVE' AND s.user_id=g.user_id
                  AND s.starts_at<=g.starts_at AND s.ends_at>=g.ends_at))
                ORDER BY full_leaderboard DESC,g.ends_at DESC,g.id
                """,p,(r,n)->new MembershipTimelineProjector.Grant(r.getObject("id",UUID.class),time(r,"starts_at"),time(r,"ends_at"),
                    new MembershipPlan(r.getObject("plan_id",UUID.class),r.getString("plan_code_snapshot"),r.getString("plan_name"),
                        r.getInt("months_snapshot"),r.getLong("amount_minor"),r.getString("currency")),
                    new Benefits(r.getBoolean("full_leaderboard")),r.getInt("daily_limit")));
        int freeLimit=jdbc.queryForObject("SELECT daily_tryout_limit FROM quota_configuration WHERE membership_tier='FREE'",new MapSqlParameterSource(),Integer.class);
        return MembershipTimelineProjector.project(now,grants,freeLimit);
    }
    private static final RowMapper<Plan> PLAN=(r,n)->new Plan(r.getObject("id",UUID.class),r.getString("code"),r.getString("family_code"),
            r.getInt("revision"),r.getString("name"),r.getInt("months"),r.getLong("amount_minor"),r.getString("currency"),new Benefits(r.getBoolean("full_leaderboard")));
    private static final String PLAN_COLUMNS="SELECT p.*,coalesce((p.benefits->>'fullLeaderboard')::boolean,false) AS full_leaderboard FROM plan p ";
    @Override public PageResponse<Plan> plans(Paging q){
        var p=new MapSqlParameterSource("limit",q.limit()).addValue("offset",q.offset());
        return new PageResponse<>(jdbc.query(PLAN_COLUMNS+"WHERE active ORDER BY family_code,revision DESC,id LIMIT :limit OFFSET :offset",p,PLAN),
            jdbc.queryForObject("SELECT count(*) FROM plan WHERE active",p,Long.class),q.offset(),q.limit());
    }
    @Override public Plan plan(UUID id){return jdbc.queryForObject(PLAN_COLUMNS+"WHERE p.id=:id AND p.active",new MapSqlParameterSource("id",id),PLAN);}

    private static final String COHORT_FROM="""
            FROM leaderboard_cohort h JOIN exam_form f ON f.id=h.form_id JOIN blueprint_version v ON v.id=f.blueprint_version_id
            JOIN blueprint b ON b.id=v.blueprint_id JOIN exam_type e ON e.id=b.exam_type_id JOIN exam_category c ON c.id=e.category_id
            WHERE h.status='ACTIVE' AND h.period_start<=:now
            """;
    private static final String COHORT_COLUMNS="SELECT h.*,b.title,c.code AS category,e.id AS exam_type_id ";
    private static Cohort cohort(ResultSet r,Instant now)throws SQLException{return new Cohort(r.getObject("id",UUID.class),r.getString("title"),
            r.getString("category"),r.getObject("exam_type_id",UUID.class),r.getObject("form_id",UUID.class),r.getObject("scoring_policy_id",UUID.class),
            time(r,"period_start"),time(r,"period_end"),r.getString("attempt_policy"),!time(r,"period_end").isAfter(now),r.getString("cohort_type"),
            r.getString("code"),r.getString("event_status"),time(r,"registration_start"),time(r,"registration_end"),time(r,"attempt_start"),
            time(r,"attempt_end"),time(r,"publication_at"));}
    @Override public PageResponse<Cohort> cohorts(CohortQuery q,Instant now){
        var p=new MapSqlParameterSource("now",offset(now)).addValue("category",q.category()).addValue("examType",q.examTypeId())
            .addValue("ended",Boolean.TRUE.equals(q.includeEnded())).addValue("limit",q.limit()).addValue("offset",q.offset());
        String scope=COHORT_FROM+" AND (:ended OR h.period_end>:now) AND (:category::varchar IS NULL OR c.code=:category) AND (:examType::uuid IS NULL OR e.id=:examType)";
        return new PageResponse<>(jdbc.query(COHORT_COLUMNS+scope+" ORDER BY h.period_start DESC,h.id LIMIT :limit OFFSET :offset",p,(r,n)->cohort(r,now)),
            jdbc.queryForObject("SELECT count(*) "+scope,p,Long.class),q.offset(),q.limit());
    }
    private static final String RANK_FROM="""
            FROM leaderboard_entry le JOIN score_run sr ON sr.id=le.score_run_id
            JOIN attempt ranked ON ranked.id=sr.attempt_id AND ranked.status='COMPLETED' AND ranked.terminal_reason IN ('SUBMITTED','TIMED_OUT')
            JOIN user_profile up ON up.user_id=le.user_id AND up.leaderboard_opt_in
            JOIN app_user u ON u.id=le.user_id AND u.status='ACTIVE'
            LEFT JOIN LATERAL (
              SELECT se.rank,se.total_score,sr.comparison_at FROM leaderboard_snapshot_entry se
              JOIN leaderboard_snapshot_run sr ON sr.id=se.snapshot_run_id
              WHERE sr.cohort_id=le.cohort_id AND se.user_id=le.user_id
              ORDER BY sr.comparison_at DESC,sr.id DESC LIMIT 1
            ) previous ON true
            WHERE le.cohort_id=:id
            """;
    private static final String RANK_COLUMNS="""
            SELECT le.rank,le.display_name_snapshot,coalesce(le.total_score_snapshot,sr.total_score) total_score,
              le.target_kind_snapshot kind,le.target_institution_snapshot institution,le.target_program_snapshot program,
              u.email_canonical=:email AS current_user,previous.rank AS previous_rank,
              CASE WHEN previous.rank IS NULL THEN NULL ELSE previous.rank-le.rank END AS rank_delta,
              previous.total_score AS previous_total_score,
              CASE WHEN previous.total_score IS NULL THEN NULL ELSE coalesce(le.total_score_snapshot,sr.total_score)-previous.total_score END AS score_delta,
              previous.comparison_at,
              (SELECT count(*) FROM attempt completed JOIN leaderboard_cohort hc ON hc.id=le.cohort_id
                WHERE completed.user_id=le.user_id AND completed.status='COMPLETED'
                  AND completed.terminal_reason IN ('SUBMITTED','TIMED_OUT')
                  AND (completed.leaderboard_cohort_id=le.cohort_id OR
                    (completed.leaderboard_cohort_id IS NULL AND completed.finalized_at>=hc.period_start AND completed.finalized_at<hc.period_end))) completed_attempts
            """;
    private static final RowMapper<RankingEntry> RANK=(r,n)->new RankingEntry(r.getInt("rank"),r.getString("display_name_snapshot"),r.getBigDecimal("total_score"),
            r.getString("kind"),r.getString("institution"),r.getString("program"),r.getBoolean("current_user"),
            r.getObject("previous_rank",Integer.class),r.getObject("rank_delta",Integer.class),r.getBigDecimal("previous_total_score"),
            r.getBigDecimal("score_delta"),time(r,"comparison_at"),movement(r.getObject("previous_rank",Integer.class),r.getInt("rank")),
            r.getLong("completed_attempts"));
    private static String movement(Integer previous,int current){if(previous==null)return "NEW";return previous>current?"UP":previous<current?"DOWN":"SAME";}
    @Override public Rankings rankings(String email,UUID id,RankingQuery q,Instant now){
        var p=new MapSqlParameterSource("id",id).addValue("email",email).addValue("now",offset(now));
        var cohort=jdbc.queryForObject(COHORT_COLUMNS+COHORT_FROM+" AND h.id=:id",p,(r,n)->cohort(r,now));
        var eventState=jdbc.queryForObject("SELECT cohort_type,event_status,publication_at,last_calculated_at,published_at,ranking_policy_version,attempt_policy FROM leaderboard_cohort WHERE id=:id",p,
            (r,n)->new Object[]{r.getString(1),r.getString(2),time(r,"publication_at"),time(r,"last_calculated_at"),time(r,"published_at"),r.getString("ranking_policy_version"),r.getString("attempt_policy")});
        boolean weeklyChallenge = "WEEKLY_CHALLENGE".equals(eventState[0]);
        // Both types go through the admin open, close, recalculate, publish flow. WEEKLY_PERFORMANCE has no publication step.
        boolean competitive = weeklyChallenge || "EVENT".equals(eventState[0]);
        if (competitive && eventState[2] != null
                && (!"PUBLISHED".equals(eventState[1]) || now.isBefore((Instant) eventState[2])))
            throw new BusinessException(409,"LEADERBOARD_NOT_PUBLISHED","Competition ranking is not published yet");
        boolean full=membership(email,now).benefits().fullLeaderboard();
        if(!full&&q.filtered())throw new BusinessException(403,"PREMIUM_REQUIRED","Target filters require full leaderboard access");
        boolean opted=Boolean.TRUE.equals(jdbc.queryForObject("SELECT leaderboard_opt_in FROM user_profile WHERE user_id=(SELECT id FROM app_user WHERE email_canonical=:email)",p,Boolean.class));
        String filters=" AND (:kind::varchar IS NULL OR le.target_kind_snapshot=:kind) AND (:institution::varchar IS NULL OR le.target_institution_snapshot=:institution) AND (:program::varchar IS NULL OR le.target_program_snapshot=:program)";
        p.addValue("kind",q.targetKind()).addValue("institution",q.targetInstitution()).addValue("program",q.targetProgram());
        long total=jdbc.queryForObject("SELECT count(*) "+RANK_FROM+filters,p,Long.class);
        int limit=full?q.limit():Math.min(q.limit(),Math.max(0,3-q.offset()));
        p.addValue("limit",limit).addValue("offset",q.offset());
        var rows=jdbc.query(RANK_COLUMNS+RANK_FROM+filters+" ORDER BY le.rank,le.user_id LIMIT :limit OFFSET :offset",p,RANK);
        var own=jdbc.query(RANK_COLUMNS+RANK_FROM+" AND u.email_canonical=:email",p,RANK).stream().findFirst().orElse(null);
        var statistics=jdbc.queryForObject("""
            SELECT round(avg(sr.total_score),2) average,max(sr.total_score) highest,min(sr.total_score) lowest,
              count(DISTINCT le.user_id) ranked,
              (SELECT count(*) FROM attempt completed JOIN leaderboard_cohort hc ON hc.id=:id
                JOIN user_profile profile ON profile.user_id=completed.user_id
                LEFT JOIN target target_scope ON target_scope.id=profile.target_id
                WHERE completed.status='COMPLETED' AND completed.terminal_reason IN ('SUBMITTED','TIMED_OUT')
                  AND (completed.leaderboard_cohort_id=:id OR
                    (completed.leaderboard_cohort_id IS NULL AND completed.finalized_at>=hc.period_start AND completed.finalized_at<hc.period_end))
                  AND (:kind::varchar IS NULL OR target_scope.kind=:kind)
                  AND (:institution::varchar IS NULL OR target_scope.institution=:institution)
                  AND (:program::varchar IS NULL OR target_scope.program=:program)) attempts
            """+RANK_FROM+filters,p,(r,n)->new RankingStatistics(r.getBigDecimal("average"),r.getBigDecimal("highest"),r.getBigDecimal("lowest"),r.getLong("attempts"),r.getLong("ranked")));
        String scopeType=q.targetProgram()!=null?"PROGRAM":q.targetInstitution()!=null?"INSTITUTION":q.targetKind()!=null?"TARGET_KIND":"GLOBAL";
        String label=q.targetProgram()!=null?q.targetProgram():q.targetInstitution()!=null?q.targetInstitution():q.targetKind()!=null?q.targetKind():"Peringkat Global";
        var scope=new RankingScope(scopeType,q.targetKind(),q.targetInstitution(),q.targetProgram(),label);
        String scorePolicy = weeklyChallenge ? "BALANCED_VARIANT_FORMS" : competitive ? "FIXED_EVENT_FORM" : "COHORT_SCORE";
        var tieBreakers = competitive
            ? List.of("TOTAL_SCORE_DESC", "CORRECT_COUNT_DESC", "EFFECTIVE_DURATION_ASC", "FINALIZED_AT_ASC")
            : List.of("TOTAL_SCORE_DESC");
        var policy = new RankingPolicy((String) eventState[5], competitive ? "SINGLE_ATTEMPT" : String.valueOf(eventState[6]),
            scorePolicy, tieBreakers, competitive);
        return new Rankings(cohort,full?"FULL":"PREVIEW",opted,total,full?total:Math.min(3,total),q.offset(),limit,rows,own,
            scope,statistics,policy,(Instant)eventState[3],(Instant)eventState[4]);
    }

    private MapSqlParameterSource catalogParams(CatalogQuery q){return new MapSqlParameterSource("category",q.category()).addValue("search",q.search())
            .addValue("examType",q.examTypeId()).addValue("subtest",q.subtestId()).addValue("ready",q.ready()).addValue("status",q.status())
            .addValue("offset",q.offset()).addValue("limit",q.limit());}
    // Readiness uses the same latest published version and taxonomy filters as exam selection.
    private static final String TRYOUT_CTE="""
            WITH cards AS (SELECT b.id,b.code,b.title,b.created_at,b.package_number,b.edition_year,b.description,c.code AS category,e.id AS exam_type_id,e.name AS exam_type,
            v.id AS version_id,v.duration_seconds,
            (SELECT coalesce(sum(s.item_count),0) FROM blueprint_section s WHERE s.blueprint_version_id=v.id)::int AS question_count,
            EXISTS(SELECT 1 FROM blueprint_section s WHERE s.blueprint_version_id=v.id)
            AND NOT EXISTS(SELECT 1 FROM blueprint_section s WHERE s.blueprint_version_id=v.id
                AND question_section_available(s.id)<s.item_count) AS ready,
            (SELECT count(*) FROM attempt a JOIN blueprint_version av ON av.id=a.blueprint_version_id
              WHERE av.blueprint_id=b.id AND a.user_id=(SELECT id FROM app_user WHERE email_canonical=:email)) AS attempt_count,
            latest.total_score,latest.computed_at
            FROM blueprint b JOIN blueprint_version v ON v.id=b.active_version_id AND v.status IN ('ACTIVE','PUBLISHED')
            JOIN scoring_policy sp ON sp.id=v.scoring_policy_id AND sp.status='ACTIVE'
            JOIN exam_type e ON e.id=b.exam_type_id AND e.active JOIN exam_category c ON c.id=e.category_id AND c.active
            LEFT JOIN LATERAL(SELECT sr.total_score,sr.computed_at FROM score_run sr JOIN attempt a ON a.id=sr.attempt_id
              JOIN blueprint_version av ON av.id=a.blueprint_version_id WHERE av.blueprint_id=b.id AND a.mode='TRYOUT'
              AND a.terminal_reason IN ('SUBMITTED','TIMED_OUT') AND a.user_id=(SELECT id FROM app_user WHERE email_canonical=:email)
              AND
                """ + CompetitionEmbargoSql.resultReleased("a.id") + """
              ORDER BY sr.computed_at DESC,sr.id DESC LIMIT 1) latest ON true
            WHERE b.mode='TRYOUT' AND b.status IN ('ACTIVE','PUBLISHED')
            AND b.source_question_set_id IS NULL
            AND (:category::varchar IS NULL OR c.code=:category) AND (:examType::uuid IS NULL OR e.id=:examType)
            AND (:subtest::uuid IS NULL OR EXISTS(SELECT 1 FROM blueprint_section s WHERE s.blueprint_version_id=v.id AND s.subtest_id=:subtest))
            AND (:search::varchar IS NULL OR position(lower(:search) IN lower(b.title||' '||b.code))>0))
            """;
    private static String tryoutOrder(String sort) {
        return switch (sort == null ? "NEWEST" : sort) {
            case "TITLE" -> " ORDER BY title,id";
            // Paket yang dicoba paling banyak siswa berbeda.
            case "POPULAR" -> """
                 ORDER BY (SELECT count(DISTINCT a.user_id) FROM attempt a
                   JOIN blueprint_version av ON av.id=a.blueprint_version_id
                   WHERE av.blueprint_id=cards.id AND a.mode='TRYOUT') DESC,created_at DESC,id
                """;
            default -> " ORDER BY created_at DESC,id";
        };
    }
    private Map<String, Long> tryoutCounts(String email, CatalogQuery q) {
        var counts = new LinkedHashMap<String, Long>();
        var filters = catalogParams(q).addValue("email", email).addValue("category", null);
        RowCallbackHandler collect = row -> counts.put(row.getString("category"), row.getLong("total"));
        jdbc.query(TRYOUT_CTE + """
            SELECT category,count(*) AS total FROM cards
            WHERE (:ready::boolean IS NULL OR ready=:ready)
            GROUP BY category ORDER BY category
            """, filters, collect);
        return counts;
    }
    @Override public TryoutPage tryouts(String email,CatalogQuery q){
        var p=catalogParams(q).addValue("email",email);String filter="""
             FROM cards WHERE (:ready::boolean IS NULL OR ready=:ready)
            AND (:status::varchar IS NULL OR (attempt_count>0)=(:status::varchar='COMPLETED'))
            """;
        return new TryoutPage(jdbc.query(TRYOUT_CTE+"SELECT *"+filter+tryoutOrder(q.sort())+" LIMIT :limit OFFSET :offset",p,
            (r,n)->new TryoutCard(r.getObject("id",UUID.class),r.getString("code"),r.getString("title"),r.getString("category"),
                r.getObject("exam_type_id",UUID.class),r.getString("exam_type"),r.getObject("version_id",UUID.class),r.getInt("duration_seconds"),
                r.getInt("question_count"),r.getBoolean("ready"),r.getLong("attempt_count"),r.getBigDecimal("total_score"),time(r,"computed_at"),
                r.getObject("package_number",Integer.class),r.getObject("edition_year",Integer.class),r.getString("description"))),
            jdbc.queryForObject(TRYOUT_CTE+"SELECT count(*)"+filter,p,Long.class),q.offset(),q.limit(),tryoutCounts(email,q));
    }
    private static final String TOPIC_CTE="""
            WITH cards AS (SELECT t.id,t.name AS topic,s.id AS subtest_id,s.code AS subtest_code,s.name AS subtest,
            e.id AS exam_type_id,e.name AS exam_type,c.code AS category,
            (SELECT count(*) FROM student_practice_question_pool p WHERE p.topic_id=t.id) AS question_count
            FROM topic t JOIN subtest s ON s.id=t.subtest_id AND s.active JOIN exam_type e ON e.id=s.exam_type_id AND e.active
            JOIN exam_category c ON c.id=e.category_id AND c.active WHERE t.active
            AND (:category::varchar IS NULL OR c.code=:category) AND (:examType::uuid IS NULL OR e.id=:examType)
            AND (:subtest::uuid IS NULL OR s.id=:subtest)
            AND (:search::varchar IS NULL OR position(lower(:search) IN lower(t.name||' '||s.name))>0))
            """;
    @Override public PageResponse<TopicCard> topics(CatalogQuery q){
        if(q.status()!=null||q.sort()!=null&&!"TITLE".equals(q.sort()))throw new BusinessException(400,"INVALID_FILTER","Practice topics support TITLE ordering and no status filter");
        var p=catalogParams(q);String filter=" FROM cards WHERE (:ready::boolean IS NULL OR (question_count>0)=:ready)";
        return new PageResponse<>(jdbc.query(TOPIC_CTE+"SELECT *"+filter+" ORDER BY topic,id LIMIT :limit OFFSET :offset",p,
            (r,n)->new TopicCard(r.getObject("id",UUID.class),r.getString("topic"),r.getObject("subtest_id",UUID.class),r.getString("subtest_code"),
                r.getString("subtest"),r.getObject("exam_type_id",UUID.class),r.getString("exam_type"),r.getString("category"),r.getLong("question_count"),r.getLong("question_count")>0)),
            jdbc.queryForObject(TOPIC_CTE+"SELECT count(*)"+filter,p,Long.class),q.offset(),q.limit());
    }
}
