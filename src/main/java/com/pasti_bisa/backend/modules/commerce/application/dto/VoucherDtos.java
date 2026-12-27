package com.pasti_bisa.backend.modules.commerce.application.dto;

import java.time.Instant;
import java.util.UUID;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class VoucherDtos {
    private VoucherDtos() {}

    public record VoucherQuery(@Min(0) Integer offset, @Min(1) @Max(100) Integer limit, Boolean includeArchived) {}

    public record CreateVoucherRequest(@NotBlank @Size(max = 40) String code, @NotNull UUID planId,
        @Positive long discountMinor, @NotNull Instant startsAt, @NotNull Instant endsAt,
        @Positive int totalQuota, @Positive int perAccountLimit, @NotNull Boolean active,
        @NotBlank @Size(max = 500) String reason) {}

    public record UpdateVoucherRequest(UUID planId, @Positive Long discountMinor, Instant startsAt, Instant endsAt,
        @Positive Integer totalQuota, @Positive Integer perAccountLimit, Boolean active,
        @NotBlank @Size(max = 500) String reason) {}

    public record VoucherRules(UUID planId, long discountMinor, Instant startsAt, Instant endsAt,
        int totalQuota, int perAccountLimit, boolean active) {}

    public record VoucherResponse(UUID id, String code, UUID planId, long discountMinor, Instant startsAt, Instant endsAt,
        int totalQuota, int perAccountLimit, boolean active, Instant archivedAt,
        long reserved, long used, long available) {
        public VoucherRules rules() {
            return new VoucherRules(planId, discountMinor, startsAt, endsAt, totalQuota, perAccountLimit, active);
        }
    }
}
