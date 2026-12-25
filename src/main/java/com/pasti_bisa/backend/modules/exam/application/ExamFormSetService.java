package com.pasti_bisa.backend.modules.exam.application;

import com.pasti_bisa.backend.modules.content.application.ContentRepository;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamFormSetDtos.FormSetResponse;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamFormSetDtos.GenerateFormSetRequest;
import com.pasti_bisa.backend.shared.web.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ExamFormSetService {
    private final ExamFormSetRepository repository;
    private final ContentRepository content;

    public ExamFormSetService(ExamFormSetRepository repository, ContentRepository content) {
        this.repository = repository;
        this.content = content;
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public FormSetResponse generate(String email, UUID blueprintId, UUID versionId, GenerateFormSetRequest request) {
        if ("FIXED_FORM".equals(request.deliveryMode()) && request.variantCount() != 1) {
            throw new BusinessException(400, "INVALID_VARIANT_COUNT", "Fixed form generation requires exactly one variant");
        }
        if ("BALANCED_VARIANTS".equals(request.deliveryMode()) && request.variantCount() < 2) {
            throw new BusinessException(400, "INVALID_VARIANT_COUNT", "Balanced generation requires at least two variants");
        }
        return repository.generate(content.actor(email), blueprintId, versionId, request);
    }

    @Transactional(readOnly = true)
    public FormSetResponse get(UUID id) { return repository.get(id); }

    @Transactional(readOnly = true)
    public List<FormSetResponse> list(UUID versionId) { return repository.list(versionId); }
}

