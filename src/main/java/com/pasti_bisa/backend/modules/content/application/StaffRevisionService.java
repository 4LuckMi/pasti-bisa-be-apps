package com.pasti_bisa.backend.modules.content.application;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.content.application.dto.StaffRevisionDtos.*;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.QuestionResponse;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.WorkbookImport;
import com.pasti_bisa.backend.shared.web.PageResponse;
@Service
@Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
public class StaffRevisionService {
    private final StaffRevisionRepository repository;private final ContentRepository content;
    public StaffRevisionService(StaffRevisionRepository repository,ContentRepository content){this.repository=repository;this.content=content;}
    public PublicationState publication(UUID id){return repository.publication(id);}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public QuestionResponse publishReviewed(String email,UUID id,PublishReviewedRequest body){return repository.publishReviewed(content.actor(email),id,body);}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public BulkPublishResponse bulkPublish(String email,BulkPublishRequest body,String key){
        if(key==null||!key.matches("[A-Za-z0-9._:-]{8,128}"))throw new com.pasti_bisa.backend.shared.web.BusinessException(400,"IDEMPOTENCY_KEY_REQUIRED","Send an Idempotency-Key with 8 to 128 safe characters");
        if(body.items().stream().map(BulkPublishItem::questionId).distinct().count()!=body.items().size())throw new com.pasti_bisa.backend.shared.web.BusinessException(400,"DUPLICATE_QUESTION","Each question may appear only once in a bulk publication");
        return repository.bulkPublish(content.actor(email),body,key,hash(body));
    }
    private static String hash(BulkPublishRequest body){
        try{
            var value=new StringBuilder(body.reason().trim());
            body.items().forEach(i->value.append('|').append(i.questionId()).append(':').append(i.expectedVersionId()).append(':').append(i.expectedRevision()));
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.toString().getBytes(StandardCharsets.UTF_8)));
        }catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public PublicationState unpublish(String email,UUID id,PublicationRequest body){return repository.unpublish(content.actor(email),id,body);}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public QuestionResponse republish(String email,UUID id,PublicationRequest body){
        UUID actor=content.actor(email);repository.prepareRepublish(actor,id,body);return content.publish(actor,id);
    }
    public PageResponse<ActionItem> queue(QueueQuery query){return repository.queue(query);}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public WorkbookImport retry(String email,UUID id,String reason){return repository.retryWorkbook(content.actor(email),id,reason);}
    public CandidatePage candidates(UUID id,CandidateQuery query){return repository.candidates(id,query);}
}
