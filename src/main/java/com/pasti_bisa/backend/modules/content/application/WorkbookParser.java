package com.pasti_bisa.backend.modules.content.application;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.*;
public interface WorkbookParser {
    List<ParsedSheet> parse(Path path,List<SheetMapping> mappings)throws IOException;
    default List<ParsedSheet> parse(Path path,List<SheetMapping> mappings,boolean strict)throws IOException{return parse(path,mappings);}
    default Map<String,String> templateMetadata(Path path)throws IOException{return Map.of();}
    byte[] template(List<TemplateSheet> sheets)throws IOException;
    default byte[] templateV2(TemplateWorkbookV2 definition)throws IOException{return template(definition.sheets());}
    record TemplateTopic(String code,String name,UUID subtestId,String subtestCode){}
    record TemplateWorkbookV2(UUID templateVersionId,String categoryCode,String examTypeCode,String examTypeName,
            List<TemplateSheet> sheets,List<TemplateTopic> topics,Integer sourceYear,String sourceTitle,String usageScope){
        public TemplateWorkbookV2(UUID templateVersionId,String categoryCode,String examTypeCode,String examTypeName,
                List<TemplateSheet> sheets,List<TemplateTopic> topics){this(templateVersionId,categoryCode,examTypeCode,examTypeName,sheets,topics,null,null,null);}
    }
}
