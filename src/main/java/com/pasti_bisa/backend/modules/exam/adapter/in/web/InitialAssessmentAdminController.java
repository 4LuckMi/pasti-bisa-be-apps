package com.pasti_bisa.backend.modules.exam.adapter.in.web;

import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.exam.application.InitialAssessmentService;
import com.pasti_bisa.backend.modules.exam.application.dto.InitialAssessmentDtos.*;

@RestController
@RequestMapping("/api/v1/admin/initial-assessments")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class InitialAssessmentAdminController {
    private final InitialAssessmentService service;
    public InitialAssessmentAdminController(InitialAssessmentService service){this.service=service;}
    @GetMapping public List<AssessmentVersion> versions(){return service.versions();}
    @GetMapping("/{id}") public AssessmentVersion version(@PathVariable UUID id){return service.version(id);}
}
