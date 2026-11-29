package com.pasti_bisa.backend.modules.content.application;
import java.io.IOException;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookTemplateDtos.*;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.TemplateSheet;
@Service
public class WorkbookTemplateService {
 private final WorkbookTemplateRepository templates;private final WorkbookParser parser;
 public WorkbookTemplateService(WorkbookTemplateRepository templates,WorkbookParser parser){this.templates=templates;this.parser=parser;}
 @Transactional public List<TemplateVersion> available(UUID type){return templates.available(type);}
 @Transactional(readOnly=true) public TemplateVersion get(UUID version){return templates.get(version);}
 @Transactional(readOnly=true) public byte[] download(UUID version)throws IOException{
  var v=templates.get(version);if(!v.headers().equals(WorkbookColumns.HEADERS))throw new com.pasti_bisa.backend.shared.web.BusinessException(409,"UNSUPPORTED_TEMPLATE_VERSION","This server cannot generate this template format");return parser.template(v.sheets().stream().map(s->new TemplateSheet(s.sheetName(),s.subtestId())).toList());
 }
}
