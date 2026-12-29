package com.pasti_bisa.backend.modules.exam.application.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import jakarta.validation.constraints.*;

public final class EngagementDtos {
    private EngagementDtos() {}
    public record PointsAccount(int balance,Instant updatedAt,List<PointsEntry> recentEntries) {}
    public record PointsEntry(UUID id,String eventType,UUID sourceId,int delta,Instant occurredAt) {}
    public record QuotaProduct(String code,String mode,int quotaAmount,int pointsCost,Integer validityDays) {}
    public record RedemptionRequest(@NotBlank @Size(max=48) String productCode) {}
    public record RedemptionResponse(UUID ledgerId,String productCode,int pointsSpent,int balance,UUID quotaGrantId,
            String mode,int grantedCount,Instant expiresAt) {}
    public record GoalConfiguration(String membershipTier,int dailyTargetQuestions,int dailyTargetMinutes,
            int weeklyTargetSessions,int version,boolean active) {}
    public record GoalConfigurationRequest(@Pattern(regexp="FREE|PREMIUM") String membershipTier,
            @Min(1) @Max(1000) int dailyTargetQuestions,@Min(1) @Max(1440) Integer dailyTargetMinutes,
            @Min(1) @Max(100) int weeklyTargetSessions,@NotBlank @Size(max=500) String reason) {
        public int resolvedDailyTargetMinutes(){return dailyTargetMinutes==null?20:dailyTargetMinutes;}
    }
    public record SnapshotResponse(UUID id,UUID cohortId,java.time.LocalDate comparisonPeriod,Instant comparisonAt,int entries) {}
    /** {@code created} is false when today's snapshot already existed. */
    public record SnapshotResult(boolean created, SnapshotResponse snapshot) {}
    /** {@code applied} is false when the idempotency key was already used. */
    public record PointsAdjustmentResult(boolean applied, int previousBalance, PointsAccount account) {}
    /** Audit state of a points balance, without the user's ledger entries. */
    public record PointsBalanceState(int balance) {}
    public record PointsAdjustmentRequest(@NotNull UUID userId,@Min(-1000000) @Max(1000000) int delta,
            @NotBlank @Size(max=500) String reason) {}
}
