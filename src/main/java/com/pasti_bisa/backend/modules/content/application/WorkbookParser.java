package com.pasti_bisa.backend.modules.content.application;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.*;
public interface WorkbookParser {
    List<ParsedSheet> parse(Path path,List<SheetMapping> mappings)throws IOException;
    default List<ParsedSheet> parse(Path path,List<SheetMapping> mappings,boolean strict)throws IOException{return parse(path,mappings);}
    byte[] template(List<TemplateSheet> sheets)throws IOException;
}
