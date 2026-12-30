package com.pasti_bisa.backend.modules.exam.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import jakarta.validation.constraints.*;

public final class InitialAssessmentDtos {
    private InitialAssessmentDtos() {}
    public record AssessmentAdminRequest(UUID examTypeId,@NotBlank @Size(max=180) String title,@Min(300) @Max(86400) int durationSeconds,
            @NotNull UUID scoringPolicyId,@Size(min=12,max=12) List<@NotNull UUID> questionVersionIds,
            @NotBlank @Size(max=500) String reason) {
        public AssessmentAdminRequest(String title,int durationSeconds,UUID scoringPolicyId,List<UUID> questionVersionIds,String reason){
            this(null,title,durationSeconds,scoringPolicyId,questionVersionIds,reason);
        }
    }
    public record AssessmentPublishRequest(@NotNull @Min(0) Long expectedRevision,@NotBlank @Size(max=500) String reason) {}
    public record AssessmentQuestion(UUID questionId,UUID questionVersionId,int position,UUID subtestId,String subtestName) {}
    public record AssessmentVersion(UUID id,UUID trackId,UUID examTypeId,String examTypeCode,int version,String title,int durationSeconds,
            UUID scoringPolicyId,String status,long revision,Instant publishedAt,List<AssessmentQuestion> questions) {}
    public record AssessmentResult(BigDecimal score,List<String> strengths,List<String> improvements) {}
    public record AssessmentSection(UUID subtestId, String name, int questionCount) {}
    /** reasonCode: NO_ACTIVE_VERSION, EXAM_TYPE_REQUIRED, INVALID_QUESTION_COUNT, INVALID_SCORING_POLICY, atau null saat siap. */
    public record AssessmentAvailability(boolean ready, int questionCount, Integer durationSeconds, UUID versionId,
            String reasonCode, List<AssessmentSection> sections) {
        public static AssessmentAvailability unavailable(String reasonCode) {
            return new AssessmentAvailability(false, 0, null, null, reasonCode, List.of());
        }
    }
    /** Asesmen aktif yang cocok dengan kategori target siswa, atau semua yang aktif jika siswa belum punya target. */
    public record AvailableAssessment(UUID examTypeId, String category, String examType, int questionCount,
            int durationSeconds) {}
    public record AssessmentStatus(UUID trackId,UUID examTypeId,String status,UUID attemptId,Instant completedAt,AssessmentResult result,
            AssessmentAvailability availability, List<AvailableAssessment> available) {
        public AssessmentStatus(UUID trackId,UUID examTypeId,String status,UUID attemptId,Instant completedAt,AssessmentResult result){this(trackId,examTypeId,status,attemptId,completedAt,result,null,List.of());}
        public AssessmentStatus withAvailability(AssessmentAvailability value, List<AvailableAssessment> choices) {
            return new AssessmentStatus(trackId, examTypeId, status, attemptId, completedAt, result, value, choices);
        }
    }
    public record AssessmentQuestionQuery(@Size(max=120) String search,UUID examTypeId,UUID subtestId,
            @Min(0) Integer offset,@Min(1) @Max(100) Integer limit) {
        public AssessmentQuestionQuery{search=search==null||search.isBlank()?null:search.trim();offset=offset==null?0:offset;limit=limit==null?20:limit;}
    }
    public record AssessmentQuestionCandidate(UUID questionId,UUID questionVersionId,String code,String stemText,
            UUID examTypeId,String examType,UUID subtestId,String subtest,String difficulty,Integer sourceYear) {}
}
