package com.pasti_bisa.backend.modules.exam.application.dto;

import java.util.List;
import java.util.UUID;
import jakarta.validation.constraints.*;

public final class SourceLearningDtos {
    private SourceLearningDtos() {}
    public record SourceQuery(@NotNull @Pattern(regexp="TRYOUT|PRACTICE") String mode,
            @Size(max=80) String category, UUID examTypeId, @Min(1900) @Max(2200) Integer sourceYear,
            @Size(max=120) String search, @Min(0) Integer offset, @Min(1) @Max(100) Integer limit) {
        public SourceQuery { offset=offset==null?0:offset; limit=limit==null?12:limit; }
    }
    public record SourceCard(UUID id,String title,int sourceYear,String category,UUID examTypeId,
            String examType,String usageScope,long questionCount) {}
    public record SourceSection(UUID subtestId,String code,String name,int questionCount) {}
    public record SourceDetail(SourceCard source,String mode,int secondsPerQuestion,int maxPracticeQuestionCount,
            List<SourceSection> sections) {}
    public record StartSourceRequest(@NotNull @Pattern(regexp="TRYOUT|PRACTICE") String mode,
            UUID subtestId,@Min(1) @Max(50) Integer questionCount) {}
}
