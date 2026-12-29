package com.pasti_bisa.backend.modules.administration.adapter.in.web;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springdoc.core.annotations.ParameterObject;
import jakarta.servlet.http.HttpServletRequest;
import com.pasti_bisa.backend.modules.administration.application.QuestionSourceAvailabilityService;
import com.pasti_bisa.backend.modules.administration.application.dto.QuestionSourceAvailabilityDtos.*;
import com.pasti_bisa.backend.modules.content.application.WorkbookImportService;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.*;
import com.pasti_bisa.backend.shared.web.ApiRequestLoggingFilter;
import com.pasti_bisa.backend.shared.web.PageResponse;
/** Admin sees source metadata for blueprint composition, never workbook contents or answer keys. */
@RestController
@RequestMapping("/api/v1/admin/question-sets")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class QuestionSourceController {
    private final WorkbookImportService service;
    private final QuestionSourceAvailabilityService availability;
    public QuestionSourceController(WorkbookImportService service,QuestionSourceAvailabilityService availability){this.service=service;this.availability=availability;}
    @GetMapping public PageResponse<QuestionSource> list(@Valid @ParameterObject @ModelAttribute SourceQuery q){return service.sources(q);}
    @GetMapping("/{id}") public QuestionSource get(@PathVariable UUID id){return service.source(id);}
    @GetMapping("/{id}/availability") public QuestionSourceAvailability availability(@PathVariable UUID id){return availability.availability(id);}
    @PatchMapping("/{id}/status") public QuestionSourceAvailability status(Authentication authentication,@PathVariable UUID id,
            @Valid @RequestBody QuestionSourceStatusRequest body,HttpServletRequest request){
        return availability.status(authentication.getName(),id,body,ApiRequestLoggingFilter.requestId(request));
    }
    @PatchMapping("/{id}/publication")
    public QuestionSourceAvailability publication(Authentication authentication, @PathVariable UUID id,
            @Valid @RequestBody QuestionSourcePublicationRequest body, HttpServletRequest request) {
        return availability.publication(authentication.getName(), id, body, ApiRequestLoggingFilter.requestId(request));
    }
}
