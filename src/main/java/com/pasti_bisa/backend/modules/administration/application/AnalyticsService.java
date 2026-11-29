package com.pasti_bisa.backend.modules.administration.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.administration.application.dto.AnalyticsDtos.*;
import com.pasti_bisa.backend.shared.web.*;

@Service @Transactional(readOnly=true)
public class AnalyticsService {
    private final AnalyticsRepository repository;private final Clock clock;private final String salt;
    public AnalyticsService(AnalyticsRepository repository,Clock clock,@Value("${pastisiap.analytics.visitor-salt:local-development-only-change-me}") String salt){this.repository=repository;this.clock=clock;this.salt=salt;}
    public AnalyticsOverview overview(AnalyticsQuery query){range(query.from(),query.to(),query.timezone());return repository.overview(query,clock.instant());}
    @Transactional public VisitorEventAccepted ingest(String email,VisitorEventRequest request){
        Instant now=clock.instant(),occurred=request.occurredAt()==null?now:request.occurredAt();
        if(occurred.isAfter(now.plus(Duration.ofMinutes(5)))||occurred.isBefore(now.minus(Duration.ofDays(7))))throw new BusinessException(400,"INVALID_EVENT_TIME","Visitor event time must be within the accepted ingestion window");
        var normalized=new VisitorEventRequest(request.clientEventId(),request.visitorId(),request.source().toLowerCase(java.util.Locale.ROOT),request.type(),request.path(),request.orderId(),occurred);
        return repository.ingest(email,normalized,hash(request.visitorId()),now);
    }
    public VisitorSummary summary(VisitorSummaryQuery query){range(query.from(),query.to(),query.timezone());return repository.summary(query,clock.instant());}
    public PageResponse<VisitorEventItem> events(VisitorEventsQuery query){range(query.from(),query.to(),"UTC");return repository.events(query);}
    public PageResponse<UserAnalysisItem> users(UserAnalysisQuery query){if(query.from()!=null&&query.to()!=null)range(query.from(),query.to(),"UTC");return repository.users(query);}
    private void range(Instant from,Instant to,String timezone){
        if(!to.isAfter(from))throw new BusinessException(400,"INVALID_PERIOD","to must be after from");
        if(Duration.between(from,to).compareTo(Duration.ofDays(400))>0)throw new BusinessException(400,"PERIOD_TOO_LARGE","Analytics period cannot exceed 400 days");
        try{ZoneId.of(timezone);}catch(Exception e){throw new BusinessException(400,"INVALID_TIMEZONE","Use a valid IANA timezone");}
    }
    private String hash(String value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((salt+":"+value).getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
}
