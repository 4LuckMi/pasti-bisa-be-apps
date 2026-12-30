package com.pasti_bisa.backend.modules.exam.application;

import java.util.List;
import java.util.UUID;
import com.pasti_bisa.backend.modules.exam.application.dto.InitialAssessmentDtos.AvailableAssessment;
import com.pasti_bisa.backend.shared.web.BusinessException;

/**
 * Memilih asesmen saat siswa tidak menyebut jenis ujian. Asesmen yang sedang dikerjakan didahulukan, lalu yang cocok
 * dengan target di profil. examTypeId null berarti belum ada yang bisa dipilih, dan alasannya ada di reasonCode.
 */
record AssessmentSelection(UUID examTypeId, String category, List<AvailableAssessment> available, String reasonCode) {
    static final String NO_ACTIVE_VERSION = "NO_ACTIVE_VERSION";
    static final String EXAM_TYPE_REQUIRED = "EXAM_TYPE_REQUIRED";

    static AssessmentSelection forStudent(InitialAssessmentRepository assessments, String email) {
        String category = assessments.targetCategory(email).orElse(null);
        var available = assessments.available(category);
        var ongoing = assessments.ongoingExamType(email);
        if (ongoing.isPresent()) {
            return new AssessmentSelection(ongoing.get(), category, available, null);
        }
        if (available.isEmpty()) {
            return new AssessmentSelection(null, category, available, NO_ACTIVE_VERSION);
        }
        if (available.size() > 1) {
            return new AssessmentSelection(null, category, available, EXAM_TYPE_REQUIRED);
        }
        return new AssessmentSelection(available.getFirst().examTypeId(), category, available, null);
    }

    UUID requireExamType() {
        if (EXAM_TYPE_REQUIRED.equals(reasonCode)) {
            throw new BusinessException(400, "ASSESSMENT_EXAM_TYPE_REQUIRED",
                    "Choose an exam type before starting the initial assessment");
        }
        if (examTypeId == null) {
            throw new BusinessException(409, "ASSESSMENT_NOT_READY",
                    "No active initial assessment exists for the student's target exam");
        }
        return examTypeId;
    }
}
