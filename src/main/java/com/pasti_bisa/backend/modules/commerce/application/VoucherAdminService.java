package com.pasti_bisa.backend.modules.commerce.application;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.administration.application.AdministrationRepository;
import com.pasti_bisa.backend.modules.commerce.application.dto.VoucherDtos.*;
import com.pasti_bisa.backend.modules.commerce.domain.VoucherCode;
import com.pasti_bisa.backend.shared.web.BusinessException;
import com.pasti_bisa.backend.shared.web.PageResponse;
import tools.jackson.databind.JsonNode;

@Service
public class VoucherAdminService {
    private final VoucherRepository vouchers;
    private final AdministrationRepository administration;
    private final Clock clock;

    public VoucherAdminService(VoucherRepository vouchers, AdministrationRepository administration, Clock clock) {
        this.vouchers = vouchers;
        this.administration = administration;
        this.clock = clock;
    }

    public PageResponse<VoucherResponse> list(VoucherQuery query) {
        return vouchers.list(query);
    }

    public VoucherResponse get(UUID id) {
        return vouchers.find(id);
    }

    @Transactional
    public VoucherResponse create(String email, CreateVoucherRequest request, String requestId) {
        UUID actor = administration.requireAdmin(email);
        var rules = new VoucherRules(request.planId(), request.discountMinor(), request.startsAt(), request.endsAt(),
            request.totalQuota(), request.perAccountLimit(), request.active(),
            display(VoucherDisplay.DEFAULT, request.showToStudents(), request.showBanner(), request.showPopup(),
                request.repeatAfterDays()));
        validate(rules);
        var result = vouchers.create(VoucherCode.normalize(request.code()), rules);
        administration.recordAudit(actor, "VOUCHER_CREATED", "VOUCHER", result.id(), request.reason(), requestId, null, result);
        return result;
    }

    @Transactional
    public VoucherResponse update(String email, UUID id, UpdateVoucherRequest request, String requestId) {
        UUID actor = administration.requireAdmin(email);
        vouchers.lock(id);
        var before = vouchers.find(id);
        if (before.archivedAt() != null) {
            throw new BusinessException(409, "VOUCHER_ARCHIVED", "Archived vouchers cannot be updated");
        }
        var previous = before.rules();
        var rules = new VoucherRules(orExisting(request.planId(), previous.planId()),
            orExisting(request.discountMinor(), previous.discountMinor()), orExisting(request.startsAt(), previous.startsAt()),
            orExisting(request.endsAt(), previous.endsAt()), orExisting(request.totalQuota(), previous.totalQuota()),
            orExisting(request.perAccountLimit(), previous.perAccountLimit()), orExisting(request.active(), previous.active()),
            display(previous.display(), request.showToStudents(), request.showBanner(), request.showPopup(),
                request.repeatAfterDays()));
        validate(rules);
        var result = vouchers.update(id, rules);
        administration.recordAudit(actor, "VOUCHER_UPDATED", "VOUCHER", id, request.reason(), requestId, before, result);
        return result;
    }

    @Transactional
    public void archive(String email, UUID id, String requestId) {
        UUID actor = administration.requireAdmin(email);
        vouchers.lock(id);
        var before = vouchers.find(id);
        if (before.archivedAt() == null) {
            var result = vouchers.archive(id, clock.instant());
            administration.recordAudit(actor, "VOUCHER_ARCHIVED", "VOUCHER", id, "Archive voucher", requestId, before, result);
        }
    }

    private void validate(VoucherRules rules) {
        if (!rules.endsAt().isAfter(rules.startsAt())) {
            throw new BusinessException(422, "INVALID_VOUCHER_PERIOD", "Voucher end must be after its start");
        }
        if (rules.perAccountLimit() > rules.totalQuota()) {
            throw new BusinessException(422, "INVALID_VOUCHER_QUOTA", "Per-account limit cannot exceed total quota");
        }
        var display = rules.display();
        if (display.showToStudents() && !display.showBanner() && !display.showPopup()) {
            throw new BusinessException(422, "INVALID_VOUCHER_DISPLAY", "Voucher shown to students needs a banner or a popup");
        }
        vouchers.validatePlan(rules.planId(), rules.discountMinor());
    }

    private static VoucherDisplay display(VoucherDisplay previous, Boolean show, Boolean banner, Boolean popup, JsonNode repeat) {
        return new VoucherDisplay(orExisting(show, previous.showToStudents()), orExisting(banner, previous.showBanner()),
            orExisting(popup, previous.showPopup()), repeat == null ? previous.repeatAfterDays() : repeatAfterDays(repeat));
    }

    private static Integer repeatAfterDays(JsonNode value) {
        if (value.isNull()) {
            return null;
        }
        if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 1 || value.intValue() > 365) {
            throw new BusinessException(400, "VALIDATION_FAILED", "Request validation failed",
                Map.of("repeatAfterDays", "must be null or an integer between 1 and 365"));
        }
        return value.intValue();
    }

    private static <T> T orExisting(T value, T previous) {
        return value == null ? previous : value;
    }
}
