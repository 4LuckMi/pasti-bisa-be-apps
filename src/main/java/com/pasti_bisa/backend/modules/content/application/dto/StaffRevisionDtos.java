package com.pasti_bisa.backend.modules.content.application.dto;
import java.time.Instant;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
public final class StaffRevisionDtos {
    private StaffRevisionDtos(){}
    public record PublishReviewedRequest(@NotNull UUID expectedVersionId,@NotNull @Min(0) Long expectedRevision,
        @NotBlank @Size(max=500) String reason){}
    public record BulkPublishItem(@NotNull UUID questionId,@NotNull UUID expectedVersionId,@NotNull @Min(0) Long expectedRevision){}
    public record BulkPublishRequest(@NotEmpty @Size(max=100) List<@NotNull @Valid BulkPublishItem> items,
        @NotBlank @Size(max=500) String reason){}
    public record BulkPublishResponse(UUID operationId,boolean replayed,List<com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.QuestionResponse> items){}
    public record PublishOptions(UUID expectedVersionId,@Min(0) Long expectedRevision,@Size(max=500) String reason){}
    public record PublicationRequest(@NotNull UUID expectedPublishedVersionId,@NotNull @Min(0) Long expectedRevision,
        @NotBlank @Size(max=500) String reason){}
    public record PublicationState(UUID questionId,UUID publishedVersionId,String publicationStatus,long revision,
        String usageScope,long affectedBlueprintCount){}
    public record QueueQuery(@Pattern(regexp="IMPORT_FAILED|CANDIDATE_INVALID|CANDIDATE_UNSAVED|DRAFT_REVIEW") String actionCode,
        @Min(0) Integer offset,@Min(1) @Max(100) Integer limit){public QueueQuery{offset=offset==null?0:offset;limit=limit==null?20:limit;}}
    public record ActionItem(String itemType,UUID resourceId,String title,String actionCode,String status,Instant createdAt,Instant updatedAt){}
    public record CandidateQuery(UUID sheetId,@Pattern(regexp="VALID|INVALID") String validationStatus,
        @Pattern(regexp="SAVED|UNSAVED") String saveStatus,@Min(0) Integer offset,@Min(1) @Max(100) Integer limit){
        public CandidateQuery{offset=offset==null?0:offset;limit=limit==null?20:limit;}}
    public record CandidateSummary(long validCount,long invalidCount,long savedCount,long unsavedCount){}
    public record CandidatePage(List<com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.ExcelCandidate> items,
        long total,int offset,int limit,CandidateSummary summary){}
}
