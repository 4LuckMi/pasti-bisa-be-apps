package com.pasti_bisa.backend.modules.exam.application;

import java.time.Clock;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.administration.application.AdministrationRepository;
import com.pasti_bisa.backend.modules.exam.application.dto.LeaderboardEventDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Service
public class LeaderboardEventService {
    private static final String ENTITY_TYPE = "LEADERBOARD_COHORT";

    private final LeaderboardEventRepository repository;
    private final AdministrationRepository administration;
    private final Clock clock;

    public LeaderboardEventService(LeaderboardEventRepository repository, AdministrationRepository administration, Clock clock) {
        this.repository = repository;
        this.administration = administration;
        this.clock = clock;
    }

    @Transactional
    public RankingBuild create(String email, CreateEventRequest request, String requestId) {
        UUID actor = administration.requireAdmin(email);
        validateWindows(request.registrationStart(),request.registrationEnd(),request.attemptStart(),request.attemptEnd(),request.publicationAt());
        var result = repository.create(request, clock.instant());
        administration.recordAudit(actor, "LEADERBOARD_EVENT_CREATED", ENTITY_TYPE, result.cohortId(),
            "Create leaderboard event", requestId, null, request);
        return result;
    }

    @Transactional
    public RankingBuild createWeekly(String email, CreateWeeklyChallengeRequest request, String requestId) {
        UUID actor = administration.requireAdmin(email);
        validateWindows(request.registrationStart(),request.registrationEnd(),request.attemptStart(),request.attemptEnd(),request.publicationAt());
        var result = repository.createWeekly(request, clock.instant());
        administration.recordAudit(actor, "WEEKLY_CHALLENGE_CREATED", ENTITY_TYPE, result.cohortId(),
            "Create weekly challenge", requestId, null, request);
        return result;
    }

    private static void validateWindows(java.time.Instant registrationStart,java.time.Instant registrationEnd,
            java.time.Instant attemptStart,java.time.Instant attemptEnd,java.time.Instant publicationAt){
        if(!registrationStart.isBefore(registrationEnd)||!attemptStart.isBefore(attemptEnd)
                ||registrationEnd.isAfter(attemptEnd)||attemptEnd.isAfter(publicationAt))
            throw new BusinessException(400,"INVALID_EVENT_WINDOWS","Registration, attempt, and publication windows are invalid");
    }

    @Transactional
    public RankingBuild open(String email, UUID id, String requestId) {
        return change(email, id, "LEADERBOARD_EVENT_OPENED", "Open leaderboard event", requestId,
            () -> repository.open(id, clock.instant()));
    }

    @Transactional public Registration register(String email,UUID cohortId){return repository.register(email,cohortId,clock.instant());}
    public Registration registration(String email,UUID cohortId){return repository.registration(email,cohortId);}
    @Transactional public EventAttempt start(String email,UUID cohortId,String key){
        if(key==null||!key.matches("[A-Za-z0-9._:-]{8,128}"))throw new BusinessException(400,"IDEMPOTENCY_KEY_REQUIRED","Send an Idempotency-Key with 8 to 128 safe characters");
        return repository.start(email,cohortId,key,clock.instant());
    }

    @Transactional
    public RankingBuild close(String email, UUID id, String requestId) {
        return change(email, id, "LEADERBOARD_EVENT_CLOSED", "Close leaderboard event", requestId,
            () -> repository.close(id, clock.instant()));
    }

    @Transactional
    public RankingBuild recalculate(String email, UUID id, String requestId) {
        return change(email, id, "LEADERBOARD_RANKING_RECALCULATED", "Recalculate leaderboard ranking", requestId,
            () -> repository.recalculate(id, clock.instant()));
    }

    @Transactional
    public RankingBuild publish(String email, UUID id, String requestId) {
        return change(email, id, "LEADERBOARD_RANKING_PUBLISHED", "Publish leaderboard ranking", requestId,
            () -> repository.publish(id, clock.instant()));
    }

    @Transactional
    public RankingBuild decide(String email, UUID cohort, UUID user, boolean disqualify, String reason, String requestId) {
        UUID actor = administration.requireAdmin(email);
        repository.lock(cohort);
        var before = repository.integrityDecision(cohort, user);
        var result = repository.decide(cohort, user, disqualify, reason, actor, clock.instant());
        var after = repository.integrityDecision(cohort, user);
        administration.recordAudit(actor, disqualify ? "LEADERBOARD_PARTICIPANT_DISQUALIFIED" : "LEADERBOARD_PARTICIPANT_APPROVED",
            ENTITY_TYPE, cohort, reason, requestId, before.orElse(null), after.orElse(null));
        return result;
    }

    /** The mutation rejects a missing cohort with its own error, so an empty lock is not an error here. */
    private RankingBuild change(String email, UUID id, String action, String reason, String requestId,
            Supplier<RankingBuild> mutation) {
        UUID actor = administration.requireAdmin(email);
        var before = repository.lock(id);
        var result = mutation.get();
        administration.recordAudit(actor, action, ENTITY_TYPE, id, reason, requestId, before.orElse(null), result);
        return result;
    }
}
