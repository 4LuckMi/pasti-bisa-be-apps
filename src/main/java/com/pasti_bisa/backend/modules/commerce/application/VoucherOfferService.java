package com.pasti_bisa.backend.modules.commerce.application;

import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.commerce.application.dto.VoucherDtos.VoucherOffersResponse;
import com.pasti_bisa.backend.modules.exam.application.StudentExperienceRepository;

@Service
public class VoucherOfferService {
    private final VoucherRepository vouchers;
    private final StudentExperienceRepository students;
    private final Clock clock;

    public VoucherOfferService(VoucherRepository vouchers, StudentExperienceRepository students, Clock clock) {
        this.vouchers = vouchers;
        this.students = students;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public VoucherOffersResponse offers(String email) {
        var now = clock.instant();
        boolean premium = "PREMIUM".equals(students.membership(email, now).tier());
        return new VoucherOffersResponse(premium ? List.of() : vouchers.offers(email, now));
    }
}
