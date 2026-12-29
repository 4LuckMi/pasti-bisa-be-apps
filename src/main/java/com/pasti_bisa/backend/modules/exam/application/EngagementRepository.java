package com.pasti_bisa.backend.modules.exam.application;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import com.pasti_bisa.backend.modules.exam.application.dto.EngagementDtos.*;

public interface EngagementRepository {
    PointsAccount points(String email);
    List<QuotaProduct> products();
    RedemptionResponse redeem(String email,String productCode,String key,Instant now);
    void awardAttempt(UUID attemptId,Instant now);
    void awardGoals(UUID attemptId,Instant now);
    List<GoalConfiguration> goals();
    /** Locks every goal version of the tier so the active one cannot change before the update. */
    void lockGoals(String membershipTier);
    GoalConfiguration configureGoal(UUID id, GoalConfigurationRequest request);
    SnapshotResult snapshot(UUID cohortId,LocalDate period,Instant now);
    PointsAdjustmentResult adjust(PointsAdjustmentRequest request,String key,Instant now);
}
