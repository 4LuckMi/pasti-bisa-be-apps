package com.pasti_bisa.backend.modules.content.application;
import java.util.UUID;
import com.pasti_bisa.backend.modules.content.application.dto.UploadLifecycleDtos.*;
import com.pasti_bisa.backend.shared.web.PageResponse;
public interface UploadLifecycleRepository {
 PageResponse<UploadHistoryItem> history(String email,UploadHistoryQuery query);
 CollectionSummary summary(UUID id);
 UploadHistoryItem mutate(String email,UUID id,boolean workbook,boolean restore,UploadMutation body);
}
