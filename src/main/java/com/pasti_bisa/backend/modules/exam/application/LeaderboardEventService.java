package com.pasti_bisa.backend.modules.exam.application;

import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.exam.application.dto.LeaderboardEventDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Service
public class LeaderboardEventService {
    private final LeaderboardEventRepository repository;private final Clock clock;
    public LeaderboardEventService(LeaderboardEventRepository repository,Clock clock){this.repository=repository;this.clock=clock;}
    @Transactional public RankingBuild create(CreateEventRequest request){
        validateWindows(request.registrationStart(),request.registrationEnd(),request.attemptStart(),request.attemptEnd(),request.publicationAt());
        return repository.create(request,clock.instant());
    }
    @Transactional public RankingBuild createWeekly(CreateWeeklyChallengeRequest request){
        validateWindows(request.registrationStart(),request.registrationEnd(),request.attemptStart(),request.attemptEnd(),request.publicationAt());
        return repository.createWeekly(request,clock.instant());
    }
    private static void validateWindows(java.time.Instant registrationStart,java.time.Instant registrationEnd,
            java.time.Instant attemptStart,java.time.Instant attemptEnd,java.time.Instant publicationAt){
        if(!registrationStart.isBefore(registrationEnd)||!attemptStart.isBefore(attemptEnd)
                ||registrationEnd.isAfter(attemptEnd)||attemptEnd.isAfter(publicationAt))
            throw new BusinessException(400,"INVALID_EVENT_WINDOWS","Registration, attempt, and publication windows are invalid");
    }
    @Transactional public RankingBuild open(UUID id){return repository.open(id,clock.instant());}
    @Transactional public Registration register(String email,UUID cohortId){return repository.register(email,cohortId,clock.instant());}
    public Registration registration(String email,UUID cohortId){return repository.registration(email,cohortId);}
    @Transactional public EventAttempt start(String email,UUID cohortId,String key){
        if(key==null||!key.matches("[A-Za-z0-9._:-]{8,128}"))throw new BusinessException(400,"IDEMPOTENCY_KEY_REQUIRED","Send an Idempotency-Key with 8 to 128 safe characters");
        return repository.start(email,cohortId,key,clock.instant());
    }
    @Transactional public RankingBuild close(UUID id){return repository.close(id,clock.instant());}
    @Transactional public RankingBuild recalculate(UUID id){return repository.recalculate(id,clock.instant());}
    @Transactional public RankingBuild publish(UUID id){return repository.publish(id,clock.instant());}
    @Transactional public RankingBuild decide(String reviewerEmail,UUID cohort,UUID user,boolean disqualify,String reason){return repository.decide(cohort,user,disqualify,reason,repository.reviewer(reviewerEmail),clock.instant());}
}
