package com.pasti_bisa.backend.modules.exam.adapter.in.web;

import java.util.List;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.exam.application.EngagementService;
import com.pasti_bisa.backend.modules.exam.application.dto.EngagementDtos.*;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('CUSTOMER')")
public class EngagementController {
    private final EngagementService service;
    public EngagementController(EngagementService service){this.service=service;}
    @GetMapping("/users/current/points") public PointsAccount points(Authentication authentication){return service.points(authentication.getName());}
    @GetMapping("/quota-products") public List<QuotaProduct> products(){return service.products();}
    @PostMapping("/points/redemptions") public RedemptionResponse redeem(Authentication authentication,
            @RequestHeader("Idempotency-Key") String key,@Valid @RequestBody RedemptionRequest request){return service.redeem(authentication.getName(),request.productCode(),key);}
}
