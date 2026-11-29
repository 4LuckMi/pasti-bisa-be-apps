package com.pasti_bisa.backend.modules.exam.application;

import java.util.UUID;
import com.pasti_bisa.backend.modules.exam.application.dto.SourceLearningDtos.*;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.Blueprint;
import com.pasti_bisa.backend.shared.web.PageResponse;

public interface SourceLearningRepository {
    PageResponse<SourceCard> sources(SourceQuery query);
    SourceDetail detail(UUID id,String mode);
    Blueprint blueprint(UUID id,StartSourceRequest request);
}
