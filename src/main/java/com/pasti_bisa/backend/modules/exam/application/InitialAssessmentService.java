package com.pasti_bisa.backend.modules.exam.application;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.administration.application.AdministrationRepository;
import com.pasti_bisa.backend.modules.content.application.ContentRepository;
import com.pasti_bisa.backend.modules.exam.application.dto.InitialAssessmentDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;
import com.pasti_bisa.backend.shared.web.PageResponse;

@Service
public class InitialAssessmentService {
    private final InitialAssessmentRepository assessments; private final AdministrationRepository administration;private final ContentRepository content;
    public InitialAssessmentService(InitialAssessmentRepository assessments,AdministrationRepository administration,ContentRepository content){this.assessments=assessments;this.administration=administration;this.content=content;}
    public AssessmentStatus status(String email) {
        var selection = AssessmentSelection.forStudent(assessments, email);
        if (selection.examTypeId() == null) {
            return assessments.status(email, null, selection.category()).withAvailability(
                    AssessmentAvailability.unavailable(selection.reasonCode()), selection.available());
        }
        return assessments.status(email, selection.examTypeId(), null)
                .withAvailability(availability(selection.examTypeId()), selection.available());
    }
    public AssessmentStatus status(String email, UUID examTypeId) {
        var available = assessments.available(assessments.targetCategory(email).orElse(null));
        return assessments.status(email, examTypeId, null).withAvailability(availability(examTypeId), available);
    }
    private AssessmentAvailability availability(UUID examTypeId) {
        InitialAssessmentRepository.ActiveAssessment active;
        try {
            active = assessments.active(examTypeId);
        } catch (BusinessException exception) {
            return AssessmentAvailability.unavailable(AssessmentSelection.NO_ACTIVE_VERSION);
        }
        var sections = assessments.sections(active.id());
        int questions = sections.stream().mapToInt(AssessmentSection::questionCount).sum();
        String reason = questions != ExamService.ASSESSMENT_QUESTIONS ? "INVALID_QUESTION_COUNT"
                : !ExamService.supportsPolicy(active.blueprint()) ? "INVALID_SCORING_POLICY" : null;
        return new AssessmentAvailability(reason == null, questions, active.blueprint().durationSeconds(), active.id(),
                reason, sections);
    }
    public List<AssessmentVersion> versions(){return assessments.versions();}
    public AssessmentVersion version(UUID id){return assessments.version(id);}
    public PageResponse<AssessmentQuestionCandidate> candidates(AssessmentQuestionQuery query){return assessments.candidates(query);}
    @Transactional public AssessmentVersion create(String email,AssessmentAdminRequest body,String requestId){
        UUID actor=content.actor(email);var result=assessments.create(actor,body);
        administration.recordAudit(actor,"INITIAL_ASSESSMENT_CREATED","INITIAL_ASSESSMENT",result.id(),body.reason(),requestId,null,result);return result;
    }
    @Transactional public AssessmentVersion publish(String email,UUID id,AssessmentPublishRequest body,String requestId){
        UUID actor=content.actor(email);var before=assessments.version(id);var result=assessments.publish(id,body.expectedRevision());
        administration.recordAudit(actor,"INITIAL_ASSESSMENT_PUBLISHED","INITIAL_ASSESSMENT",id,body.reason(),requestId,before,result);return result;
    }
}
