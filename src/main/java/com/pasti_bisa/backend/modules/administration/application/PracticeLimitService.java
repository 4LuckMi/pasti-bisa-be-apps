package com.pasti_bisa.backend.modules.administration.application;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.administration.application.dto.PracticeLimitDtos.PracticeLimit;
import com.pasti_bisa.backend.modules.administration.application.dto.PracticeLimitDtos.PracticeLimitRequest;
import com.pasti_bisa.backend.modules.administration.application.dto.PracticeLimitDtos.PracticeLimitsResponse;

@Service
public class PracticeLimitService {
    private final PracticeLimitRepository limits;
    private final AdministrationRepository administration;

    public PracticeLimitService(PracticeLimitRepository limits, AdministrationRepository administration) {
        this.limits = limits;
        this.administration = administration;
    }

    @Transactional(readOnly = true)
    public PracticeLimitsResponse list() {
        return new PracticeLimitsResponse(limits.list());
    }

    @Transactional
    public PracticeLimit update(String email, UUID examTypeId, PracticeLimitRequest request, String requestId) {
        UUID actor = administration.requireAdmin(email);
        var before = limits.lock(examTypeId);
        var after = new PracticeLimit(before.examTypeId(), before.category(), before.examType(), request.maxQuestionCount());
        if (!after.equals(before)) {
            limits.save(examTypeId, request.maxQuestionCount(), actor);
            administration.recordAudit(actor, "PRACTICE_LIMIT_CHANGED", "EXAM_TYPE", examTypeId, request.reason(), requestId,
                    before, after);
        }
        return after;
    }
}
