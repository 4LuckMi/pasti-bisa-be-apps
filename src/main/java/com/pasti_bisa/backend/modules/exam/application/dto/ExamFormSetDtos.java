package com.pasti_bisa.backend.modules.exam.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ExamFormSetDtos {
    private ExamFormSetDtos() {}

    public record GenerateFormSetRequest(
            @NotBlank @Pattern(regexp = "FIXED_FORM|BALANCED_VARIANTS") String deliveryMode,
            @Min(1) @Max(20) int variantCount,
            @NotBlank @Size(max = 120) String generationSeed,
            @NotBlank @Size(max = 500) String reason) {}

    public record FormItem(int position, UUID sectionId, UUID questionId, UUID questionVersionId,
            String difficulty, String answerType) {}

    public record GeneratedForm(UUID id, int variantNumber, String label, String status,
            String compositionSignature, List<FormItem> items) {}

    public record FormSetResponse(UUID id, UUID blueprintId, UUID blueprintVersionId,
            String deliveryMode, int variantCount, String compositionSignature,
            String generationSeed, String status, UUID createdBy, Instant createdAt,
            Instant publishedAt, List<GeneratedForm> forms) {}
}

