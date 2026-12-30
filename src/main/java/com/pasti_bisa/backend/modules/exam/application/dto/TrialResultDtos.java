package com.pasti_bisa.backend.modules.exam.application.dto;

import java.time.Instant;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class TrialResultDtos {
    private TrialResultDtos() {}

    public record TrialItem(@NotBlank @Size(max = 80) String topic, @NotNull Boolean correct) {}

    public record TrialResult(@NotNull @Pattern(regexp = "UTBK|CPNS|KEDINASAN|SEKOLAH") String category,
            @NotNull Instant completedAt, @NotNull @Size(min = 5, max = 5) List<@NotNull @Valid TrialItem> items) {}
}
