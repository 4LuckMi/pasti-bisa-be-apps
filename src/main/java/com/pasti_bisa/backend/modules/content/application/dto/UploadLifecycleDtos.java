package com.pasti_bisa.backend.modules.content.application.dto;
import java.time.Instant;
import java.util.UUID;
import jakarta.validation.constraints.*;
public final class UploadLifecycleDtos {
 private UploadLifecycleDtos(){}
 public record UploadHistoryQuery(@Pattern(regexp="PDF|EXCEL") String format,@Pattern(regexp="QUEUED|READY|NEEDS_INPUT|FAILED") String status,
  Boolean trashed,@Min(0) Integer offset,@Min(1) @Max(100) Integer limit,
  @Size(max=180) String search,UUID examTypeId,@Pattern(regexp="CORRECTION|READY|DRAFT|PUBLISHED") String stage){
  public UploadHistoryQuery{trashed=Boolean.TRUE.equals(trashed);offset=offset==null?0:offset;limit=limit==null?20:limit;}
 }
 public record UploadMutation(@NotNull @Min(0) Long expectedRevision,@NotBlank @Size(max=500) String reason){}
 public record UploadUploader(UUID id,String displayName){}
 public record UploadPermissions(boolean canDelete,String deleteBlockedReason,boolean canRestore,String restoreBlockedReason){}
 public record UploadHistoryItem(UUID id,String inputFormat,String originalName,String sourceTitle,Instant createdAt,UploadUploader uploader,
  String status,String jobStatus,int candidateCount,int validCount,int invalidCount,long savedQuestionCount,long revision,
  Instant deletedAt,UploadPermissions permissions,long invalidUnsavedCount,long validUnsavedCount,long draftCount,long publishedCount,long poolEligibleCount,String snapshotToken){}
 public record CollectionSummary(UUID id,String originalName,String sourceTitle,UploadUploader uploader,Instant createdAt,
  long revision,String snapshotToken,long invalidUnsavedCount,long validUnsavedCount,long draftCount,long publishedCount,long poolEligibleCount){}
}
