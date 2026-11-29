package com.pasti_bisa.backend.modules.administration.adapter.in.web;

import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.administration.application.AnalyticsService;
import com.pasti_bisa.backend.modules.administration.application.dto.AnalyticsDtos.*;
import com.pasti_bisa.backend.shared.web.PageResponse;

@RestController @RequestMapping("/api/v1")
public class AnalyticsController {
    private final AnalyticsService service;
    public AnalyticsController(AnalyticsService service){this.service=service;}
    @PostMapping("/visitor-events") @ResponseStatus(HttpStatus.ACCEPTED) @PreAuthorize("permitAll()")
    public VisitorEventAccepted ingest(Authentication authentication,@Valid @RequestBody VisitorEventRequest request){return service.ingest(authentication==null?null:authentication.getName(),request);}
    @GetMapping("/admin/analytics/overview") @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public AnalyticsOverview overview(@Valid @ParameterObject @ModelAttribute AnalyticsQuery query){return service.overview(query);}
    @GetMapping("/admin/visitor-analytics/summary") @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public VisitorSummary summary(@Valid @ParameterObject @ModelAttribute VisitorSummaryQuery query){return service.summary(query);}
    @GetMapping("/admin/visitor-analytics/events") @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public PageResponse<VisitorEventItem> events(@Valid @ParameterObject @ModelAttribute VisitorEventsQuery query){return service.events(query);}
    @GetMapping("/admin/user-analysis") @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public PageResponse<UserAnalysisItem> users(@Valid @ParameterObject @ModelAttribute UserAnalysisQuery query){return service.users(query);}
}
