package com.pasti_bisa.backend.modules.exam.adapter.in.web;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.pasti_bisa.backend.modules.exam.application.TrialResultService;
import com.pasti_bisa.backend.modules.exam.application.dto.TrialResultDtos.TrialResult;

@RestController
@RequestMapping("/api/v1/users/current/trial-result")
@PreAuthorize("hasRole('CUSTOMER')")
public class TrialResultController {
    private final TrialResultService service;

    public TrialResultController(TrialResultService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<TrialResult> get(Authentication auth) {
        return service.get(auth.getName()).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping
    public TrialResult save(Authentication auth, @Valid @RequestBody TrialResult request) {
        return service.save(auth.getName(), request);
    }
}
