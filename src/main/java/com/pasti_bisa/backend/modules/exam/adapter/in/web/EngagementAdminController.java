package com.pasti_bisa.backend.modules.exam.adapter.in.web;

import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.exam.application.EngagementService;
import com.pasti_bisa.backend.modules.exam.application.dto.EngagementDtos.*;

@RestController
@RequestMapping("/api/v1/admin/engagement")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class EngagementAdminController {
    private final EngagementService service;
    public EngagementAdminController(EngagementService service){this.service=service;}
    @GetMapping("/goals") public List<GoalConfiguration> goals(){return service.goals();}
    @PostMapping("/goals") public GoalConfiguration configureGoal(@Valid @RequestBody GoalConfigurationRequest request){return service.configureGoal(request);}
    @PostMapping("/leaderboards/{cohortId}/snapshots") public SnapshotResponse snapshot(@PathVariable UUID cohortId){return service.snapshot(cohortId);}
    @PostMapping("/points/adjustments") public PointsAccount adjust(@RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody PointsAdjustmentRequest request){return service.adjust(request,key);}
}
