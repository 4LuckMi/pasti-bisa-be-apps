package com.pasti_bisa.backend.modules.exam.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;

public final class PracticeCategoryDtos {
    private PracticeCategoryDtos() {}

    /** weight: porsi dari pemetaan admin. available: stok soal berbeda. sources: bank yang subtesnya ikut latihan. */
    public record PracticeStock(String category, String categoryName, UUID examTypeId, String examType, UUID subtestId,
            String subtestName, int weight, int available, int examLimit, List<UUID> sources) {}

    public record LatestScore(UUID attemptId, BigDecimal score, Instant completedAt) {}

    @Schema(description = "Subject names repeat between levels, so group them by examTypeId")
    public record PracticeSubtest(UUID subtestId, String name, UUID examTypeId, String examType, int questionCount,
            int maxQuestionCount) {}

    @Schema(description = "For SEKOLAH a session uses one subtest, so read maxQuestionCount from the chosen subtest")
    public record PracticeCategory(String category, int maxQuestionCount, int secondsPerQuestion, int questionCount,
            List<PracticeSubtest> subtests, LatestScore latestScore) {}

    public record PracticeCategoriesResponse(List<PracticeCategory> items) {}
}
