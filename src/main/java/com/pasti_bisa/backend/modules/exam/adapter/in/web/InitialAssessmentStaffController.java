package com.pasti_bisa.backend.modules.exam.adapter.in.web;

import java.util.List;
import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.exam.application.InitialAssessmentService;
import com.pasti_bisa.backend.modules.exam.application.dto.InitialAssessmentDtos.*;
import com.pasti_bisa.backend.shared.web.ApiRequestLoggingFilter;
import com.pasti_bisa.backend.shared.web.PageResponse;

@RestController
@RequestMapping("/api/v1/staff/initial-assessments")
@PreAuthorize("hasRole('QUESTION_STAFF')")
public class InitialAssessmentStaffController {
    private final InitialAssessmentService service;
    public InitialAssessmentStaffController(InitialAssessmentService service){this.service=service;}
    @GetMapping public List<AssessmentVersion> versions(){return service.versions();}
    @GetMapping("/question-options") public PageResponse<AssessmentQuestionCandidate> candidates(@Valid @ParameterObject @ModelAttribute AssessmentQuestionQuery query){return service.candidates(query);}
    @GetMapping("/{id}") public AssessmentVersion version(@PathVariable UUID id){return service.version(id);}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public AssessmentVersion create(Authentication authentication,@Valid @RequestBody AssessmentAdminRequest body,HttpServletRequest request){
        return service.create(authentication.getName(),body,ApiRequestLoggingFilter.requestId(request));
    }
    @PostMapping("/{id}/publish") public AssessmentVersion publish(Authentication authentication,@PathVariable UUID id,@Valid @RequestBody AssessmentPublishRequest body,HttpServletRequest request){
        return service.publish(authentication.getName(),id,body,ApiRequestLoggingFilter.requestId(request));
    }
}
