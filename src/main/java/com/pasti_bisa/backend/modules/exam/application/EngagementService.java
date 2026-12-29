package com.pasti_bisa.backend.modules.exam.application;

import java.time.*;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.administration.application.AdministrationRepository;
import com.pasti_bisa.backend.modules.exam.application.dto.EngagementDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Service
public class EngagementService {
    private static final ZoneId WIB=ZoneId.of("Asia/Jakarta");
    private final EngagementRepository repository;
    private final AdministrationRepository administration;
    private final Clock clock;

    public EngagementService(EngagementRepository repository, AdministrationRepository administration, Clock clock) {
        this.repository = repository;
        this.administration = administration;
        this.clock = clock;
    }

    public PointsAccount points(String email){return repository.points(email);}
    public List<QuotaProduct> products(){return repository.products();}
    @Transactional public RedemptionResponse redeem(String email,String productCode,String key){requireKey(key);return repository.redeem(email,productCode,key,clock.instant());}
    @Transactional public void awardAttempt(UUID attemptId){var now=clock.instant();repository.awardAttempt(attemptId,now);repository.awardGoals(attemptId,now);}
    public List<GoalConfiguration> goals(){return repository.goals();}

    @Transactional
    public GoalConfiguration configureGoal(String email, GoalConfigurationRequest request, String requestId) {
        UUID actor = administration.requireAdmin(email);
        repository.lockGoals(request.membershipTier());
        var before = repository.goals().stream()
            .filter(goal -> goal.active() && goal.membershipTier().equals(request.membershipTier()))
            .findFirst().orElse(null);
        UUID id = UUID.randomUUID();
        var result = repository.configureGoal(id, request);
        administration.recordAudit(actor, "GOAL_CONFIGURED", "GOAL_CONFIGURATION", id, request.reason(), requestId, before, result);
        return result;
    }

    @Transactional
    public SnapshotResponse snapshot(String email, UUID cohortId, String requestId) {
        UUID actor = administration.requireAdmin(email);
        var now = clock.instant();
        var result = repository.snapshot(cohortId, now.atZone(WIB).toLocalDate(), now);
        if (result.created()) {
            administration.recordAudit(actor, "LEADERBOARD_SNAPSHOT_CREATED", "LEADERBOARD_COHORT", cohortId,
                "Create leaderboard snapshot", requestId, null, result.snapshot());
        }
        return result.snapshot();
    }

    @Transactional
    public PointsAccount adjust(String email, PointsAdjustmentRequest request, String key, String requestId) {
        UUID actor = administration.requireAdmin(email);
        requireKey(key);
        if (request.delta() == 0) {
            throw new BusinessException(400, "INVALID_POINTS_DELTA", "Adjustment delta cannot be zero");
        }
        var result = repository.adjust(request, key, clock.instant());
        if (result.applied()) {
            administration.recordAudit(actor, "POINTS_ADJUSTED", "POINTS_ACCOUNT", request.userId(), request.reason(), requestId,
                new PointsBalanceState(result.previousBalance()), new PointsBalanceState(result.account().balance()));
        }
        return result.account();
    }

    private static void requireKey(String key){if(key==null||!key.matches("[A-Za-z0-9._:-]{8,128}"))throw new BusinessException(400,"IDEMPOTENCY_KEY_REQUIRED","Send an Idempotency-Key with 8 to 128 safe characters");}
}
