package com.pasti_bisa.backend.modules.exam.adapter.in.web;

import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.exam.application.LeaderboardEventService;
import com.pasti_bisa.backend.modules.exam.application.dto.LeaderboardEventDtos.*;

@RestController
@RequestMapping("/api/v1/admin/leaderboards")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class AdminLeaderboardEventController {
    private final LeaderboardEventService service;
    public AdminLeaderboardEventController(LeaderboardEventService service){this.service=service;}
    @PostMapping public RankingBuild create(@Valid @RequestBody CreateEventRequest body){return service.create(body);}
    @PostMapping("/weekly-challenges") public RankingBuild createWeekly(@Valid @RequestBody CreateWeeklyChallengeRequest body){return service.createWeekly(body);}
    @PostMapping("/{cohortId}/open") public RankingBuild open(@PathVariable UUID cohortId){return service.open(cohortId);}
    @PostMapping("/{cohortId}/close") public RankingBuild close(@PathVariable UUID cohortId){return service.close(cohortId);}
    @PostMapping("/{cohortId}/recalculate") public RankingBuild recalculate(@PathVariable UUID cohortId){return service.recalculate(cohortId);}
    @PostMapping("/{cohortId}/publish") public RankingBuild publish(@PathVariable UUID cohortId){return service.publish(cohortId);}
    @PostMapping("/{cohortId}/participants/{userId}/approve") public RankingBuild approve(Authentication a,@PathVariable UUID cohortId,@PathVariable UUID userId,@Valid @RequestBody AdminDecision body){return service.decide(a.getName(),cohortId,userId,false,body.reason());}
    @PostMapping("/{cohortId}/participants/{userId}/disqualify") public RankingBuild disqualify(Authentication a,@PathVariable UUID cohortId,@PathVariable UUID userId,@Valid @RequestBody AdminDecision body){return service.decide(a.getName(),cohortId,userId,true,body.reason());}
}
