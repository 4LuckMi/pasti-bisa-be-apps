package com.pasti_bisa.backend.modules.content.adapter.in.web;

import java.util.UUID;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.content.application.QuestionSetReleaseService;
import com.pasti_bisa.backend.modules.content.application.dto.QuestionSetReleaseDtos.*;
import com.pasti_bisa.backend.shared.web.PageResponse;

@RestController
@RequestMapping("/api/v1/staff/question-sets/{questionSetId}/releases")
@PreAuthorize("hasRole('QUESTION_STAFF')")
public class QuestionSetReleaseController {
    private final QuestionSetReleaseService service;
    public QuestionSetReleaseController(QuestionSetReleaseService service){this.service=service;}
    @PostMapping("/preview") public ReleasePreview preview(@PathVariable UUID questionSetId,@Valid @RequestBody ReleaseSelectionRequest body){return service.preview(questionSetId,body);}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public ReleaseSummary create(Authentication auth,@PathVariable UUID questionSetId,@Valid @RequestBody CreateReleaseRequest body){return service.create(auth.getName(),questionSetId,body);}
    @GetMapping public PageResponse<ReleaseSummary> list(@PathVariable UUID questionSetId,@Valid @ParameterObject @ModelAttribute ReleaseQuery query){return service.sourceReleases(questionSetId,query);}
    @GetMapping("/{releaseId}") public ReleaseSummary get(@PathVariable UUID questionSetId,@PathVariable UUID releaseId){
        var result=service.get(releaseId);if(!result.questionSetId().equals(questionSetId))throw new com.pasti_bisa.backend.shared.web.BusinessException(404,"NOT_FOUND","Requested release was not found");return result;
    }
    @GetMapping("/{releaseId}/items") public PageResponse<ReleaseItem> items(@PathVariable UUID questionSetId,@PathVariable UUID releaseId,
            @RequestParam(defaultValue="0") int offset,@RequestParam(defaultValue="20") int limit){
        get(questionSetId,releaseId);return service.items(releaseId,offset,limit);
    }
    @PostMapping("/{releaseId}/submit") public ReleaseSummary submit(Authentication auth,@PathVariable UUID questionSetId,@PathVariable UUID releaseId,@Valid @RequestBody ReleaseDecisionRequest body){return service.submit(auth.getName(),questionSetId,releaseId,body);}
}
