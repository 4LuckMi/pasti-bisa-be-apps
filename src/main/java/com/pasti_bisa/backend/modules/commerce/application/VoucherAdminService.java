package com.pasti_bisa.backend.modules.commerce.application;

import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.administration.application.AdministrationRepository;
import com.pasti_bisa.backend.modules.commerce.application.dto.VoucherDtos.*;
import com.pasti_bisa.backend.modules.commerce.domain.VoucherCode;
import com.pasti_bisa.backend.shared.web.BusinessException;
import com.pasti_bisa.backend.shared.web.PageResponse;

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
            request.totalQuota(), request.perAccountLimit(), request.active());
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
            orExisting(request.perAccountLimit(), previous.perAccountLimit()), orExisting(request.active(), previous.active()));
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
        vouchers.validatePlan(rules.planId(), rules.discountMinor());
    }

    private static <T> T orExisting(T value, T previous) {
        return value == null ? previous : value;
    }
}
