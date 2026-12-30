package com.pasti_bisa.backend.modules.exam.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import tools.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;

public final class ExamDtos {
    private ExamDtos() {}
    public record StartTryoutRequest(@NotNull UUID tryoutId) {}
    @Schema(description = "Send topicId, or category (with subtestId only for SEKOLAH)")
    public record StartPracticeRequest(UUID topicId, @Pattern(regexp = "(?i)UTBK|CPNS|KEDINASAN|SEKOLAH") String category,
            UUID subtestId, @NotNull @Min(1) @Max(50) Integer questionCount) {
        public StartPracticeRequest(UUID topicId, int questionCount) {
            this(topicId, null, null, questionCount);
        }
    }
    public record AnswerRequest(UUID selectedOptionId, Boolean flagged, @NotNull @Min(0) Integer expectedRevision,@jakarta.validation.constraints.Size(max=5) List<@NotNull UUID> selectedOptionIds,
            @Schema(type="object",implementation=Object.class) JsonNode response) {
        public AnswerRequest { if(flagged==null) flagged=false; }
        public AnswerRequest(UUID selectedOptionId,Boolean flagged,Integer expectedRevision){this(selectedOptionId,flagged,expectedRevision,null,null);}
        public AnswerRequest(UUID selectedOptionId,Boolean flagged,Integer expectedRevision,List<UUID> selectedOptionIds){this(selectedOptionId,flagged,expectedRevision,selectedOptionIds,null);}
    }
    public record FinalizeRequest(Boolean abandon) {}
    public record AnswerResponse(int position, UUID selectedOptionId, boolean flagged, int revision, Instant receivedAt,List<UUID> selectedOptionIds,JsonNode response) {
        public AnswerResponse(int position,UUID selectedOptionId,boolean flagged,int revision,Instant receivedAt,List<UUID> selectedOptionIds){this(position,selectedOptionId,flagged,revision,receivedAt,selectedOptionIds,null);}
    }
    public record Navigation(int position, boolean answered, boolean flagged, int revision) {}
    public record IntegrityPolicy(int violationCount, int maximumViolations) {}
    public record IntegrityEventRequest(@NotNull UUID eventId,
            @NotNull @Pattern(regexp="TAB_HIDDEN|FULLSCREEN_EXIT") String type,
            @NotNull Instant occurredAt) {}
    public record IntegrityEventResponse(UUID attemptId, String status, String terminalReason,
            int violationCount, int maximumViolations, boolean autoFinalized) {}
    public record IntegrityEvent(UUID eventId, String idempotencyKey, String type, Instant occurredAt,
            int violationCount, boolean autoFinalized) {}
    public record SessionResponse(UUID attemptId, UUID tryoutId, String mode, String status, String terminalReason,
            Instant serverNow, Instant startedAt, Instant deadlineAt, List<Navigation> questions,
            Instant finalizedAt, CourseContext context, IntegrityPolicy integrity) {}
    public record SessionSection(int position,UUID subtestId,String name,int questionCount) {}
    public record CourseContext(String title,String category,String examType,UUID topicId,String topicName,List<SessionSection> sections) {}
    public record SectionResponse(UUID id, UUID subtestId, String name, int position, int questionCount, long available) {}
    public record TryoutDetail(UUID id, String title, String category, int durationSeconds, String scoringMethod,
            BigDecimal scale, boolean demo, boolean ready, List<SectionResponse> sections) {}
    public record SectionResult(UUID subtestId, int correct, int wrong, int empty, BigDecimal points,
            BigDecimal maxPoints, BigDecimal accuracy) {}
    public record ResultResponse(UUID attemptId, String status, String terminalReason, String method, String policyVersion,
            BigDecimal totalScore, @Schema(type = "object", implementation = Object.class) JsonNode details, List<SectionResult> sections,
            Instant finalizedAt, StudentExperienceDtos.Processing processing) {}

    public record Blueprint(UUID id, UUID blueprintId, UUID examTypeId, int durationSeconds, UUID policyId,
            String method, BigDecimal scale, JsonNode rules, String policyCode, int policyVersion) {}
    public record DifficultyQuota(String difficulty,int count) {}
    public record Section(UUID id, UUID subtestId, int position, int count, UUID topicId, Integer sourceYear,
            List<DifficultyQuota> difficultyQuotas,String repeatPolicy) {
        public Section(UUID id,UUID subtestId,int position,int count,UUID topicId,Integer sourceYear){this(id,subtestId,position,count,topicId,sourceYear,List.of(),null);}
    }
    public record PoolItem(UUID questionId, UUID versionId, boolean shuffleAllowed,String answerType) {public PoolItem(UUID questionId,UUID versionId,boolean shuffleAllowed){this(questionId,versionId,shuffleAllowed,"SINGLE_CHOICE");}}
    public record Option(UUID id, String code, boolean correct, BigDecimal weight) {}
    public record Attempt(UUID id, UUID userId, UUID blueprintVersionId, UUID blueprintId, String mode, String status,
            String requestHash, String terminalReason, Instant startedAt, Instant deadlineAt, Instant finalizedAt) {}
}
