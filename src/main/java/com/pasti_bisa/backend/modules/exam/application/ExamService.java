package com.pasti_bisa.backend.modules.exam.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.*;
import com.pasti_bisa.backend.modules.exam.domain.ScoreCalculator;
import com.pasti_bisa.backend.modules.exam.domain.ScoringModels.ScorePolicy;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Service
public class ExamService {
    static final int ASSESSMENT_QUESTIONS = 12;
    private final ExamRepository repository;
    private final Clock clock;
    private final SourceLearningRepository sources;
    private final InitialAssessmentRepository assessments;
    private final EngagementService engagement;
    private final int maximumIntegrityViolations;
    private final SecureRandom random = new SecureRandom();
    @org.springframework.beans.factory.annotation.Autowired
    public ExamService(ExamRepository repository, Clock clock,SourceLearningRepository sources,InitialAssessmentRepository assessments,
            EngagementService engagement,@org.springframework.beans.factory.annotation.Value("${pastisiap.tryout.integrity.maximum-violations:3}") int maximumIntegrityViolations) {
        this.repository = repository;this.clock = clock;this.sources=sources;this.assessments=assessments;this.engagement=engagement;
        if(maximumIntegrityViolations<1)throw new IllegalArgumentException("Maximum integrity violations must be at least one");
        this.maximumIntegrityViolations=maximumIntegrityViolations;
    }
    public ExamService(ExamRepository repository,Clock clock,SourceLearningRepository sources,InitialAssessmentRepository assessments,EngagementService engagement){this(repository,clock,sources,assessments,engagement,3);}
    public ExamService(ExamRepository repository,Clock clock,SourceLearningRepository sources){this(repository,clock,sources,null,null,3);}

    @Transactional
    public SessionResponse startTryout(String email, String key, StartTryoutRequest request) {
        return start(email,key,"TRYOUT",request.tryoutId(),0);
    }
    @Transactional
    public SessionResponse startPractice(String email,String key,StartPracticeRequest request) {
        if (request.topicId() == null || request.subtestId() != null) {
            throw new BusinessException(400, "INVALID_PRACTICE_SELECTION", "Send either topicId or category");
        }
        return start(email,key,"PRACTICE",request.topicId(),request.questionCount());
    }
    @Transactional
    public SessionResponse startSource(String email,String key,UUID sourceId,
            com.pasti_bisa.backend.modules.exam.application.dto.SourceLearningDtos.StartSourceRequest request) {
        if("TRYOUT".equals(request.mode())&&(request.subtestId()!=null||request.questionCount()!=null))
            throw new BusinessException(400,"INVALID_SOURCE_SELECTION","Tryout uses all published questions and subtests in the selected source");
        return start(email,key,request.mode(),"source:"+sourceId+":"+request.subtestId()+":"+request.questionCount(),
                ()->sources.blueprint(sourceId,request));
    }
    @Transactional
    public SessionResponse startAssessment(String email,String key) {
        return startAssessment(email,key,null);
    }
    @Transactional
    public SessionResponse startAssessment(String email,String key,UUID examTypeId) {
        if(key==null || !key.matches("[A-Za-z0-9._:-]{8,128}"))
            throw new BusinessException(400,"IDEMPOTENCY_KEY_REQUIRED","Send an Idempotency-Key with 8 to 128 safe characters");
        UUID userId=repository.lockUser(email);
        UUID selectedType=examTypeId!=null?examTypeId:AssessmentSelection.forStudent(assessments,email).requireExamType();
        var assessment=assessments.active(selectedType);
        String hash=hash("ASSESSMENT:"+assessment.trackId());
        var replay=repository.findByKey(userId,key);
        if(replay.isPresent()){
            if(!hash.equals(replay.get().requestHash()))throw new BusinessException(409,"IDEMPOTENCY_CONFLICT","Key was used for another request");
            requireAssessment(replay.get());return session(expireIfNeeded(repository.lock(replay.get().id())));
        }
        if(assessments.completed(userId,assessment.trackId()))throw new BusinessException(409,"ASSESSMENT_ALREADY_COMPLETED","Initial assessment can only be completed once per exam type");
        var activeAttempt=repository.findActive(userId);
        if(activeAttempt.isPresent()){
            if(!"ASSESSMENT".equals(activeAttempt.get().mode()))throw new BusinessException(409,"ACTIVE_ATTEMPT_EXISTS","Finish the active learning session before starting the assessment");
            if(!assessments.attemptUsesTrack(activeAttempt.get().id(),assessment.trackId()))throw new BusinessException(409,"ACTIVE_ASSESSMENT_EXISTS","Finish the active assessment for the other exam type first");
            return session(expireIfNeeded(repository.lock(activeAttempt.get().id())));
        }
        var blueprint=assessment.blueprint();
        validatePolicy(blueprint);
        var fixed=assessments.items(assessment.id());
        if(fixed.size()!=ASSESSMENT_QUESTIONS)throw new BusinessException(409,"ASSESSMENT_NOT_READY","Published assessment must contain exactly 12 questions");
        Instant now=clock.instant();UUID id=UUID.randomUUID();
        repository.insertAttempt(id,userId,blueprint,"ASSESSMENT",key,hash,now,now.plusSeconds(blueprint.durationSeconds()));
        assessments.attachAttempt(id,assessment.id());
        int position=1;
        for(var fixedItem:fixed){
            var item=fixedItem.item();List<Option> options=validatedOptions(blueprint,item);
            if(item.shuffleAllowed())Collections.shuffle(options,random);
            repository.insertItem(id,fixedItem.sectionId(),item,position++,options.stream().map(Option::code).toList());
        }
        return session(repository.lock(id));
    }
    private SessionResponse start(String email,String key,String mode,UUID target,int count) {
        return start(email,key,mode,target+":"+count,
                ()->mode.equals("TRYOUT")?repository.blueprint(target):repository.practiceBlueprint(target,count));
    }
    /** Dipanggil service lain di modul ini, di dalam transaksinya. */
    SessionResponse start(String email,String key,String mode,String selection,java.util.function.Supplier<Blueprint> blueprintSupplier) {
        if(key==null || !key.matches("[A-Za-z0-9._:-]{8,128}"))
            throw new BusinessException(400,"IDEMPOTENCY_KEY_REQUIRED","Send an Idempotency-Key with 8 to 128 safe characters");
        UUID userId=repository.lockUser(email);
        String hash=hash(mode+":"+selection);
        var replay=repository.findByKey(userId,key);
        if(replay.isPresent()) {
            if(!hash.equals(replay.get().requestHash())) throw new BusinessException(409,"IDEMPOTENCY_CONFLICT","Key was used for another request");
            return session(expireIfNeeded(repository.lock(replay.get().id())));
        }
        var active=repository.findActive(userId);
        if(active.isPresent()) return session(expireIfNeeded(repository.lock(active.get().id())));
        Instant now=clock.instant();
        LocalDate day=LocalDate.now(clock.withZone(ZoneId.of("Asia/Jakarta")));
        int dailyLimit=mode.equals("TRYOUT")?repository.dailyQuotaLimit(userId,now):Integer.MAX_VALUE;
        boolean useBonus=mode.equals("TRYOUT")&&repository.usedQuota(userId,day)>=dailyLimit;
        if(useBonus&&!repository.consumeBonusQuota(userId,"TRYOUT",now))
            throw new BusinessException(409,"DAILY_QUOTA_EXHAUSTED","Daily tryout quota and additional grants are exhausted");
        Blueprint blueprint=blueprintSupplier.get();
        validatePolicy(blueprint);
        List<Section> sections=repository.sections(blueprint.id());
        if(sections.isEmpty()) throw new BusinessException(409,"POOL_NOT_READY","Blueprint has no sections");
        var selected=new ArrayList<PlannedItem>();
        var seen=new HashSet<UUID>();
        for(Section section:sections) {
            List<PoolItem> pool=repository.pool(userId,section,mode.equals("TRYOUT"),day);
            if(pool.size()!=section.count()) throw new BusinessException(409,"POOL_NOT_READY","Not enough published questions in a required section");
            Collections.shuffle(pool,random);
            for(PoolItem item:pool) {
                if(!seen.add(item.questionId())) throw new BusinessException(409,"OVERLAPPING_SECTIONS","Blueprint sections repeat a question");
                List<Option> options=validatedOptions(blueprint,item);
                if(item.shuffleAllowed()) Collections.shuffle(options,random);
                selected.add(new PlannedItem(section.id(),item,options.stream().map(Option::code).toList()));
            }
        }
        UUID id=UUID.randomUUID();
        repository.insertAttempt(id,userId,blueprint,mode,key,hash,now,now.plusSeconds(blueprint.durationSeconds()));
        int position=1;
        for(PlannedItem item:selected) repository.insertItem(id,item.sectionId(),item.item(),position++,item.optionOrder());
        if(mode.equals("TRYOUT")&&!useBonus) repository.consumeQuota(userId,id,day);
        return session(repository.lock(id));
    }
    static boolean supportsPolicy(Blueprint blueprint) {
        try {
            validatePolicy(blueprint);
            return true;
        } catch (BusinessException exception) {
            return false;
        }
    }
    private static void validatePolicy(Blueprint blueprint){
        if(!List.of("BINARY","OPTION_WEIGHT").contains(blueprint.method()))
            throw new BusinessException(409,"UNSUPPORTED_SCORING_POLICY","This scoring policy is not supported yet");
        try {
            ScoreCalculator.validatePolicy(new ScorePolicy(blueprint.policyId(),blueprint.method(),blueprint.policyCode(),
                    blueprint.policyVersion(),blueprint.scale(),blueprint.rules()));
        } catch(IllegalArgumentException exception) {
            throw new BusinessException(409,"UNSUPPORTED_SCORING_POLICY","The scoring policy contains unsupported rules");
        }
    }
    private List<Option> validatedOptions(Blueprint blueprint,PoolItem item){
        List<Option> options=new ArrayList<>(repository.options(item.versionId()));
        if(item.answerType().equals("NUMERIC_SHORT_ANSWER")){
            if(!options.isEmpty()||blueprint.method().equals("OPTION_WEIGHT"))throw new BusinessException(409,"POOL_NOT_READY","Numeric questions require binary scoring and no options");
            return options;
        }
        // Semua pernyataan pada soal Benar/Salah boleh bernilai salah.
        int minimumKeys=switch(item.answerType()){case "MULTIPLE_CHOICE","MULTIPLE_CHOICE_EXACT"->2;case "TRUE_FALSE_MATRIX"->0;default->1;};
        if(options.size()<2||options.size()>5||options.stream().filter(Option::correct).count()<minimumKeys||(item.answerType().equals("SINGLE_CHOICE")&&options.stream().filter(Option::correct).count()!=1)
                || options.stream().anyMatch(o->o.weight()==null||o.weight().signum()<0)
                || (blueprint.method().equals("OPTION_WEIGHT")&&(!item.answerType().equals("SINGLE_CHOICE")||options.stream().noneMatch(o->o.weight().signum()>0))))
            throw new BusinessException(409,"POOL_NOT_READY","A question has incomplete options or scoring weights");
        return options;
    }
    private record PlannedItem(UUID sectionId,PoolItem item,List<String> optionOrder) {}

    @Transactional
    public SessionResponse get(String email,UUID id) { return session(expireIfNeeded(repository.lockOwned(id,email))); }
    @Transactional public SessionResponse getAssessment(String email,UUID id){var attempt=repository.lockOwned(id,email);requireAssessment(attempt);return session(expireIfNeeded(attempt));}
    @Transactional
    public SessionResponse active(String email) {
        UUID user=repository.lockUser(email);
        return repository.findActive(user).map(a->session(expireIfNeeded(repository.lock(a.id())))).orElse(null);
    }
    @Transactional
    public AnswerResponse answer(String email,UUID id,int position,AnswerRequest request) {
        Attempt attempt=repository.lockOwned(id,email);
        if(!attempt.status().equals("IN_PROGRESS") || !clock.instant().isBefore(attempt.deadlineAt()))
            throw new BusinessException(409,"ATTEMPT_CLOSED","The attempt is closed or the server deadline has passed");
        return repository.saveAnswer(id,position,request,clock.instant());
    }
    @Transactional public AnswerResponse answerAssessment(String email,UUID id,int position,AnswerRequest request){requireAssessment(repository.lockOwned(id,email));return answer(email,id,position,request);}
    @Transactional
    public IntegrityEventResponse recordIntegrityEvent(String email,UUID id,String key,IntegrityEventRequest request) {
        if(key==null || !key.matches("[A-Za-z0-9._:-]{8,128}"))
            throw new BusinessException(400,"IDEMPOTENCY_KEY_REQUIRED","Send an Idempotency-Key with 8 to 128 safe characters");
        Attempt attempt=repository.lockOwned(id,email);
        var replay=repository.integrityEvent(id,request.eventId(),key);
        if(replay.isPresent()) {
            var event=replay.get();
            if(!event.eventId().equals(request.eventId())||!event.idempotencyKey().equals(key)||!event.type().equals(request.type())||!event.occurredAt().equals(request.occurredAt()))
                throw new BusinessException(409,"IDEMPOTENCY_CONFLICT","Integrity event ID or idempotency key was used for another event");
            return integrityResponse(attempt,event.violationCount(),event.autoFinalized());
        }
        if(!"TRYOUT".equals(attempt.mode()))
            throw new BusinessException(409,"INTEGRITY_NOT_APPLICABLE","Integrity monitoring only applies to tryout attempts");
        attempt=expireIfNeeded(attempt);
        if(!"IN_PROGRESS".equals(attempt.status()))
            throw new BusinessException(409,"ATTEMPT_CLOSED","The attempt is no longer accepting integrity events");
        var event=repository.insertIntegrityEvent(id,attempt.userId(),key,request,clock.instant());
        boolean autoFinalized=event.violationCount()>maximumIntegrityViolations;
        if(autoFinalized) {
            repository.finalizeAttempt(id,"INTEGRITY_VIOLATION",clock.instant());
            repository.markIntegrityAutoFinalized(event.eventId());
            attempt=repository.lock(id);
        }
        return integrityResponse(attempt,event.violationCount(),autoFinalized);
    }
    @Transactional
    public SessionResponse finalize(String email,UUID id,boolean abandon) {
        Attempt attempt=repository.lockOwned(id,email);
        if(attempt.status().equals("IN_PROGRESS")) {
            String reason=!clock.instant().isBefore(attempt.deadlineAt())?"TIMED_OUT":abandon?"ABANDONED":"SUBMITTED";
            repository.finalizeAttempt(id,reason,clock.instant());
        }
        return session(repository.lock(id));
    }
    @Transactional public SessionResponse finalizeAssessment(String email,UUID id){requireAssessment(repository.lockOwned(id,email));return finalize(email,id,false);}
    @Transactional
    public void expire(UUID id) { expireIfNeeded(repository.lock(id)); }
    public List<UUID> expired() { return repository.expired(clock.instant()); }
    private Attempt expireIfNeeded(Attempt attempt) {
        if(attempt.status().equals("IN_PROGRESS") && !clock.instant().isBefore(attempt.deadlineAt())) {
            repository.finalizeAttempt(attempt.id(),"TIMED_OUT",clock.instant());
            return repository.lock(attempt.id());
        }
        return attempt;
    }
    @Transactional
    public void score(UUID id) {
        Attempt attempt=repository.lock(id);
        if(attempt.status().equals("COMPLETED")) return;
        if(!attempt.status().equals("FINALIZING")) throw new IllegalStateException("Attempt must be finalized before scoring");
        var policy=repository.policy(id);
        repository.saveScore(attempt,policy,ScoreCalculator.calculate(policy,repository.scoringItems(id)));
        if(engagement!=null)engagement.awardAttempt(id);
    }
    @Transactional
    public ResultResponse result(String email,UUID id) {
        expireIfNeeded(repository.lockOwned(id,email));
        var publication=repository.eventPublication(id);
        if (publication.isPresent())
            throw new BusinessException(409,"RESULT_EMBARGOED","Competition results will be available after the ranking is published",
                    java.util.Map.of(),java.util.Map.of("publicationAt",publication.get()));
        return repository.result(id);
    }
    @Transactional public ResultResponse assessmentResult(String email,UUID id){requireAssessment(repository.lockOwned(id,email));return result(email,id);}
    public TryoutDetail detail(UUID id) { return repository.detail(id); }
    private IntegrityEventResponse integrityResponse(Attempt attempt,int count,boolean autoFinalized) {
        return new IntegrityEventResponse(attempt.id(),attempt.status(),attempt.terminalReason(),count,maximumIntegrityViolations,autoFinalized);
    }
    private SessionResponse session(Attempt attempt) {
        return new SessionResponse(attempt.id(),attempt.blueprintId(),attempt.mode(),attempt.status(),attempt.terminalReason(),
                clock.instant(),attempt.startedAt(),attempt.deadlineAt(),repository.navigation(attempt.id()),attempt.finalizedAt(),
                repository.context(attempt.blueprintVersionId(),"PRACTICE".equals(attempt.mode())),
                "TRYOUT".equals(attempt.mode())?new IntegrityPolicy(repository.integrityViolationCount(attempt.id()),maximumIntegrityViolations):null);
    }
    public static String hash(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch(NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }
    private static void requireAssessment(Attempt attempt){if(!"ASSESSMENT".equals(attempt.mode()))throw new BusinessException(404,"ASSESSMENT_ATTEMPT_NOT_FOUND","Assessment attempt was not found");}
}
