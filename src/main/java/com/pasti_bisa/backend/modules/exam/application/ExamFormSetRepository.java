package com.pasti_bisa.backend.modules.exam.application;

import com.pasti_bisa.backend.modules.exam.application.dto.ExamFormSetDtos.FormSetResponse;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamFormSetDtos.GenerateFormSetRequest;

import java.util.List;
import java.util.UUID;

public interface ExamFormSetRepository {
    FormSetResponse generate(UUID actor, UUID blueprintId, UUID blueprintVersionId, GenerateFormSetRequest request);
    FormSetResponse get(UUID id);
    List<FormSetResponse> list(UUID blueprintVersionId);
}

