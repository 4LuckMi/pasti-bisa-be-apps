package com.pasti_bisa.backend.modules.commerce.adapter.in.web;

import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.commerce.application.VoucherAdminService;
import com.pasti_bisa.backend.modules.commerce.application.dto.VoucherDtos.*;
import com.pasti_bisa.backend.shared.web.ApiRequestLoggingFilter;
import com.pasti_bisa.backend.shared.web.PageResponse;

@RestController
@RequestMapping("/api/v1/admin/vouchers")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class VoucherAdminController {
    private final VoucherAdminService service;

    public VoucherAdminController(VoucherAdminService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<VoucherResponse> list(@Valid @ParameterObject @ModelAttribute VoucherQuery query) {
        return service.list(query);
    }

    @GetMapping("/{id}")
    public VoucherResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VoucherResponse create(Authentication auth, @Valid @RequestBody CreateVoucherRequest body, HttpServletRequest request) {
        return service.create(auth.getName(), body, ApiRequestLoggingFilter.requestId(request));
    }

    @PatchMapping("/{id}")
    public VoucherResponse update(Authentication auth, @PathVariable UUID id, @Valid @RequestBody UpdateVoucherRequest body,
            HttpServletRequest request) {
        return service.update(auth.getName(), id, body, ApiRequestLoggingFilter.requestId(request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(Authentication auth, @PathVariable UUID id, HttpServletRequest request) {
        service.archive(auth.getName(), id, ApiRequestLoggingFilter.requestId(request));
    }
}
