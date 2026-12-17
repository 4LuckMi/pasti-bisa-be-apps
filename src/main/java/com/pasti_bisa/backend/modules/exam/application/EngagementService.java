package com.pasti_bisa.backend.modules.exam.application;

import java.time.*;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.exam.application.dto.EngagementDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Service
public class EngagementService {
    private static final ZoneId WIB=ZoneId.of("Asia/Jakarta");
    private final EngagementRepository repository; private final Clock clock;
    public EngagementService(EngagementRepository repository,Clock clock){this.repository=repository;this.clock=clock;}
    public PointsAccount points(String email){return repository.points(email);}
    public List<QuotaProduct> products(){return repository.products();}
    @Transactional public RedemptionResponse redeem(String email,String productCode,String key){requireKey(key);return repository.redeem(email,productCode,key,clock.instant());}
    @Transactional public void awardAttempt(UUID attemptId){var now=clock.instant();repository.awardAttempt(attemptId,now);repository.awardGoals(attemptId,now);}
    public List<GoalConfiguration> goals(){return repository.goals();}
    @Transactional public GoalConfiguration configureGoal(GoalConfigurationRequest request){return repository.configureGoal(request);}
    @Transactional public SnapshotResponse snapshot(UUID cohortId){var now=clock.instant();return repository.snapshot(cohortId,now.atZone(WIB).toLocalDate(),now);}
    @Transactional public PointsAccount adjust(PointsAdjustmentRequest request,String key){requireKey(key);if(request.delta()==0)throw new BusinessException(400,"INVALID_POINTS_DELTA","Adjustment delta cannot be zero");return repository.adjust(request,key,clock.instant());}
    private static void requireKey(String key){if(key==null||!key.matches("[A-Za-z0-9._:-]{8,128}"))throw new BusinessException(400,"IDEMPOTENCY_KEY_REQUIRED","Send an Idempotency-Key with 8 to 128 safe characters");}
}
