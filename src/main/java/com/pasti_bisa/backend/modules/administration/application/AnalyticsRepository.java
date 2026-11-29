package com.pasti_bisa.backend.modules.administration.application;

import java.time.*;
import java.util.*;
import com.pasti_bisa.backend.modules.administration.application.dto.AnalyticsDtos.*;
import com.pasti_bisa.backend.shared.web.PageResponse;

public interface AnalyticsRepository {
    AnalyticsOverview overview(AnalyticsQuery query,Instant generatedAt);
    VisitorEventAccepted ingest(String email,VisitorEventRequest request,String visitorHash,Instant now);
    VisitorSummary summary(VisitorSummaryQuery query,Instant generatedAt);
    PageResponse<VisitorEventItem> events(VisitorEventsQuery query);
    PageResponse<UserAnalysisItem> users(UserAnalysisQuery query);
}
