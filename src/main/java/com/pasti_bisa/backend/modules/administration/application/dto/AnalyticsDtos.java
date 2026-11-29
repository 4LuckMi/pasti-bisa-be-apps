package com.pasti_bisa.backend.modules.administration.application.dto;

import java.time.*;
import java.util.*;
import jakarta.validation.constraints.*;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}
    public record Money(String currency,long amountMinor,int currencyExponent) {}
    public record AnalyticsQuery(@NotNull Instant from,@NotNull Instant to,
        @Pattern(regexp="DAY|WEEK") String granularity,@Size(max=80) String timezone) {
        public AnalyticsQuery { granularity=granularity==null?"DAY":granularity;timezone=timezone==null?"Asia/Jakarta":timezone; }
    }
    public record AnalyticsPeriod(String period,long registrations,long ordersCreated,long ordersPaid,List<Money> revenue) {}
    public record AnalyticsFunnel(long registeredUsers,long ordersCreated,long ordersPaid) {}
    public record AmountDistribution(String currency,long amountMinor,int currencyExponent,long paidOrders) {}
    public record AnalyticsOverview(Instant generatedAt,Instant from,Instant to,String timezone,List<AnalyticsPeriod> series,
        AnalyticsFunnel funnel,List<AmountDistribution> amountDistribution) {}

    public record VisitorEventRequest(@NotNull UUID clientEventId,@NotBlank @Size(max=128) String visitorId,
        @NotBlank @Pattern(regexp="[A-Za-z0-9._:-]{1,80}") String source,
        @NotBlank @Pattern(regexp="ACCESS|REGISTRATION|CHECKOUT|EXAM_SESSION") String type,
        @Size(max=500) String path,UUID orderId,Instant occurredAt) {}
    public record VisitorEventAccepted(UUID id,boolean replayed,Instant occurredAt) {}
    public record VisitorSummaryQuery(@NotNull Instant from,@NotNull Instant to,@Size(max=80) String timezone,
        @Pattern(regexp="[A-Za-z0-9._:-]{1,80}") String source) {
        public VisitorSummaryQuery { timezone=timezone==null?"Asia/Jakarta":timezone; }
    }
    public record VisitorTotals(long accessEvents,long uniqueVisitors,long registrations,long checkouts,long paidOrders,
        long examSessions,long uniqueExamParticipants) {}
    public record VisitorSource(String source,long accessEvents,long uniqueVisitors,long registrations,long checkouts,
        long paidOrders,long examSessions,long uniqueExamParticipants) {}
    public record VisitorSummary(Instant generatedAt,Instant from,Instant to,String timezone,VisitorTotals totals,
        List<Money> revenue,List<VisitorSource> sources) {}
    public record VisitorEventsQuery(@Size(max=180) String search,@Pattern(regexp="[A-Za-z0-9._:-]{1,80}") String source,
        @Pattern(regexp="ACCESS|REGISTRATION|CHECKOUT|EXAM_SESSION") String type,@NotNull Instant from,@NotNull Instant to,
        @Min(0) Integer offset,@Min(1) @Max(100) Integer limit) {
        public VisitorEventsQuery { offset=offset==null?0:offset;limit=limit==null?20:limit; }
    }
    public record VisitorEventItem(UUID id,String visitorId,Instant occurredAt,String source,String type,String path) {}
    public record UserAnalysisQuery(@Size(max=180) String search,@Size(max=32) String status,
        @Pattern(regexp="CUSTOMER|QUESTION_STAFF|PLATFORM_ADMIN") String role,@Size(max=32) String subscriptionStatus,
        Instant from,Instant to,@Min(0) Integer offset,@Min(1) @Max(100) Integer limit) {
        public UserAnalysisQuery { offset=offset==null?0:offset;limit=limit==null?20:limit; }
    }
    public record ActiveSubscription(String status,String planCode,String planName,Instant startsAt,Instant endsAt) {}
    public record LearningSummary(long totalAttempts,long completedAttempts,java.math.BigDecimal averageScore,long attemptsLastSevenDays) {}
    public record LastActivity(Instant occurredAt,String type,String title) {}
    public record OrderCurrencySummary(String currency,long totalMinor,long totalOrders,long paidOrders,long pendingOrders,int currencyExponent) {}
    public record UserAnalysisItem(UUID id,String email,String displayName,String userType,String status,List<String> roles,
        Instant emailVerifiedAt,Instant createdAt,Instant updatedAt,ActiveSubscription activeSubscription,
        LearningSummary learning,LastActivity lastActivity,List<OrderCurrencySummary> orders) {}
}
