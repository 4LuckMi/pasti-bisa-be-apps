package com.pasti_bisa.backend.modules.administration.adapter.in.web;

import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.administration.application.PracticeLimitService;
import com.pasti_bisa.backend.modules.administration.application.dto.PracticeLimitDtos.*;
import com.pasti_bisa.backend.shared.web.ApiRequestLoggingFilter;

@RestController
@RequestMapping("/api/v1/admin/practice-limits")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class PracticeLimitController {
    private final PracticeLimitService service;

    public PracticeLimitController(PracticeLimitService service) {
        this.service = service;
    }

    @GetMapping
    public PracticeLimitsResponse list() {
        return service.list();
    }

    @PutMapping("/{examTypeId}")
    public PracticeLimit update(Authentication auth, @PathVariable UUID examTypeId,
            @Valid @RequestBody PracticeLimitRequest body, HttpServletRequest request) {
        return service.update(auth.getName(), examTypeId, body, ApiRequestLoggingFilter.requestId(request));
    }
}
