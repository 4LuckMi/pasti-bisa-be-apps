package com.pasti_bisa.backend.modules.exam.adapter.in.web;

import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.exam.application.ExamService;
import com.pasti_bisa.backend.modules.exam.application.InitialAssessmentService;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.*;
import com.pasti_bisa.backend.modules.exam.application.dto.InitialAssessmentDtos.AssessmentStatus;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('CUSTOMER')")
public class InitialAssessmentController {
    private final InitialAssessmentService assessments; private final ExamService exams;
    public InitialAssessmentController(InitialAssessmentService assessments,ExamService exams){this.assessments=assessments;this.exams=exams;}
    @GetMapping("/users/current/initial-assessment") public AssessmentStatus status(Authentication a){return assessments.status(a.getName());}
    @GetMapping("/users/current/initial-assessments/{examTypeId}") public AssessmentStatus status(Authentication a,@PathVariable UUID examTypeId){return assessments.status(a.getName(),examTypeId);}
    @PostMapping("/initial-assessments/attempts") public SessionResponse start(Authentication a,@RequestHeader("Idempotency-Key") String key){return exams.startAssessment(a.getName(),key);}
    @PostMapping("/initial-assessments/{examTypeId}/attempts") public SessionResponse start(Authentication a,@PathVariable UUID examTypeId,@RequestHeader("Idempotency-Key") String key){return exams.startAssessment(a.getName(),key,examTypeId);}
    @GetMapping("/initial-assessments/attempts/{id}") public SessionResponse attempt(Authentication a,@PathVariable UUID id){return exams.getAssessment(a.getName(),id);}
    @PutMapping("/initial-assessments/attempts/{id}/answers/{position}") public AnswerResponse answer(Authentication a,@PathVariable UUID id,@PathVariable int position,@Valid @RequestBody AnswerRequest body){return exams.answerAssessment(a.getName(),id,position,body);}
    @PostMapping("/initial-assessments/attempts/{id}/finalize") public SessionResponse finalize(Authentication a,@PathVariable UUID id){return exams.finalizeAssessment(a.getName(),id);}
    @GetMapping("/initial-assessments/attempts/{id}/result") public ResultResponse result(Authentication a,@PathVariable UUID id){return exams.assessmentResult(a.getName(),id);}
}
