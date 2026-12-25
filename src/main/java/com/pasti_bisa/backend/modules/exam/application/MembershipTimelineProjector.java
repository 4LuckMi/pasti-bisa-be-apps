package com.pasti_bisa.backend.modules.exam.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import com.pasti_bisa.backend.modules.exam.application.dto.StudentExperienceDtos.*;

/** Builds the current membership and its continuous future access chain from eligible grants. */
public final class MembershipTimelineProjector {
    private MembershipTimelineProjector() {}

    public record Grant(UUID id,Instant startsAt,Instant endsAt,MembershipPlan plan,Benefits benefits,int dailyLimit) {}

    private static final Comparator<Grant> CURRENT_ORDER=Comparator
        .<Grant,Boolean>comparing(grant->grant.benefits().fullLeaderboard()).reversed()
        .thenComparing(Grant::endsAt,Comparator.reverseOrder())
        .thenComparing(Grant::id);
    private static final Comparator<Grant> FUTURE_ORDER=Comparator.comparing(Grant::startsAt)
        .thenComparing(Grant::endsAt).thenComparing(Grant::id);

    public static Membership project(Instant now,Collection<Grant> eligibleGrants,int freeDailyLimit){
        var current=eligibleGrants.stream()
            .filter(grant->!grant.startsAt().isAfter(now)&&grant.endsAt().isAfter(now))
            .sorted(CURRENT_ORDER).findFirst();
        if(current.isEmpty())return new Membership("FREE",null,null,null,null,List.of(),new Benefits(false),3,freeDailyLimit);

        var active=current.get();
        Instant accessEndsAt=active.endsAt();
        var scheduled=new ArrayList<ScheduledRenewal>();
        var future=eligibleGrants.stream().filter(grant->grant.startsAt().isAfter(now)).sorted(FUTURE_ORDER).toList();
        for(var grant:future){
            if(grant.startsAt().isAfter(accessEndsAt))break;
            scheduled.add(new ScheduledRenewal(grant.startsAt(),grant.endsAt(),grant.plan()));
            if(grant.endsAt().isAfter(accessEndsAt))accessEndsAt=grant.endsAt();
        }
        return new Membership("PREMIUM",active.startsAt(),active.endsAt(),accessEndsAt,active.plan(),List.copyOf(scheduled),
            active.benefits(),3,active.dailyLimit());
    }
}
