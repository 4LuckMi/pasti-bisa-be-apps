package com.pasti_bisa.backend.modules.exam.adapter.in.web;

import java.util.List;
import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.exam.application.EngagementService;
import com.pasti_bisa.backend.modules.exam.application.dto.EngagementDtos.*;
import com.pasti_bisa.backend.shared.web.ApiRequestLoggingFilter;

@RestController
@RequestMapping("/api/v1/admin/engagement")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class EngagementAdminController {
    private final EngagementService service;

    public EngagementAdminController(EngagementService service) {
        this.service = service;
    }

    @GetMapping("/goals")
    public List<GoalConfiguration> goals() {
        return service.goals();
    }

    @PostMapping("/goals")
    public GoalConfiguration configureGoal(Authentication auth, @Valid @RequestBody GoalConfigurationRequest body,
            HttpServletRequest request) {
        return service.configureGoal(auth.getName(), body, ApiRequestLoggingFilter.requestId(request));
    }

    @PostMapping("/leaderboards/{cohortId}/snapshots")
    public SnapshotResponse snapshot(Authentication auth, @PathVariable UUID cohortId, HttpServletRequest request) {
        return service.snapshot(auth.getName(), cohortId, ApiRequestLoggingFilter.requestId(request));
    }

    @PostMapping("/points/adjustments")
    public PointsAccount adjust(Authentication auth, @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody PointsAdjustmentRequest body, HttpServletRequest request) {
        return service.adjust(auth.getName(), body, key, ApiRequestLoggingFilter.requestId(request));
    }
}
