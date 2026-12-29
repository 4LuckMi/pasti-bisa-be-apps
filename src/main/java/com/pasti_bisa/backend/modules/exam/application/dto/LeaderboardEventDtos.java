package com.pasti_bisa.backend.modules.exam.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class LeaderboardEventDtos {
    private LeaderboardEventDtos() {}
    public record Registration(UUID cohortId,UUID userId,String status,UUID attemptId,Instant registeredAt) {}
    public record CreateEventRequest(@NotBlank @Size(max=80) String code,@NotBlank @Size(max=180) String title,
            @NotNull UUID formId,@NotNull UUID scoringPolicyId,@NotNull Instant registrationStart,
            @NotNull Instant registrationEnd,@NotNull Instant attemptStart,@NotNull Instant attemptEnd,
            @NotNull Instant publicationAt) {}
    public record CreateWeeklyChallengeRequest(@NotBlank @Size(max=80) String code,@NotBlank @Size(max=180) String title,
            @NotNull UUID formSetId,@NotNull Instant registrationStart,@NotNull Instant registrationEnd,
            @NotNull Instant attemptStart,@NotNull Instant attemptEnd,@NotNull Instant publicationAt) {}
    public record EventAttempt(UUID attemptId,String status,Instant startedAt,Instant deadlineAt,UUID formId) {
        public EventAttempt(UUID attemptId,String status,Instant startedAt,Instant deadlineAt){this(attemptId,status,startedAt,deadlineAt,null);}
    }
    public record AdminDecision(@NotBlank @Size(max=500) String reason) {}
    public record RankingBuild(UUID cohortId,String status,long participantCount,long rankedCount,Instant publicationAt) {}
    /** Audit state of one participant review. */
    public record IntegrityDecision(UUID userId, String decision, String participantStatus) {}
    public record EventStanding(int rank,String displayName,BigDecimal totalScore,int correctCount,long effectiveDurationSeconds) {}
}
