package com.pasti_bisa.backend.modules.exam.application;

import java.util.List;
import java.util.UUID;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.*;
import com.pasti_bisa.backend.modules.exam.application.dto.InitialAssessmentDtos.*;
import com.pasti_bisa.backend.shared.web.PageResponse;

public interface InitialAssessmentRepository {
    AssessmentVersion create(UUID actor,AssessmentAdminRequest body);
    AssessmentVersion publish(UUID id,long expectedRevision);
    AssessmentVersion version(UUID id);
    List<AssessmentVersion> versions();
    ActiveAssessment active();
    AssessmentStatus status(String email);
    boolean completed(UUID userId);
    List<FixedItem> items(UUID assessmentVersionId);
    void attachAttempt(UUID attemptId,UUID assessmentVersionId);
    PageResponse<AssessmentQuestionCandidate> candidates(AssessmentQuestionQuery query);
    record ActiveAssessment(UUID id,Blueprint blueprint,String title) {}
    record FixedItem(UUID sectionId,PoolItem item) {}
}
