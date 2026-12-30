package com.pasti_bisa.backend.modules.exam.application;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.exam.application.dto.TrialResultDtos.TrialResult;
import com.pasti_bisa.backend.shared.web.BusinessException;

/** Skor ini dihitung di browser, jadi hanya untuk ditampilkan ke siswa itu sendiri. */
@Service
public class TrialResultService {
    private static final Duration MAX_AGE = Duration.ofDays(7);
    private static final Duration CLOCK_SKEW = Duration.ofMinutes(5);
    private final TrialResultRepository results;
    private final Clock clock;

    public TrialResultService(TrialResultRepository results, Clock clock) {
        this.results = results;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Optional<TrialResult> get(String email) {
        return results.find(email);
    }

    @Transactional
    public TrialResult save(String email, TrialResult request) {
        var existing = results.find(email);
        if (existing.isPresent()) {
            return existing.get();
        }
        var now = clock.instant();
        // Jam di perangkat siswa bisa sedikit lebih cepat dari server.
        if (request.completedAt().isAfter(now.plus(CLOCK_SKEW)) || request.completedAt().isBefore(now.minus(MAX_AGE))) {
            throw new BusinessException(400, "VALIDATION_FAILED", "Request validation failed",
                    Map.of("completedAt", "Waktu harus dalam 7 hari terakhir"));
        }
        results.saveFirst(email, request);
        return results.find(email).orElseThrow();
    }
}
