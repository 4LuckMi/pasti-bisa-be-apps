package com.pasti_bisa.backend.modules.commerce.application.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

public final class VoucherDtos {
    private static final String REPEAT_HELP = "Days until a closed banner returns, 1 to 365. Send null to never repeat.";

    private VoucherDtos() {}

    public record VoucherQuery(@Min(0) Integer offset, @Min(1) @Max(100) Integer limit, Boolean includeArchived) {}

    // repeatAfterDays stays a JsonNode so an explicit null (never repeat) differs from a missing field.
    public record CreateVoucherRequest(@NotBlank @Size(max = 40) String code, @NotNull UUID planId,
        @Positive long discountMinor, @NotNull Instant startsAt, @NotNull Instant endsAt,
        @Positive int totalQuota, @Positive int perAccountLimit, @NotNull Boolean active,
        Boolean showToStudents, Boolean showBanner, Boolean showPopup,
        @Schema(type = "integer", implementation = Integer.class, nullable = true, defaultValue = "3", description = REPEAT_HELP)
        JsonNode repeatAfterDays,
        @NotBlank @Size(max = 500) String reason) {}

    public record UpdateVoucherRequest(UUID planId, @Positive Long discountMinor, Instant startsAt, Instant endsAt,
        @Positive Integer totalQuota, @Positive Integer perAccountLimit, Boolean active,
        Boolean showToStudents, Boolean showBanner, Boolean showPopup,
        @Schema(type = "integer", implementation = Integer.class, nullable = true, description = REPEAT_HELP)
        JsonNode repeatAfterDays,
        @NotBlank @Size(max = 500) String reason) {}

    public record VoucherDisplay(boolean showToStudents, boolean showBanner, boolean showPopup, Integer repeatAfterDays) {
        public static final VoucherDisplay DEFAULT = new VoucherDisplay(false, true, true, 3);
    }

    public record VoucherRules(UUID planId, long discountMinor, Instant startsAt, Instant endsAt,
        int totalQuota, int perAccountLimit, boolean active, VoucherDisplay display) {}

    public record VoucherResponse(UUID id, String code, UUID planId, long discountMinor, Instant startsAt, Instant endsAt,
        int totalQuota, int perAccountLimit, boolean active, Instant archivedAt,
        long reserved, long used, long available,
        boolean showToStudents, boolean showBanner, boolean showPopup, Integer repeatAfterDays) {
        public VoucherRules rules() {
            return new VoucherRules(planId, discountMinor, startsAt, endsAt, totalQuota, perAccountLimit, active,
                new VoucherDisplay(showToStudents, showBanner, showPopup, repeatAfterDays));
        }
    }

    public record OfferPlan(UUID id, String name, int months, long amountMinor, String currency) {}

    public record VoucherOffer(String code, long discountMinor, Instant endsAt, boolean showBanner, boolean showPopup,
        Integer repeatAfterDays, OfferPlan plan) {}

    public record VoucherOffersResponse(List<VoucherOffer> items) {}
}
