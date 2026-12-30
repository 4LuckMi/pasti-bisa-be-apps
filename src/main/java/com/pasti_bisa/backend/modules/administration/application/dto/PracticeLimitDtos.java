package com.pasti_bisa.backend.modules.administration.application.dto;

import java.util.List;
import java.util.UUID;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class PracticeLimitDtos {
    private PracticeLimitDtos() {}

    public record PracticeLimit(UUID examTypeId, String category, String examType, int maxQuestionCount) {}

    public record PracticeLimitsResponse(List<PracticeLimit> items) {}

    public record PracticeLimitRequest(@NotNull @Min(10) @Max(50) Integer maxQuestionCount,
            @NotBlank @Size(max = 500) String reason) {}
}
