package com.pasti_bisa.backend.modules.exam.application;

import java.util.Optional;
import com.pasti_bisa.backend.modules.exam.application.dto.TrialResultDtos.TrialResult;

public interface TrialResultRepository {
    Optional<TrialResult> find(String email);

    /** Tidak menimpa hasil yang sudah ada. */
    void saveFirst(String email, TrialResult result);
}
