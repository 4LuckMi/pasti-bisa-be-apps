package com.pasti_bisa.backend.modules.exam.application;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import com.pasti_bisa.backend.modules.exam.application.dto.LeaderboardEventDtos.*;

public interface LeaderboardEventRepository {
    /** Locks the cohort row and returns its state, or empty when it does not exist. */
    Optional<RankingBuild> lock(UUID cohortId);
    RankingBuild create(CreateEventRequest request,Instant now);
    RankingBuild createWeekly(CreateWeeklyChallengeRequest request,Instant now);
    RankingBuild open(UUID cohortId,Instant now);
    Registration register(String email,UUID cohortId,Instant now);
    Registration registration(String email,UUID cohortId);
    EventAttempt start(String email,UUID cohortId,String idempotencyKey,Instant now);
    RankingBuild close(UUID cohortId,Instant now);
    RankingBuild recalculate(UUID cohortId,Instant now);
    RankingBuild publish(UUID cohortId,Instant now);
    Optional<IntegrityDecision> integrityDecision(UUID cohortId, UUID userId);
    RankingBuild decide(UUID cohortId,UUID userId,boolean disqualify,String reason,UUID reviewer,Instant now);
}
