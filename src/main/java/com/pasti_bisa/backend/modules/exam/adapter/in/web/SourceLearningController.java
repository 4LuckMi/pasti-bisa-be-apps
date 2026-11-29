package com.pasti_bisa.backend.modules.exam.adapter.in.web;

import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.exam.application.ExamService;
import com.pasti_bisa.backend.modules.exam.application.SourceLearningRepository;
import com.pasti_bisa.backend.modules.exam.application.dto.SourceLearningDtos.*;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.SessionResponse;
import com.pasti_bisa.backend.shared.web.PageResponse;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('CUSTOMER')")
public class SourceLearningController {
    private final SourceLearningRepository sources;
    private final ExamService exams;
    public SourceLearningController(SourceLearningRepository sources,ExamService exams) { this.sources=sources;this.exams=exams; }
    @GetMapping("/catalog/question-sets")
    public PageResponse<SourceCard> list(@Valid @ParameterObject @ModelAttribute SourceQuery query) { return sources.sources(query); }
    @GetMapping("/catalog/question-sets/{id}")
    public SourceDetail detail(@PathVariable UUID id,@RequestParam @Pattern(regexp="TRYOUT|PRACTICE") String mode) { return sources.detail(id,mode); }
    @PostMapping("/question-sets/{id}/attempts")
    public SessionResponse start(Authentication auth,@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody StartSourceRequest request) { return exams.startSource(auth.getName(),key,id,request); }
}
