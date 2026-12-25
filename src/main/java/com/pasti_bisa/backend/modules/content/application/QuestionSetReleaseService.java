package com.pasti_bisa.backend.modules.content.application;

import java.util.HashSet;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.content.application.dto.QuestionSetReleaseDtos.*;
import com.pasti_bisa.backend.shared.web.*;

@Service
@Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
public class QuestionSetReleaseService {
    private final QuestionSetReleaseRepository releases;
    private final ContentRepository content;
    private final QuestionPublishingMetrics metrics;
    public QuestionSetReleaseService(QuestionSetReleaseRepository releases,ContentRepository content,QuestionPublishingMetrics metrics){this.releases=releases;this.content=content;this.metrics=metrics;}

    private static void unique(java.util.List<UUID> ids){
        if(new HashSet<>(ids).size()!=ids.size())throw new BusinessException(400,"DUPLICATE_QUESTION","Each question may appear only once in a release selection");
    }
    public ReleasePreview preview(UUID source,ReleaseSelectionRequest body){unique(body.questionIds());return releases.preview(source,body.questionIds());}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public ReleaseSummary create(String email,UUID source,CreateReleaseRequest body){unique(body.questionIds());return releases.create(content.actor(email),source,body);}
    public PageResponse<ReleaseSummary> sourceReleases(UUID source,ReleaseQuery query){return releases.sourceReleases(source,query);}
    public PageResponse<ReleaseSummary> reviewQueue(ReleaseQuery query){return releases.reviewQueue(query);}
    public ReleaseSummary get(UUID id){return releases.get(id);}
    public PageResponse<ReleaseItem> items(UUID id,int offset,int limit){
        if(offset<0||limit<1||limit>100)throw new BusinessException(400,"INVALID_FILTER","offset must be nonnegative and limit must be 1 to 100");
        return releases.items(id,offset,limit);
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public ReleaseSummary submit(String email,UUID source,UUID id,ReleaseDecisionRequest body){return releases.submit(content.actor(email),source,id,body);}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.SERIALIZABLE)
    public ReleaseSummary approve(String email,UUID id,ReleaseDecisionRequest body){return releases.approve(content.actor(email),id,body);}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public ReleaseSummary reject(String email,UUID id,ReleaseDecisionRequest body){
        var result=releases.reject(content.actor(email),id,body);
        metrics.record("release_rejection",java.util.Map.of("releaseId",id.toString(),"sourceId",result.questionSetId().toString(),"usageScope",result.usageScope()));
        return result;
    }
}
