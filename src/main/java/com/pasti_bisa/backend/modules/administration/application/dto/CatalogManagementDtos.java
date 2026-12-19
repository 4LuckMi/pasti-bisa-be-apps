package com.pasti_bisa.backend.modules.administration.application.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public final class CatalogManagementDtos {
    private CatalogManagementDtos() {}
    public record CategoryRequest(@NotBlank @Pattern(regexp="[A-Z][A-Z0-9_]{1,39}") String code,@NotBlank @Size(max=120) String name,
            @NotNull Boolean active,@NotBlank @Size(max=500) String reason) {}
    public record ExamTypeRequest(@NotNull UUID categoryId,@NotBlank @Pattern(regexp="[A-Z][A-Z0-9_]{1,39}") String code,
            @NotBlank @Size(max=120) String name,@NotNull Boolean active,@NotBlank @Size(max=500) String reason) {}
    public record SubtestRequest(@NotNull UUID examTypeId,@NotBlank @Pattern(regexp="[A-Z][A-Z0-9_]{1,39}") String code,
            @NotBlank @Size(max=120) String name,@NotNull Boolean active,@NotBlank @Size(max=500) String reason) {}
    public record TopicRequest(@NotNull UUID subtestId,@NotBlank @Pattern(regexp="[A-Z][A-Z0-9_]{1,79}") String code,
            @NotBlank @Size(max=160) String name,@NotNull Boolean active,@NotBlank @Size(max=500) String reason) {
        public TopicRequest(UUID subtestId,String name,Boolean active,String reason){this(subtestId,legacyCode(name),name,active,reason);}
        private static String legacyCode(String name){
            String value=name==null?"TOPIC":name.toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z0-9]+","_").replaceAll("^_+|_+$","");
            if(value.length()<2)value="TOPIC_"+value;if(!Character.isLetter(value.charAt(0)))value="T_"+value;
            return value.substring(0,Math.min(80,value.length()));
        }
    }
    public record TaxonomyItem(UUID id,UUID parentId,String code,String name,boolean active) {}
    public record TaxonomyTree(List<TaxonomyItem> categories,List<TaxonomyItem> examTypes,List<TaxonomyItem> subtests,List<TaxonomyItem> topics) {}
    public record PlanBenefits(boolean fullLeaderboard) {}
    public record PlanRequest(@NotBlank @Pattern(regexp="[A-Z][A-Z0-9_]{1,59}") String code,@NotBlank @Size(max=120) String name,
            @Min(1) @Max(36) int months,@Min(0) @Max(1000000000000L) long amountMinor,@NotBlank @Pattern(regexp="[A-Z]{3}") String currency,
            @NotNull @Valid PlanBenefits benefits,@NotBlank @Size(max=500) String reason) {}
    public record PlanResponse(UUID id,String code,String familyCode,int revision,String name,int months,long amountMinor,String currency,PlanBenefits benefits,boolean active) {}
    public record ActiveRequest(@NotNull Boolean active,@NotBlank @Size(max=500) String reason) {}
    public record ScoreRules(@DecimalMin("0.0001") @DecimalMax("1000") BigDecimal correctPoints,
            @DecimalMin("-1000") @DecimalMax("1000") BigDecimal wrongPoints,@DecimalMin("-1000") @DecimalMax("1000") BigDecimal emptyPoints) {}
    public record PolicyRequest(@NotBlank @Pattern(regexp="[A-Z][A-Z0-9_]{1,79}") String code,
            @NotBlank @Pattern(regexp="BINARY|OPTION_WEIGHT") String method,@NotNull @DecimalMin("0.0001") @DecimalMax("1000000") BigDecimal scale,
            @NotNull @Valid ScoreRules rules,@NotBlank @Size(max=500) String reason) {}
    public record PolicyUsage(long blueprintVersions,long assessmentVersions,long scoreRuns,long leaderboardCohorts,long total) {
        public PolicyUsage(long blueprintVersions,long assessmentVersions,long scoreRuns,long leaderboardCohorts){this(blueprintVersions,assessmentVersions,scoreRuns,leaderboardCohorts,blueprintVersions+assessmentVersions+scoreRuns+leaderboardCohorts);}
    }
    public record PolicyResponse(UUID id,String code,int version,String method,BigDecimal scale,ScoreRules rules,String status,boolean deletable,PolicyUsage usage) {
        public PolicyResponse(UUID id,String code,int version,String method,BigDecimal scale,ScoreRules rules,String status){this(id,code,version,method,scale,rules,status,false,null);}
    }
    public record PolicyDeleteRequest(String reason) {}
    public record BlueprintRequest(@NotNull UUID examTypeId,@NotBlank @Pattern(regexp="[A-Z][A-Z0-9_-]{1,59}") String code,
            @NotBlank @Size(max=180) String title,@NotBlank @Size(max=500) String reason) {}
    public record DifficultyAllocation(@NotBlank @Pattern(regexp="EASY|MEDIUM|HARD") String difficulty,@Min(1) @Max(500) int count) {}
    public record SectionRequest(@NotNull UUID subtestId,@Min(1) @Max(500) int questionCount,UUID topicId,@Min(1900) @Max(2200) Integer sourceYear,
            @Size(max=20) List<@NotNull UUID> questionSetIds,@Size(max=3) List<@NotNull @Valid DifficultyAllocation> difficultyQuotas,
            @Pattern(regexp="UNSEEN_TODAY|NEVER_SEEN|RECYCLE_OLDEST") String repeatPolicy) {
        public SectionRequest{questionSetIds=questionSetIds==null?List.of():List.copyOf(questionSetIds);difficultyQuotas=difficultyQuotas==null?List.of():List.copyOf(difficultyQuotas);}
    }
    public record BlueprintVersionRequest(@Min(60) @Max(86400) int durationSeconds,@NotNull UUID scoringPolicyId,
            @NotEmpty @Size(max=30) List<@NotNull @Valid SectionRequest> sections,@NotBlank @Size(max=500) String reason) {}
    public record PublishRequest(UUID expectedActiveVersionId,@NotBlank @Size(max=500) String reason) {}
    public record BlueprintStatusRequest(@NotBlank @Pattern(regexp="ACTIVE|ARCHIVED") String status,@NotBlank @Size(max=500) String reason,
            @NotNull @Min(0) Long expectedRevision) {}
    public record BlueprintMetadataRequest(@Min(1) Integer packageNumber,@Min(2000) @Max(2200) Integer editionYear,
            @Size(max=500) String description,@NotNull @Min(0) Long expectedRevision,@NotBlank @Size(max=500) String reason) {}
    public record BlueprintResponse(UUID id,UUID examTypeId,String code,String title,String status,UUID activeVersionId,long revision,
            Integer packageNumber,Integer editionYear,String description) {
        public BlueprintResponse(UUID id,UUID examTypeId,String code,String title,String status,UUID activeVersionId,long revision){
            this(id,examTypeId,code,title,status,activeVersionId,revision,null,null,null);
        }
    }
    public record SourceMetadata(UUID id,String code,String title,int sourceYear,String status,String usageScope) {}
    public record BlueprintSection(UUID id,int position,UUID subtestId,String subtestName,int questionCount,UUID topicId,Integer sourceYear,long available,
            List<UUID> questionSetIds,List<DifficultyAllocation> difficultyQuotas,String repeatPolicy,List<SourceMetadata> sources) {}
    public record BlueprintVersion(UUID id,int version,String status,int durationSeconds,UUID scoringPolicyId,List<BlueprintSection> sections,boolean ready,PolicyResponse scoringPolicy) {}
    public record BlueprintDetail(BlueprintResponse blueprint,List<BlueprintVersion> versions) {}
    public record PreviewRequest(@Min(60) @Max(86400) int durationSeconds,@NotNull UUID scoringPolicyId,
            @NotEmpty @Size(max=30) List<@NotNull @Valid SectionRequest> sections) {}
    public record SectionReadiness(UUID subtestId,String subtestName,int questionCount,long available,long shortage,
            List<String> reasons,List<SourceMetadata> sources,int requestedDifficultyTotal,boolean difficultyQuotasValid,
            List<DifficultyReadiness> difficultyReadiness) {}
    public record DifficultyReadiness(String difficulty,int requested,long available,long shortage) {}
    public record CompositionPreview(UUID blueprintId,int durationSeconds,PolicyResponse scoringPolicy,boolean ready,
            List<String> validationIssues,List<SectionReadiness> sections) {}
    public record BlueprintVisibility(UUID blueprintId,UUID activeVersionId,long revision,boolean visibleInCatalog,
            boolean globalPoolReady,boolean personallyChecked,List<String> reasons,List<SectionReadiness> sections) {}
}
