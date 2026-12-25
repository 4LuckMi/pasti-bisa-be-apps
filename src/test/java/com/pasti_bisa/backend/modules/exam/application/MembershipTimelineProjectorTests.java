package com.pasti_bisa.backend.modules.exam.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import com.pasti_bisa.backend.modules.exam.application.MembershipTimelineProjector.Grant;
import com.pasti_bisa.backend.modules.exam.application.dto.StudentExperienceDtos.Benefits;
import com.pasti_bisa.backend.modules.exam.application.dto.StudentExperienceDtos.MembershipPlan;
import static org.assertj.core.api.Assertions.*;

class MembershipTimelineProjectorTests {
    private static MembershipPlan plan(String code,int months){
        return new MembershipPlan(UUID.nameUUIDFromBytes(code.getBytes()),code,"Plan "+code,months,39000,"IDR");
    }
    private static Grant grant(String code,Instant start,Instant end,boolean full){
        return new Grant(UUID.nameUUIDFromBytes((code+start).getBytes()),start,end,plan(code,1),new Benefits(full),5);
    }

    @Test void returnsFreeWithoutAnActiveGrant(){
        Instant now=Instant.parse("2030-01-01T00:00:00Z");
        var membership=MembershipTimelineProjector.project(now,List.of(
            grant("FUTURE",now.plusSeconds(60),now.plusSeconds(120),true)),1);
        assertThat(membership.tier()).isEqualTo("FREE");
        assertThat(membership.accessEndsAt()).isNull();
        assertThat(membership.scheduledRenewals()).isEmpty();
        assertThat(membership.dailyTryoutLimit()).isEqualTo(1);
    }

    @Test void extendsOnlyAcrossTheContinuousFutureChainAndKeepsCurrentBenefits(){
        Instant now=Instant.parse("2030-01-01T00:00:00Z");
        Instant currentEnd=Instant.parse("2030-02-01T00:00:00Z");
        Instant firstEnd=Instant.parse("2030-05-01T00:00:00Z");
        Instant secondEnd=Instant.parse("2030-06-01T00:00:00Z");
        var membership=MembershipTimelineProjector.project(now,List.of(
            grant("SECOND",firstEnd,secondEnd,true),
            grant("GAPPED",secondEnd.plusSeconds(1),Instant.parse("2030-07-01T00:00:01Z"),true),
            grant("CURRENT",now.minusSeconds(60),currentEnd,false),
            grant("FIRST",currentEnd,firstEnd,true)),1);

        assertThat(membership.plan().code()).isEqualTo("CURRENT");
        assertThat(membership.endsAt()).isEqualTo(currentEnd);
        assertThat(membership.accessEndsAt()).isEqualTo(secondEnd);
        assertThat(membership.benefits().fullLeaderboard()).isFalse();
        assertThat(membership.scheduledRenewals()).extracting(item->item.plan().code()).containsExactly("FIRST","SECOND");
    }

    @Test void promotesTheRenewalAtTheExactBoundary(){
        Instant boundary=Instant.parse("2030-02-01T00:00:00Z");
        Instant finalEnd=Instant.parse("2030-05-01T00:00:00Z");
        var grants=List.of(
            grant("CURRENT",Instant.parse("2030-01-01T00:00:00Z"),boundary,false),
            grant("RENEWAL",boundary,finalEnd,true));

        var before=MembershipTimelineProjector.project(boundary.minusSeconds(1),grants,1);
        assertThat(before.plan().code()).isEqualTo("CURRENT");
        assertThat(before.accessEndsAt()).isEqualTo(finalEnd);
        assertThat(before.scheduledRenewals()).hasSize(1);

        var atBoundary=MembershipTimelineProjector.project(boundary,grants,1);
        assertThat(atBoundary.plan().code()).isEqualTo("RENEWAL");
        assertThat(atBoundary.accessEndsAt()).isEqualTo(finalEnd);
        assertThat(atBoundary.scheduledRenewals()).isEmpty();
    }
}
