package com.pasti_bisa.backend.modules.content.application.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import jakarta.validation.constraints.*;

public final class QuestionSetReleaseDtos {
    private QuestionSetReleaseDtos() {}

    public record ReleaseSelectionRequest(@Size(max=2000) List<@NotNull UUID> questionIds) {
        public ReleaseSelectionRequest { questionIds=questionIds==null?List.of():List.copyOf(questionIds); }
    }

    public record CreateReleaseRequest(@Size(max=2000) List<@NotNull UUID> questionIds,
            @NotBlank @Size(max=500) String reason) {
        public CreateReleaseRequest { questionIds=questionIds==null?List.of():List.copyOf(questionIds); }
    }

    public record ReleaseDecisionRequest(@Min(0) long expectedRevision,
            @NotBlank @Size(max=500) String reason) {}

    public record ReleaseQuery(
            @Pattern(regexp="DRAFT|SUBMITTED|APPROVED|REJECTED|SUPERSEDED") String status,
            @Min(0) Integer offset,@Min(1) @Max(100) Integer limit) {
        public ReleaseQuery { offset=offset==null?0:offset;limit=limit==null?20:limit; }
    }

    public record ReleaseBreakdown(UUID subtestId,String subtestName,long questionCount) {}

    public record ReleasePreview(UUID questionSetId,String sourceCode,String sourceTitle,String usageScope,
            int requestedCount,int eligibleCount,int excludedCount,List<ReleaseBreakdown> breakdown) {}

    public record ReleaseSummary(UUID id,UUID questionSetId,UUID examTypeId,String sourceCode,String sourceTitle,
            int sourceYear,int releaseNumber,String status,String usageScope,long revision,int requestedCount,
            int itemCount,int excludedCount,UUID createdBy,UUID submittedBy,UUID approvedBy,UUID rejectedBy,
            UUID supersededBy,String decisionReason,Instant createdAt,Instant submittedAt,Instant approvedAt,
            Instant rejectedAt,Instant updatedAt) {}

    public record ReleaseItem(int position,UUID questionId,UUID questionVersionId,UUID subtestId,UUID topicId,
            String sourceItemCode,String difficulty,String answerType) {}
}
