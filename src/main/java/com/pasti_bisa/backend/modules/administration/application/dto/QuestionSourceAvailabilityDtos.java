package com.pasti_bisa.backend.modules.administration.application.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class QuestionSourceAvailabilityDtos {
    private QuestionSourceAvailabilityDtos() {}

    /** availableCount: soal yang disetujui. questionCount: jumlah terbanyak dalam satu sesi latihan. */
    public record PracticeSection(UUID subtestId, String code, String name, int availableCount, int questionCount) {}

    public record PracticeSectionRequest(@NotNull UUID subtestId, @NotNull @Min(0) @Max(50) Integer questionCount) {}

    public record QuestionSourceAvailabilitySource(UUID id,String status,long revision,String usageScope,long publishedCount,
            boolean publishedToStudents,boolean practiceConfigured,List<PracticeSection> practiceSections) {}

    public record QuestionSourceAvailability(QuestionSourceAvailabilitySource source,boolean visibleInPracticeCatalog,
            long referencingActiveTryoutCount,List<String> warnings,Instant calculatedAt) {}

    public record QuestionSourceStatusRequest(@NotBlank @Pattern(regexp="ACTIVE|ARCHIVED") String status,
            @NotNull @Min(0) Long expectedRevision,@NotBlank @Size(max=500) String reason) {}

    public record QuestionSourcePublicationRequest(@NotNull Boolean published,
            @Size(min=1,max=100) List<@NotNull @Valid PracticeSectionRequest> practiceSections,
            @NotNull @Min(0) Long expectedRevision,@NotBlank @Size(max=500) String reason) {}

    public record QuestionSourceStatusChange(QuestionSourceAvailabilitySource before,QuestionSourceAvailabilitySource after) {}
}
