package com.pasti_bisa.backend.modules.content.application;
import java.util.UUID;
import com.pasti_bisa.backend.modules.content.application.dto.StaffRevisionDtos.*;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.WorkbookImport;
import com.pasti_bisa.backend.shared.web.PageResponse;
public interface StaffRevisionRepository {
 com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.QuestionResponse publishReviewed(UUID actor,UUID id,PublishReviewedRequest body);
    BulkPublishResponse bulkPublish(UUID actor,BulkPublishRequest body,String idempotencyKey,String requestHash);
    PublicationState publication(UUID id);
    PublicationState unpublish(UUID actor,UUID id,PublicationRequest body);
    void prepareRepublish(UUID actor,UUID id,PublicationRequest body);
    PageResponse<ActionItem> queue(QueueQuery query);
    WorkbookImport retryWorkbook(UUID actor,UUID id,String reason);
    CandidatePage candidates(UUID batch,CandidateQuery query);
}
