package com.pasti_bisa.backend.modules.content.application;
import java.util.*;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookTemplateDtos.*;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.*;
public interface WorkbookTemplateRepository {
 List<TemplateVersion> available(UUID examType);
 TemplateVersion get(UUID version);
 WorkbookMetadata resolve(UUID actor,WorkbookMetadata metadata);
 void pin(UUID batch,UUID version);
 UUID pinnedVersion(UUID batch);
 WorkbookParser.TemplateWorkbookV2 definitionV2(UUID version);
 UUID resolveTopicCode(UUID templateVersion,UUID subtestId,String code);
}
