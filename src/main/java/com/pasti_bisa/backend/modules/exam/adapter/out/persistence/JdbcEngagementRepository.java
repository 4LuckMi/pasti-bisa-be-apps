package com.pasti_bisa.backend.modules.exam.adapter.out.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.modules.exam.application.EngagementRepository;
import com.pasti_bisa.backend.modules.exam.application.dto.EngagementDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Repository
public class JdbcEngagementRepository implements EngagementRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public JdbcEngagementRepository(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}
    private MapSqlParameterSource p(String key,Object value){return new MapSqlParameterSource(key,value);}
    private static Instant time(ResultSet r,String key)throws SQLException{var value=r.getObject(key,OffsetDateTime.class);return value==null?null:value.toInstant();}
    private UUID user(String email){return jdbc.queryForObject("SELECT id FROM app_user WHERE email_canonical=:email",p("email",email),UUID.class);}
    private PointsAccount points(UUID userId){
        var balance=jdbc.query("SELECT balance,updated_at FROM points_balance WHERE user_id=:id",p("id",userId),(r,n)->new Object[]{r.getInt(1),time(r,"updated_at")}).stream().findFirst().orElse(new Object[]{0,null});
        var entries=jdbc.query("SELECT id,event_type,source_id,delta,occurred_at FROM points_ledger WHERE user_id=:id ORDER BY occurred_at DESC,id DESC LIMIT 20",p("id",userId),
            (r,n)->new PointsEntry(r.getObject("id",UUID.class),r.getString("event_type"),r.getObject("source_id",UUID.class),r.getInt("delta"),time(r,"occurred_at")));
        return new PointsAccount((int)balance[0],(Instant)balance[1],entries);
    }
    @Override public PointsAccount points(String email){return points(user(email));}
    @Override public List<QuotaProduct> products(){return jdbc.query("SELECT * FROM quota_product WHERE active ORDER BY points_cost,code",new MapSqlParameterSource(),
        (r,n)->new QuotaProduct(r.getString("code"),r.getString("mode"),r.getInt("quota_amount"),r.getInt("points_cost"),r.getObject("validity_days",Integer.class)));}
    @Override public RedemptionResponse redeem(String email,String code,String key,Instant now){
        UUID user=user(email);var existing=jdbc.query("SELECT id,delta,metadata FROM points_ledger WHERE user_id=:user AND idempotency_key=:key",p("user",user).addValue("key",key),
            (r,n)->new Object[]{r.getObject("id",UUID.class),r.getInt("delta"),r.getString("metadata")});
        if(!existing.isEmpty()){
            UUID ledger=(UUID)existing.getFirst()[0];var grant=jdbc.queryForObject("SELECT id,mode,granted_count,expires_at FROM quota_grant WHERE source_ledger_id=:id",p("id",ledger),(r,n)->new Object[]{r.getObject(1,UUID.class),r.getString(2),r.getInt(3),time(r,"expires_at")});
            return new RedemptionResponse(ledger,code,-(int)existing.getFirst()[1],points(user).balance(),(UUID)grant[0],(String)grant[1],(int)grant[2],(Instant)grant[3]);
        }
        var product=jdbc.query("SELECT * FROM quota_product WHERE code=:code AND active",p("code",code),(r,n)->new QuotaProduct(r.getString("code"),r.getString("mode"),r.getInt("quota_amount"),r.getInt("points_cost"),r.getObject("validity_days",Integer.class))).stream()
            .findFirst().orElseThrow(()->new BusinessException(404,"QUOTA_PRODUCT_NOT_FOUND","Quota product is not available"));
        jdbc.update("INSERT INTO points_balance(user_id,balance) VALUES(:id,0) ON CONFLICT DO NOTHING",p("id",user));
        Integer balance=jdbc.queryForObject("SELECT balance FROM points_balance WHERE user_id=:id FOR UPDATE",p("id",user),Integer.class);
        if(balance<product.pointsCost())throw new BusinessException(409,"INSUFFICIENT_POINTS","Points balance is insufficient");
        UUID ledger=UUID.randomUUID(),grant=UUID.randomUUID();Instant expires=product.validityDays()==null?null:now.plus(Duration.ofDays(product.validityDays()));
        var params=p("ledger",ledger).addValue("user",user).addValue("code",code).addValue("key",key).addValue("cost",product.pointsCost())
            .addValue("grant",grant).addValue("mode",product.mode()).addValue("amount",product.quotaAmount()).addValue("expires",expires==null?null:expires.atOffset(ZoneOffset.UTC));
        jdbc.update("INSERT INTO points_ledger(id,user_id,event_type,delta,idempotency_key,metadata) VALUES(:ledger,:user,'QUOTA_REDEMPTION',-:cost,:key,jsonb_build_object('productCode',:code))",params);
        jdbc.update("UPDATE points_balance SET balance=balance-:cost,updated_at=now() WHERE user_id=:user",params);
        jdbc.update("INSERT INTO quota_grant(id,user_id,mode,granted_count,source_ledger_id,expires_at) VALUES(:grant,:user,:mode,:amount,:ledger,:expires)",params);
        return new RedemptionResponse(ledger,code,product.pointsCost(),balance-product.pointsCost(),grant,product.mode(),product.quotaAmount(),expires);
    }
    @Override public void awardAttempt(UUID attemptId,Instant now){
        var row=jdbc.query("""
            SELECT a.user_id,a.mode,a.status,a.started_at FROM attempt a
            WHERE a.id=:id AND a.status='COMPLETED' AND a.terminal_reason IN ('SUBMITTED','TIMED_OUT')
              AND a.leaderboard_cohort_id IS NULL
              AND NOT EXISTS(SELECT 1 FROM entitlement_grant g WHERE g.user_id=a.user_id AND g.revoked_at IS NULL AND g.starts_at<=a.started_at AND g.ends_at>a.started_at)
            """,p("id",attemptId),(r,n)->new Object[]{r.getObject("user_id",UUID.class),r.getString("mode")});
        if(row.isEmpty())return;UUID user=(UUID)row.getFirst()[0];String mode=(String)row.getFirst()[1];String event=mode+"_COMPLETED";
        Integer delta=jdbc.query("SELECT points_delta FROM points_rule WHERE event_type=:event AND active",p("event",event),(r,n)->r.getInt(1)).stream().findFirst().orElse(null);
        if(delta==null)return;String key="attempt:"+attemptId;UUID ledger=UUID.randomUUID();
        int inserted=jdbc.update("INSERT INTO points_ledger(id,user_id,event_type,source_id,delta,idempotency_key) VALUES(:ledger,:user,:event,:attempt,:delta,:key) ON CONFLICT(user_id,idempotency_key) DO NOTHING",
            p("ledger",ledger).addValue("user",user).addValue("event",event).addValue("attempt",attemptId).addValue("delta",delta).addValue("key",key));
        if(inserted>0)jdbc.update("INSERT INTO points_balance(user_id,balance,updated_at) VALUES(:user,:delta,now()) ON CONFLICT(user_id) DO UPDATE SET balance=points_balance.balance+:delta,updated_at=now()",p("user",user).addValue("delta",delta));
    }
    @Override public void awardGoals(UUID attemptId,Instant now){
        var attempt=jdbc.query("""
            SELECT a.user_id,a.finalized_at FROM attempt a
            WHERE a.id=:id AND a.status='COMPLETED' AND a.terminal_reason IN ('SUBMITTED','TIMED_OUT')
              AND a.leaderboard_cohort_id IS NULL
              AND NOT EXISTS(SELECT 1 FROM entitlement_grant g WHERE g.user_id=a.user_id AND g.revoked_at IS NULL
                AND g.starts_at<=a.finalized_at AND g.ends_at>a.finalized_at)
            """,p("id",attemptId),(r,n)->new Object[]{r.getObject(1,UUID.class),time(r,"finalized_at")});
        if(attempt.isEmpty())return;
        UUID user=(UUID)attempt.getFirst()[0];Instant completedAt=(Instant)attempt.getFirst()[1];
        LocalDate day=completedAt.atZone(ZoneId.of("Asia/Jakarta")).toLocalDate();
        LocalDate weekStart=day.with(java.time.DayOfWeek.MONDAY);
        var params=p("user",user)
            .addValue("dayStart",day.atStartOfDay(ZoneId.of("Asia/Jakarta")).toOffsetDateTime())
            .addValue("dayEnd",day.plusDays(1).atStartOfDay(ZoneId.of("Asia/Jakarta")).toOffsetDateTime())
            .addValue("weekStart",weekStart.atStartOfDay(ZoneId.of("Asia/Jakarta")).toOffsetDateTime())
            .addValue("weekEnd",weekStart.plusDays(7).atStartOfDay(ZoneId.of("Asia/Jakarta")).toOffsetDateTime());
        int[] target=jdbc.queryForObject("SELECT daily_target_minutes,weekly_target_sessions FROM goal_configuration WHERE membership_tier='FREE' AND active",params,
            (r,n)->new int[]{r.getInt(1),r.getInt(2)});
        long seconds=jdbc.queryForObject("""
            SELECT coalesce(sum(greatest(0,extract(epoch from
              least(coalesce(a.last_activity_at,a.finalized_at,a.started_at),a.deadline_at,:dayEnd)-greatest(a.started_at,:dayStart)))),0)::bigint
            FROM attempt a WHERE a.user_id=:user AND a.started_at<:dayEnd
              AND coalesce(a.last_activity_at,a.finalized_at,a.started_at)>=:dayStart
            """,params,Long.class);
        int sessions=jdbc.queryForObject("""
            SELECT count(*) FROM attempt a WHERE a.user_id=:user AND a.status='COMPLETED'
              AND a.terminal_reason IN ('SUBMITTED','TIMED_OUT') AND a.leaderboard_cohort_id IS NULL
              AND a.finalized_at>=:weekStart AND a.finalized_at<:weekEnd
            """,params,Integer.class);
        if(seconds>=target[0]*60L)awardGoal(user,"DAILY_GOAL_COMPLETED","daily-goal:"+user+":"+day,
            java.util.Map.of("date",day.toString(),"studySeconds",seconds),params);
        if(sessions>=target[1])awardGoal(user,"WEEKLY_GOAL_COMPLETED","weekly-goal:"+user+":"+weekStart,
            java.util.Map.of("periodStart",weekStart.toString(),"completedSessions",sessions),params);
    }
    private void awardGoal(UUID user,String event,String key,Map<String,Object> metadata,MapSqlParameterSource base){
        Integer delta=jdbc.query("SELECT points_delta FROM points_rule WHERE event_type=:event AND active",p("event",event),(r,n)->r.getInt(1)).stream().findFirst().orElse(null);
        if(delta==null)return;
        UUID ledger=UUID.randomUUID();var params=new MapSqlParameterSource(base.getValues()).addValue("ledger",ledger).addValue("event",event)
            .addValue("key",key).addValue("delta",delta).addValue("metadata",tools.jackson.databind.json.JsonMapper.builder().build().valueToTree(metadata).toString());
        int inserted=jdbc.update("INSERT INTO points_ledger(id,user_id,event_type,delta,idempotency_key,metadata) VALUES(:ledger,:user,:event,:delta,:key,:metadata::jsonb) ON CONFLICT(user_id,idempotency_key) DO NOTHING",params);
        if(inserted>0)jdbc.update("INSERT INTO points_balance(user_id,balance,updated_at) VALUES(:user,:delta,now()) ON CONFLICT(user_id) DO UPDATE SET balance=points_balance.balance+:delta,updated_at=now()",params);
    }
    @Override public List<GoalConfiguration> goals(){return jdbc.query("SELECT * FROM goal_configuration ORDER BY membership_tier,version DESC",new MapSqlParameterSource(),
        (r,n)->new GoalConfiguration(r.getString("membership_tier"),r.getInt("daily_target_questions"),r.getInt("daily_target_minutes"),r.getInt("weekly_target_sessions"),r.getInt("version"),r.getBoolean("active")));}
    @Override
    public void lockGoals(String membershipTier) {
        jdbc.query("SELECT id FROM goal_configuration WHERE membership_tier=:tier ORDER BY version FOR UPDATE",
            p("tier", membershipTier), (r, n) -> r.getObject("id", UUID.class));
    }

    @Override public GoalConfiguration configureGoal(UUID id,GoalConfigurationRequest request){
        jdbc.update("UPDATE goal_configuration SET active=false WHERE membership_tier=:tier AND active",p("tier",request.membershipTier()));
        int version=jdbc.queryForObject("SELECT coalesce(max(version),0)+1 FROM goal_configuration WHERE membership_tier=:tier",p("tier",request.membershipTier()),Integer.class);
        jdbc.update("INSERT INTO goal_configuration(id,membership_tier,daily_target_questions,daily_target_minutes,weekly_target_sessions,version) VALUES(:id,:tier,:daily,:minutes,:weekly,:version)",
            p("id",id).addValue("tier",request.membershipTier()).addValue("daily",request.dailyTargetQuestions())
                .addValue("minutes",request.resolvedDailyTargetMinutes()).addValue("weekly",request.weeklyTargetSessions()).addValue("version",version));
        return new GoalConfiguration(request.membershipTier(),request.dailyTargetQuestions(),request.resolvedDailyTargetMinutes(),request.weeklyTargetSessions(),version,true);
    }
    @Override public SnapshotResult snapshot(UUID cohortId,LocalDate period,Instant now){
        var found=jdbc.query("SELECT id,comparison_at FROM leaderboard_snapshot_run WHERE cohort_id=:id AND comparison_period=:period",p("id",cohortId).addValue("period",period),(r,n)->new Object[]{r.getObject(1,UUID.class),time(r,"comparison_at")});
        UUID run;if(found.isEmpty()){
            run=UUID.randomUUID();var params=p("run",run).addValue("id",cohortId).addValue("period",period).addValue("at",now.atOffset(ZoneOffset.UTC));
            jdbc.update("INSERT INTO leaderboard_snapshot_run(id,cohort_id,comparison_period,comparison_at,ranking_policy_version) VALUES(:run,:id,:period,:at,'CURRENT_RANK_V1')",params);
            jdbc.update("INSERT INTO leaderboard_snapshot_entry(snapshot_run_id,user_id,rank,total_score) SELECT :run,le.user_id,le.rank,sr.total_score FROM leaderboard_entry le JOIN score_run sr ON sr.id=le.score_run_id WHERE le.cohort_id=:id",params);
        }else run=(UUID)found.getFirst()[0];
        int count=jdbc.queryForObject("SELECT count(*) FROM leaderboard_snapshot_entry WHERE snapshot_run_id=:id",p("id",run),Integer.class);
        return new SnapshotResult(found.isEmpty(),new SnapshotResponse(run,cohortId,period,found.isEmpty()?now:(Instant)found.getFirst()[1],count));
    }
    @Override public PointsAdjustmentResult adjust(PointsAdjustmentRequest request,String key,Instant now){
        UUID user=request.userId();jdbc.update("INSERT INTO points_balance(user_id,balance) VALUES(:id,0) ON CONFLICT DO NOTHING",p("id",user));
        int balance=jdbc.queryForObject("SELECT balance FROM points_balance WHERE user_id=:id FOR UPDATE",p("id",user),Integer.class);
        if(balance+request.delta()<0)throw new BusinessException(409,"INSUFFICIENT_POINTS","Adjustment would make the balance negative");
        int inserted=jdbc.update("INSERT INTO points_ledger(id,user_id,event_type,delta,idempotency_key,metadata) VALUES(:id,:user,'ADMIN_ADJUSTMENT',:delta,:key,jsonb_build_object('reason',:reason)) ON CONFLICT(user_id,idempotency_key) DO NOTHING",
            p("id",UUID.randomUUID()).addValue("user",user).addValue("delta",request.delta()).addValue("key",key).addValue("reason",request.reason()));
        if(inserted>0)jdbc.update("UPDATE points_balance SET balance=balance+:delta,updated_at=now() WHERE user_id=:user",p("user",user).addValue("delta",request.delta()));
        return new PointsAdjustmentResult(inserted>0,balance,points(user));
    }
}
