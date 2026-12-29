package com.pasti_bisa.backend.modules.content.application;
import java.io.IOException;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookTemplateDtos.*;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.TemplateSheet;
@Service
public class WorkbookTemplateService {
 private final WorkbookTemplateRepository templates;private final WorkbookParser parser;private final QuestionPublishingMetrics metrics;private final WorkbookV3Format v3;
 public WorkbookTemplateService(WorkbookTemplateRepository templates,WorkbookParser parser,QuestionPublishingMetrics metrics,WorkbookV3Format v3){this.v3=v3;this.templates=templates;this.parser=parser;this.metrics=metrics;}
 @Transactional public List<TemplateVersion> available(UUID type){return templates.available(type);}
 @Transactional(readOnly=true) public TemplateVersion get(UUID version){return templates.get(version);}
 @Transactional public byte[] download(UUID version)throws IOException{return download(version,null);}
 @Transactional public byte[] download(UUID version,TemplateScope scope)throws IOException{
  var v=templates.get(version);metrics.record("workbook_template_download",java.util.Map.of("schemaVersion",String.valueOf(v.schemaVersion()),"examTypeId",v.examTypeId().toString()));
  if(v.schemaVersion()==1)metrics.record("legacy_template_download",java.util.Map.of("examTypeId",v.examTypeId().toString()));
  boolean v3Template=v.schemaVersion()==WorkbookV3Format.SCHEMA_VERSION&&WorkbookColumns.supportsV3(v.headers());
  if(v3Template||v.schemaVersion()==2&&v.headers().equals(WorkbookColumns.V2_HEADERS)){
   var definition=templates.definitionV2(version);Integer year=null;String title=null,usage=null;
   if(scope!=null){
    boolean supplied=scope.sourceYear()!=null||scope.sourceTitle()!=null&&!scope.sourceTitle().isBlank()||scope.usageScope()!=null&&!scope.usageScope().isBlank();
    if(supplied&&(scope.sourceYear()==null||scope.sourceTitle()==null||scope.sourceTitle().isBlank()||scope.usageScope()==null||scope.usageScope().isBlank()))
     throw new com.pasti_bisa.backend.shared.web.BusinessException(400,"INCOMPLETE_TEMPLATE_SCOPE","Source year, title and usage scope must be supplied together");
    if(supplied){year=scope.sourceYear();title=scope.sourceTitle().trim();usage=scope.usageScope();}
   }
   var scoped=new WorkbookParser.TemplateWorkbookV2(definition.templateVersionId(),definition.categoryCode(),definition.examTypeCode(),definition.examTypeName(),definition.sheets(),definition.topics(),year,title,usage);
   return v3Template?v3.template(scoped):parser.templateV2(scoped);
  }
  if(v.schemaVersion()==1&&v.headers().equals(WorkbookColumns.HEADERS))return parser.template(v.sheets().stream().map(s->new TemplateSheet(s.sheetName(),s.subtestId())).toList());
  throw new com.pasti_bisa.backend.shared.web.BusinessException(409,"UNSUPPORTED_TEMPLATE_VERSION","This server cannot generate this template format");
 }
}
