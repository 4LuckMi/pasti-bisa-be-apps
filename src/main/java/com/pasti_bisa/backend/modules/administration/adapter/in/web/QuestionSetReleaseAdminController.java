package com.pasti_bisa.backend.modules.administration.adapter.in.web;

import java.util.UUID;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.content.application.QuestionSetReleaseService;
import com.pasti_bisa.backend.modules.content.application.dto.QuestionSetReleaseDtos.*;
import com.pasti_bisa.backend.shared.web.PageResponse;

@RestController
@RequestMapping("/api/v1/admin/question-set-releases")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class QuestionSetReleaseAdminController {
    private final QuestionSetReleaseService service;
    public QuestionSetReleaseAdminController(QuestionSetReleaseService service){this.service=service;}
    @GetMapping public PageResponse<ReleaseSummary> list(@Valid @ParameterObject @ModelAttribute ReleaseQuery query){return service.reviewQueue(query);}
    @GetMapping("/{id}") public ReleaseSummary get(@PathVariable UUID id){return service.get(id);}
    @GetMapping("/{id}/items") public PageResponse<ReleaseItem> items(@PathVariable UUID id,@RequestParam(defaultValue="0") int offset,@RequestParam(defaultValue="20") int limit){return service.items(id,offset,limit);}
    @PostMapping("/{id}/approve") public ReleaseSummary approve(Authentication auth,@PathVariable UUID id,@Valid @RequestBody ReleaseDecisionRequest body){return service.approve(auth.getName(),id,body);}
    @PostMapping("/{id}/reject") public ReleaseSummary reject(Authentication auth,@PathVariable UUID id,@Valid @RequestBody ReleaseDecisionRequest body){return service.reject(auth.getName(),id,body);}
}
