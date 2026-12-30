package com.pasti_bisa.backend.modules.administration.application;

import java.util.List;
import java.util.UUID;
import com.pasti_bisa.backend.modules.administration.application.dto.PracticeLimitDtos.PracticeLimit;

public interface PracticeLimitRepository {
    List<PracticeLimit> list();

    /** Mengunci jenis ujian supaya catatan audit memuat nilai sebelum yang benar. */
    PracticeLimit lock(UUID examTypeId);

    void save(UUID examTypeId, int maxQuestionCount, UUID actor);
}
