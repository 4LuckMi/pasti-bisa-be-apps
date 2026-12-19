package com.pasti_bisa.backend.modules.exam.adapter.in.web;

import com.pasti_bisa.backend.modules.exam.application.ExamFormSetService;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamFormSetDtos.FormSetResponse;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamFormSetDtos.GenerateFormSetRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/staff")
@PreAuthorize("hasRole('QUESTION_STAFF')")
public class ExamFormSetController {
    private final ExamFormSetService service;

    public ExamFormSetController(ExamFormSetService service) { this.service = service; }

    @PostMapping("/blueprints/{blueprintId}/versions/{versionId}/form-sets")
    @ResponseStatus(HttpStatus.CREATED)
    public FormSetResponse generate(Authentication authentication, @PathVariable UUID blueprintId,
            @PathVariable UUID versionId, @Valid @RequestBody GenerateFormSetRequest request) {
        return service.generate(authentication.getName(), blueprintId, versionId, request);
    }

    @GetMapping("/blueprint-versions/{versionId}/form-sets")
    public List<FormSetResponse> list(@PathVariable UUID versionId) { return service.list(versionId); }

    @GetMapping("/form-sets/{id}")
    public FormSetResponse get(@PathVariable UUID id) { return service.get(id); }
}

