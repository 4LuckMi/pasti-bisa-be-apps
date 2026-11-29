package com.pasti_bisa.backend.modules.content.adapter.in.web;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.content.application.StaffRevisionService;
import com.pasti_bisa.backend.modules.content.application.dto.StaffRevisionDtos.*;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.QuestionResponse;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.WorkbookImport;
import com.pasti_bisa.backend.shared.web.*;
@RestController @RequestMapping("/api/v1/staff") @PreAuthorize("hasRole('QUESTION_STAFF')")
public class StaffRevisionController {
    private final StaffRevisionService service;
    public StaffRevisionController(StaffRevisionService service){this.service=service;}
    @GetMapping("/questions/{id}/publication") public PublicationState publication(@PathVariable UUID id){return service.publication(id);}
    @PostMapping("/questions/{id}/publish-reviewed") public QuestionResponse publishReviewed(Authentication a,@PathVariable UUID id,@Valid @RequestBody PublishReviewedRequest body){return service.publishReviewed(a.getName(),id,body);}
    @PostMapping("/questions/bulk-publish") public BulkPublishResponse bulkPublish(Authentication a,
        @RequestHeader("Idempotency-Key") String key,@Valid @RequestBody BulkPublishRequest body){return service.bulkPublish(a.getName(),body,key);}
    @PostMapping("/questions/{id}/unpublish") public PublicationState unpublish(Authentication a,@PathVariable UUID id,@Valid @RequestBody PublicationRequest body){return service.unpublish(a.getName(),id,body);}
    @PostMapping("/questions/{id}/republish") public QuestionResponse republish(Authentication a,@PathVariable UUID id,@Valid @RequestBody PublicationRequest body){return service.republish(a.getName(),id,body);}
    @GetMapping("/action-queue") public PageResponse<ActionItem> queue(@Valid @ParameterObject @ModelAttribute QueueQuery query){return service.queue(query);}
    @PostMapping("/workbook-imports/{id}/retry") public WorkbookImport retry(Authentication a,@PathVariable UUID id,@Valid @RequestBody MutationReason body){return service.retry(a.getName(),id,body.reason());}
}
