package com.pasti_bisa.backend.modules.exam.adapter.in.web;

import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.exam.application.LeaderboardEventService;
import com.pasti_bisa.backend.modules.exam.application.dto.LeaderboardEventDtos.*;

@RestController
@RequestMapping("/api/v1/leaderboards/cohorts/{cohortId}")
@PreAuthorize("hasRole('CUSTOMER')")
public class LeaderboardEventController {
    private final LeaderboardEventService service;
    public LeaderboardEventController(LeaderboardEventService service){this.service=service;}
    @PostMapping("/registrations") public Registration register(Authentication a,@PathVariable UUID cohortId){return service.register(a.getName(),cohortId);}
    @GetMapping("/registration") public Registration registration(Authentication a,@PathVariable UUID cohortId){return service.registration(a.getName(),cohortId);}
    @PostMapping("/attempts") public EventAttempt start(Authentication a,@PathVariable UUID cohortId,@RequestHeader("Idempotency-Key") String key){return service.start(a.getName(),cohortId,key);}
}
