package com.pasti_bisa.backend.modules.exam.adapter.in.web;

import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.exam.application.LeaderboardEventService;
import com.pasti_bisa.backend.modules.exam.application.dto.LeaderboardEventDtos.*;
import com.pasti_bisa.backend.shared.web.ApiRequestLoggingFilter;

@RestController
@RequestMapping("/api/v1/admin/leaderboards")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class AdminLeaderboardEventController {
    private final LeaderboardEventService service;

    public AdminLeaderboardEventController(LeaderboardEventService service) {
        this.service = service;
    }

    @PostMapping
    public RankingBuild create(Authentication auth, @Valid @RequestBody CreateEventRequest body, HttpServletRequest request) {
        return service.create(auth.getName(), body, ApiRequestLoggingFilter.requestId(request));
    }

    @PostMapping("/weekly-challenges")
    public RankingBuild createWeekly(Authentication auth, @Valid @RequestBody CreateWeeklyChallengeRequest body,
            HttpServletRequest request) {
        return service.createWeekly(auth.getName(), body, ApiRequestLoggingFilter.requestId(request));
    }

    @PostMapping("/{cohortId}/open")
    public RankingBuild open(Authentication auth, @PathVariable UUID cohortId, HttpServletRequest request) {
        return service.open(auth.getName(), cohortId, ApiRequestLoggingFilter.requestId(request));
    }

    @PostMapping("/{cohortId}/close")
    public RankingBuild close(Authentication auth, @PathVariable UUID cohortId, HttpServletRequest request) {
        return service.close(auth.getName(), cohortId, ApiRequestLoggingFilter.requestId(request));
    }

    @PostMapping("/{cohortId}/recalculate")
    public RankingBuild recalculate(Authentication auth, @PathVariable UUID cohortId, HttpServletRequest request) {
        return service.recalculate(auth.getName(), cohortId, ApiRequestLoggingFilter.requestId(request));
    }

    @PostMapping("/{cohortId}/publish")
    public RankingBuild publish(Authentication auth, @PathVariable UUID cohortId, HttpServletRequest request) {
        return service.publish(auth.getName(), cohortId, ApiRequestLoggingFilter.requestId(request));
    }

    @PostMapping("/{cohortId}/participants/{userId}/approve")
    public RankingBuild approve(Authentication auth, @PathVariable UUID cohortId, @PathVariable UUID userId,
            @Valid @RequestBody AdminDecision body, HttpServletRequest request) {
        return service.decide(auth.getName(), cohortId, userId, false, body.reason(), ApiRequestLoggingFilter.requestId(request));
    }

    @PostMapping("/{cohortId}/participants/{userId}/disqualify")
    public RankingBuild disqualify(Authentication auth, @PathVariable UUID cohortId, @PathVariable UUID userId,
            @Valid @RequestBody AdminDecision body, HttpServletRequest request) {
        return service.decide(auth.getName(), cohortId, userId, true, body.reason(), ApiRequestLoggingFilter.requestId(request));
    }
}
