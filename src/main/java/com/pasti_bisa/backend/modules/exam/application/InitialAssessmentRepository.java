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
    ActiveAssessment active(UUID examTypeId);
    default ActiveAssessment active(){return active(null);}
    AssessmentStatus status(String email,UUID examTypeId);
    default AssessmentStatus status(String email){return status(email,null);}
    boolean completed(UUID userId,UUID trackId);
    List<FixedItem> items(UUID assessmentVersionId);
    List<AssessmentSection> sections(UUID assessmentVersionId);
    void attachAttempt(UUID attemptId,UUID assessmentVersionId);
    boolean attemptUsesTrack(UUID attemptId,UUID trackId);
    PageResponse<AssessmentQuestionCandidate> candidates(AssessmentQuestionQuery query);
    record ActiveAssessment(UUID id,UUID trackId,Blueprint blueprint,String title) {}
    record FixedItem(UUID sectionId,PoolItem item) {}
}
