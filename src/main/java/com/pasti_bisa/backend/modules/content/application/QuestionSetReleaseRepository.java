package com.pasti_bisa.backend.modules.content.application;

import java.util.List;
import java.util.UUID;
import com.pasti_bisa.backend.modules.content.application.dto.QuestionSetReleaseDtos.*;
import com.pasti_bisa.backend.shared.web.PageResponse;

public interface QuestionSetReleaseRepository {
    ReleasePreview preview(UUID questionSetId,List<UUID> questionIds);
    ReleaseSummary create(UUID actor,UUID questionSetId,CreateReleaseRequest body);
    PageResponse<ReleaseSummary> sourceReleases(UUID questionSetId,ReleaseQuery query);
    PageResponse<ReleaseSummary> reviewQueue(ReleaseQuery query);
    ReleaseSummary get(UUID releaseId);
    PageResponse<ReleaseItem> items(UUID releaseId,int offset,int limit);
    ReleaseSummary submit(UUID actor,UUID questionSetId,UUID releaseId,ReleaseDecisionRequest body);
    ReleaseSummary approve(UUID actor,UUID releaseId,ReleaseDecisionRequest body);
    ReleaseSummary reject(UUID actor,UUID releaseId,ReleaseDecisionRequest body);
}
