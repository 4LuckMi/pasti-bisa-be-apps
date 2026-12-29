package com.pasti_bisa.backend.modules.exam.adapter.out.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.*;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.modules.exam.application.LeaderboardEventRepository;
import com.pasti_bisa.backend.modules.exam.application.ExamService;
import com.pasti_bisa.backend.modules.exam.application.dto.LeaderboardEventDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Repository
public class JdbcLeaderboardEventRepository implements LeaderboardEventRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public JdbcLeaderboardEventRepository(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}
    private MapSqlParameterSource p(String key,Object value){return new MapSqlParameterSource(key,value);}
    private static Instant time(ResultSet r,String key)throws SQLException{var value=r.getObject(key,OffsetDateTime.class);return value==null?null:value.toInstant();}
    private UUID user(String email){return jdbc.queryForObject("SELECT id FROM app_user WHERE email_canonical=:email AND status='ACTIVE' AND EXISTS(SELECT 1 FROM user_role WHERE user_id=app_user.id AND role_code='CUSTOMER')",p("email",email),UUID.class);}
    private Registration registration(UUID cohort,UUID user){return jdbc.query("SELECT * FROM leaderboard_participant WHERE cohort_id=:cohort AND user_id=:user",p("cohort",cohort).addValue("user",user),(r,n)->new Registration(cohort,user,r.getString("status"),r.getObject("attempt_id",UUID.class),time(r,"registered_at"))).stream().findFirst().orElse(null);}
    @Override
    public Optional<RankingBuild> lock(UUID cohortId) {
        return jdbc.query("SELECT id FROM leaderboard_cohort WHERE id=:id FOR UPDATE", p("id", cohortId),
                (r, n) -> r.getObject("id", UUID.class))
            .stream().findFirst().map(this::build);
    }

    @Override public RankingBuild create(CreateEventRequest request,Instant now){
        UUID id=UUID.randomUUID();var p=p("id",id).addValue("code",request.code().trim()).addValue("title",request.title().trim())
            .addValue("form",request.formId()).addValue("policy",request.scoringPolicyId())
            .addValue("registrationStart",request.registrationStart().atOffset(ZoneOffset.UTC)).addValue("registrationEnd",request.registrationEnd().atOffset(ZoneOffset.UTC))
            .addValue("attemptStart",request.attemptStart().atOffset(ZoneOffset.UTC)).addValue("attemptEnd",request.attemptEnd().atOffset(ZoneOffset.UTC))
            .addValue("publication",request.publicationAt().atOffset(ZoneOffset.UTC));
        if(!Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM exam_form f JOIN blueprint_version v ON v.id=f.blueprint_version_id
              WHERE f.id=:form AND f.status IN ('ACTIVE','PUBLISHED') AND v.scoring_policy_id=:policy)
            """,p,Boolean.class)))throw new BusinessException(409,"EVENT_FORM_POLICY_MISMATCH","Event form and scoring policy must be active and compatible");
        jdbc.update("""
            INSERT INTO leaderboard_cohort(id,form_id,scoring_policy_id,period_start,period_end,attempt_policy,status,
              cohort_type,code,title,registration_start,registration_end,attempt_start,attempt_end,publication_at,event_status)
            VALUES(:id,:form,:policy,:attemptStart,:attemptEnd,'BEST','ACTIVE','EVENT',:code,:title,
              :registrationStart,:registrationEnd,:attemptStart,:attemptEnd,:publication,'DRAFT')
            """,p);return build(id);
    }
    @Override public RankingBuild createWeekly(CreateWeeklyChallengeRequest request,Instant now){
        UUID id=UUID.randomUUID();var p=p("id",id).addValue("code",request.code().trim()).addValue("title",request.title().trim())
            .addValue("set",request.formSetId())
            .addValue("registrationStart",request.registrationStart().atOffset(ZoneOffset.UTC)).addValue("registrationEnd",request.registrationEnd().atOffset(ZoneOffset.UTC))
            .addValue("attemptStart",request.attemptStart().atOffset(ZoneOffset.UTC)).addValue("attemptEnd",request.attemptEnd().atOffset(ZoneOffset.UTC))
            .addValue("publication",request.publicationAt().atOffset(ZoneOffset.UTC));
        var form=jdbc.query("""
            SELECT f.id,v.scoring_policy_id FROM exam_form_set s
            JOIN exam_form f ON f.form_set_id=s.id AND f.variant_number=1
            JOIN blueprint_version v ON v.id=s.blueprint_version_id
            WHERE s.id=:set AND s.status='PUBLISHED' AND s.delivery_mode='BALANCED_VARIANTS'
              AND f.status IN ('ACTIVE','PUBLISHED')
            """,p,(r,n)->new Object[]{r.getObject("id",UUID.class),r.getObject("scoring_policy_id",UUID.class)});
        if(form.isEmpty())throw new BusinessException(409,"CHALLENGE_FORM_SET_INVALID","Weekly challenge requires published balanced variants");
        p.addValue("form",form.getFirst()[0]).addValue("policy",form.getFirst()[1]);
        jdbc.update("""
            INSERT INTO leaderboard_cohort(id,form_id,form_set_id,scoring_policy_id,period_start,period_end,attempt_policy,status,
              cohort_type,code,title,registration_start,registration_end,attempt_start,attempt_end,publication_at,event_status)
            VALUES(:id,:form,:set,:policy,:attemptStart,:attemptEnd,'BEST','ACTIVE','WEEKLY_CHALLENGE',:code,:title,
              :registrationStart,:registrationEnd,:attemptStart,:attemptEnd,:publication,'DRAFT')
            """,p);return build(id);
    }
    @Override public RankingBuild open(UUID cohortId,Instant now){
        int changed=jdbc.update("UPDATE leaderboard_cohort SET event_status='OPEN' WHERE id=:id AND cohort_type IN ('EVENT','WEEKLY_CHALLENGE') AND event_status='DRAFT' AND registration_end>:now",
                p("id",cohortId).addValue("now",now.atOffset(ZoneOffset.UTC)));
        if(changed==0)throw new BusinessException(409,"EVENT_CANNOT_OPEN","Event must be draft with a future registration deadline");return build(cohortId);
    }
    @Override public Registration register(String email,UUID cohortId,Instant now){
        UUID user=user(email);var p=p("cohort",cohortId).addValue("user",user).addValue("now",now.atOffset(ZoneOffset.UTC));
        var event=jdbc.query("SELECT id FROM leaderboard_cohort WHERE id=:cohort AND cohort_type IN ('EVENT','WEEKLY_CHALLENGE') AND event_status='OPEN' AND registration_start<=:now AND registration_end>:now FOR UPDATE",p,(r,n)->r.getObject(1,UUID.class));
        if(event.isEmpty())throw new BusinessException(409,"EVENT_REGISTRATION_CLOSED","The event is not open for registration");
        jdbc.update("INSERT INTO leaderboard_participant(cohort_id,user_id) VALUES(:cohort,:user) ON CONFLICT DO NOTHING",p);
        jdbc.update("UPDATE user_profile SET leaderboard_opt_in=true,consent=consent||jsonb_build_object('leaderboardOptIn',true,'leaderboardUpdatedAt',:now::timestamptz),updated_at=:now WHERE user_id=:user",p);
        return registration(cohortId,user);
    }
    @Override public Registration registration(String email,UUID cohortId){
        var value=registration(cohortId,user(email));
        if(value==null)throw new BusinessException(404,"EVENT_REGISTRATION_NOT_FOUND","Event registration was not found");return value;
    }
    @Override public EventAttempt start(String email,UUID cohortId,String key,Instant now){
        UUID user=user(email);var p=p("cohort",cohortId).addValue("user",user).addValue("now",now.atOffset(ZoneOffset.UTC));
        var event=jdbc.query("""
            SELECT h.form_id,h.form_set_id,h.cohort_type,h.attempt_end,f.blueprint_version_id,v.duration_seconds
            FROM leaderboard_cohort h JOIN exam_form f ON f.id=h.form_id JOIN blueprint_version v ON v.id=f.blueprint_version_id
            WHERE h.id=:cohort AND h.cohort_type IN ('EVENT','WEEKLY_CHALLENGE') AND h.event_status='OPEN'
              AND h.attempt_start<=:now AND h.attempt_end>:now AND f.status IN ('ACTIVE','PUBLISHED') FOR UPDATE OF h
            """,p,(r,n)->new Object[]{r.getObject("form_id",UUID.class),r.getObject("form_set_id",UUID.class),r.getString("cohort_type"),
                time(r,"attempt_end"),r.getObject("blueprint_version_id",UUID.class),r.getInt("duration_seconds")});
        if(event.isEmpty())throw new BusinessException(409,"EVENT_ATTEMPT_CLOSED","The event is not accepting attempts");
        var registration=registration(cohortId,user);if(registration==null)throw new BusinessException(409,"EVENT_REGISTRATION_REQUIRED","Register for the event before starting");
        if(registration.attemptId()!=null){
            var existing=jdbc.queryForObject("SELECT status,started_at,deadline_at,form_id FROM attempt WHERE id=:id",p("id",registration.attemptId()),(r,n)->new EventAttempt(registration.attemptId(),r.getString("status"),time(r,"started_at"),time(r,"deadline_at"),r.getObject("form_id",UUID.class)));
            return existing;
        }
        if(Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM attempt WHERE user_id=:user AND status IN ('IN_PROGRESS','FINALIZING'))",p,Boolean.class)))
            throw new BusinessException(409,"ACTIVE_ATTEMPT_EXISTS","Finish the active learning session before starting this event");
        Object[] row=event.getFirst();UUID form=(UUID)row[0];
        if("WEEKLY_CHALLENGE".equals(row[2])){
            p.addValue("set",row[1]);
            jdbc.update("""
                INSERT INTO leaderboard_form_assignment(cohort_id,user_id,form_id)
                SELECT :cohort,:user,pick.id FROM (
                  SELECT f.id,row_number() OVER(ORDER BY f.variant_number)-1 AS slot,
                    count(*) OVER() AS total FROM exam_form f
                  WHERE f.form_set_id=:set AND f.status IN ('ACTIVE','PUBLISHED')
                ) pick
                WHERE pick.slot=mod(abs(hashtextextended(cast(:cohort AS text)||chr(58)||cast(:user AS text),149252)),pick.total)
                ON CONFLICT(cohort_id,user_id) DO NOTHING
                """,p);
            form=jdbc.queryForObject("SELECT form_id FROM leaderboard_form_assignment WHERE cohort_id=:cohort AND user_id=:user",p,UUID.class);
        }
        UUID version=jdbc.queryForObject("SELECT blueprint_version_id FROM exam_form WHERE id=:id",p("id",form),UUID.class);
        UUID attempt=UUID.randomUUID();Instant deadline=now.plusSeconds((int)row[5]);if(deadline.isAfter((Instant)row[3]))deadline=(Instant)row[3];
        p.addValue("attempt",attempt).addValue("form",form).addValue("version",version).addValue("key",key)
            .addValue("hash",ExamService.hash("LEADERBOARD_EVENT:"+cohortId)).addValue("deadline",deadline.atOffset(ZoneOffset.UTC));
        jdbc.update("""
            INSERT INTO attempt(id,user_id,blueprint_version_id,form_id,leaderboard_cohort_id,mode,status,idempotency_key,request_hash,started_at,deadline_at)
            VALUES(:attempt,:user,:version,:form,:cohort,'TRYOUT','IN_PROGRESS',:key,:hash,:now,:deadline)
            """,p);
        jdbc.update("""
            INSERT INTO attempt_item(id,attempt_id,question_id,question_version_id,section_id,position,option_order)
            SELECT gen_random_uuid(),:attempt,qv.question_id,item.question_version_id,item.section_id,item.position,
              CASE WHEN jsonb_array_length(item.option_order)>0 THEN item.option_order ELSE coalesce((
                SELECT jsonb_agg(o.option_code ORDER BY
                  CASE WHEN qv.shuffle_allowed THEN md5(:form::text||':'||o.option_code) END,
                  CASE WHEN NOT qv.shuffle_allowed THEN o.original_position END)
                FROM question_option o WHERE o.question_version_id=item.question_version_id
              ),'[]'::jsonb) END
            FROM exam_form_item item JOIN question_version qv ON qv.id=item.question_version_id
            WHERE item.form_id=:form ORDER BY item.position
            """,p);
        int items=jdbc.queryForObject("SELECT count(*) FROM attempt_item WHERE attempt_id=:attempt",p,Integer.class);
        if(items==0)throw new BusinessException(409,"EVENT_FORM_EMPTY","The event form has no questions");
        jdbc.update("UPDATE leaderboard_participant SET status='STARTED',attempt_id=:attempt WHERE cohort_id=:cohort AND user_id=:user",p);
        return new EventAttempt(attempt,"IN_PROGRESS",now,deadline,form);
    }
    @Override public RankingBuild close(UUID cohortId,Instant now){
        int changed=jdbc.update("UPDATE leaderboard_cohort SET event_status='CLOSED' WHERE id=:id AND cohort_type IN ('EVENT','WEEKLY_CHALLENGE') AND event_status IN ('OPEN','CLOSED') AND attempt_end<=:now",
                p("id",cohortId).addValue("now",now.atOffset(ZoneOffset.UTC)));
        if(changed==0)throw new BusinessException(409,"EVENT_CANNOT_CLOSE","Event is not open");return build(cohortId);
    }
    @Override public RankingBuild recalculate(UUID cohortId,Instant now){
        var p=p("id",cohortId).addValue("now",now.atOffset(ZoneOffset.UTC));
        var status=jdbc.query("SELECT event_status FROM leaderboard_cohort WHERE id=:id AND cohort_type IN ('EVENT','WEEKLY_CHALLENGE') FOR UPDATE",p,(r,n)->r.getString(1));
        if(status.isEmpty()||!java.util.List.of("CLOSED","REVIEWING").contains(status.getFirst()))throw new BusinessException(409,"EVENT_NOT_READY_FOR_RANKING","Close the event before calculating rankings");
        jdbc.update("UPDATE leaderboard_cohort SET event_status='REVIEWING' WHERE id=:id",p);
        if(Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM leaderboard_entry WHERE cohort_id=:id)",p,Boolean.class))){
            UUID snapshot=UUID.randomUUID();p.addValue("snapshot",snapshot).addValue("period",now.atZone(ZoneId.of("Asia/Jakarta")).toLocalDate());
            int created=jdbc.update("""
                INSERT INTO leaderboard_snapshot_run(id,cohort_id,comparison_period,comparison_at,ranking_policy_version)
                VALUES(:snapshot,:id,:period,:now,(SELECT ranking_policy_version FROM leaderboard_cohort WHERE id=:id))
                ON CONFLICT(cohort_id,comparison_period) DO NOTHING
                """,p);
            if(created>0)jdbc.update("""
                INSERT INTO leaderboard_snapshot_entry(snapshot_run_id,user_id,rank,total_score)
                SELECT :snapshot,user_id,rank,coalesce(total_score_snapshot,s.total_score)
                FROM leaderboard_entry e JOIN score_run s ON s.id=e.score_run_id WHERE e.cohort_id=:id
                """,p);
        }
        jdbc.update("UPDATE leaderboard_participant p SET status='FINISHED' FROM attempt a WHERE p.cohort_id=:id AND p.attempt_id=a.id AND a.status='COMPLETED' AND p.status<>'DISQUALIFIED'",p);
        jdbc.update("""
            INSERT INTO leaderboard_integrity_review(cohort_id,user_id,attempt_id,violation_count,suspicious_duration,risk_level,decision)
            SELECT :id,p.user_id,a.id,count(e.event_id),extract(epoch from(a.finalized_at-a.started_at))<60,
              CASE WHEN a.terminal_reason='INTEGRITY_VIOLATION' THEN 'HIGH' WHEN count(e.event_id)>=3 THEN 'MEDIUM' ELSE 'LOW' END,
              CASE WHEN a.terminal_reason='INTEGRITY_VIOLATION' THEN 'PENDING' ELSE 'APPROVED' END
            FROM leaderboard_participant p JOIN attempt a ON a.id=p.attempt_id
            LEFT JOIN tryout_integrity_event e ON e.attempt_id=a.id WHERE p.cohort_id=:id
            GROUP BY p.user_id,a.id,a.finalized_at,a.started_at,a.terminal_reason
            ON CONFLICT(cohort_id,user_id) DO UPDATE SET violation_count=excluded.violation_count,
              suspicious_duration=excluded.suspicious_duration,risk_level=excluded.risk_level
            """,p);
        jdbc.update("DELETE FROM leaderboard_entry WHERE cohort_id=:id",p);
        jdbc.update("""
            INSERT INTO leaderboard_entry(cohort_id,user_id,score_run_id,rank,display_name_snapshot,total_score_snapshot,
              correct_count_snapshot,effective_duration_seconds,integrity_status,ranking_policy_version,
              target_kind_snapshot,target_institution_snapshot,target_program_snapshot)
            SELECT :id,ranked.user_id,ranked.score_id,ranked.rank,ranked.display_name,ranked.total_score,ranked.correct_count,
              ranked.duration_seconds,'APPROVED',ranked.policy_version,ranked.target_kind,ranked.target_institution,ranked.target_program FROM (
              SELECT p.user_id,s.id score_id,up.display_name,s.total_score,coalesce((s.details->>'correct')::int,0) correct_count,
                extract(epoch from(a.finalized_at-a.started_at))::bigint duration_seconds,h.ranking_policy_version policy_version,
                t.kind target_kind,t.institution target_institution,t.program target_program,
                rank() OVER(ORDER BY s.total_score DESC,coalesce((s.details->>'correct')::int,0) DESC,
                  extract(epoch from(a.finalized_at-a.started_at)) ASC,a.finalized_at ASC) rank
              FROM leaderboard_participant p JOIN leaderboard_cohort h ON h.id=p.cohort_id
              JOIN attempt a ON a.id=p.attempt_id AND a.status='COMPLETED' AND a.terminal_reason IN ('SUBMITTED','TIMED_OUT')
              JOIN score_run s ON s.attempt_id=a.id AND s.scoring_policy_id=h.scoring_policy_id
              JOIN user_profile up ON up.user_id=p.user_id AND up.leaderboard_opt_in
              LEFT JOIN target t ON t.id=up.target_id
              JOIN leaderboard_integrity_review review ON review.cohort_id=p.cohort_id AND review.user_id=p.user_id AND review.decision='APPROVED'
              WHERE p.cohort_id=:id AND p.status='FINISHED'
            ) ranked
            """,p);
        jdbc.update("UPDATE leaderboard_cohort SET last_calculated_at=:now WHERE id=:id",p);
        return build(cohortId);
    }
    @Override public RankingBuild publish(UUID cohortId,Instant now){
        var p=p("id",cohortId).addValue("now",now.atOffset(ZoneOffset.UTC));
        if(Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM leaderboard_integrity_review WHERE cohort_id=:id AND decision='PENDING')",p,Boolean.class)))
            throw new BusinessException(409,"INTEGRITY_REVIEW_PENDING","Resolve pending integrity reviews before publication");
        int changed=jdbc.update("UPDATE leaderboard_cohort SET event_status='PUBLISHED',published_at=:now WHERE id=:id AND event_status='REVIEWING' AND publication_at<=:now",p);
        if(changed==0)throw new BusinessException(409,"EVENT_NOT_READY_TO_PUBLISH","Calculate the ranking before publication");
        jdbc.update("UPDATE leaderboard_entry SET published_at=:now WHERE cohort_id=:id",p);return build(cohortId);
    }
    @Override
    public Optional<IntegrityDecision> integrityDecision(UUID cohortId, UUID userId) {
        return jdbc.query("""
            SELECT review.user_id, review.decision, participant.status
            FROM leaderboard_integrity_review review
            JOIN leaderboard_participant participant
              ON participant.cohort_id=review.cohort_id AND participant.user_id=review.user_id
            WHERE review.cohort_id=:cohort AND review.user_id=:user
            """, p("cohort", cohortId).addValue("user", userId),
                (r, n) -> new IntegrityDecision(r.getObject("user_id", UUID.class), r.getString("decision"), r.getString("status")))
            .stream().findFirst();
    }

    @Override public RankingBuild decide(UUID cohortId,UUID userId,boolean disqualify,String reason,UUID reviewer,Instant now){
        var p=p("cohort",cohortId).addValue("user",userId).addValue("reviewer",reviewer).addValue("reason",reason).addValue("now",now.atOffset(ZoneOffset.UTC));
        int changed=jdbc.update("UPDATE leaderboard_integrity_review SET decision=:decision,reason=:reason,reviewed_by=:reviewer,reviewed_at=:now WHERE cohort_id=:cohort AND user_id=:user",p.addValue("decision",disqualify?"DISQUALIFIED":"APPROVED"));
        if(changed==0)throw new BusinessException(404,"INTEGRITY_REVIEW_NOT_FOUND","Integrity review was not found");
        jdbc.update("UPDATE leaderboard_participant SET status=CASE WHEN :disqualify THEN 'DISQUALIFIED' ELSE 'FINISHED' END,disqualification_reason=CASE WHEN :disqualify THEN :reason ELSE NULL END,reviewed_by=:reviewer,reviewed_at=:now WHERE cohort_id=:cohort AND user_id=:user",p.addValue("disqualify",disqualify));
        return build(cohortId);
    }
    private RankingBuild build(UUID id){return jdbc.queryForObject("""
        SELECT h.event_status,h.publication_at,count(DISTINCT p.user_id) participants,count(DISTINCT e.user_id) ranked
        FROM leaderboard_cohort h LEFT JOIN leaderboard_participant p ON p.cohort_id=h.id
        LEFT JOIN leaderboard_entry e ON e.cohort_id=h.id WHERE h.id=:id GROUP BY h.id
        """,p("id",id),(r,n)->new RankingBuild(id,r.getString("event_status"),r.getLong("participants"),r.getLong("ranked"),time(r,"publication_at")));
    }
}
