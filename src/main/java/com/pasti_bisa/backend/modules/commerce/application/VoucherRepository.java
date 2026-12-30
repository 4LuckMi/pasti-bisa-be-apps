package com.pasti_bisa.backend.modules.commerce.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.pasti_bisa.backend.modules.commerce.application.dto.VoucherDtos.*;
import com.pasti_bisa.backend.shared.web.PageResponse;

public interface VoucherRepository {
    PageResponse<VoucherResponse> list(VoucherQuery query);
    VoucherResponse find(UUID id);
    void lock(UUID id);
    void validatePlan(UUID planId, long discountMinor);
    VoucherResponse create(String code, VoucherRules rules);
    VoucherResponse update(UUID id, VoucherRules rules);
    VoucherResponse archive(UUID id, Instant now);

    List<VoucherOffer> offers(String email, Instant now);

    long reserve(UUID orderId, String code, UUID planId, long originalAmount, Instant now);
    void use(UUID orderId, Instant now);
    void release(UUID orderId, Instant now);
}
