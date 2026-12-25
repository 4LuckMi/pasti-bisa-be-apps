package com.pasti_bisa.backend.modules.content.adapter.out.excel;

import java.io.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.ZipFile;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import com.pasti_bisa.backend.modules.content.application.WorkbookParser;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.*;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.*;
import com.pasti_bisa.backend.modules.content.domain.QuestionValidator;
import com.pasti_bisa.backend.shared.web.BusinessException;

/** Bounded OOXML reader. Formula evaluation, external references and macros are never used. */
@Component
public class PoiWorkbookParser implements WorkbookParser {
    public static final List<String> HEADERS=com.pasti_bisa.backend.modules.content.application.WorkbookColumns.HEADERS;
    public static final List<String> V2_HEADERS=com.pasti_bisa.backend.modules.content.application.WorkbookColumns.V2_HEADERS;
    private static final List<String> SYSTEM_SHEETS=List.of("_README","_META","_TOPICS","_STIMULI");
    private static final int MAX_ROWS=2000,MAX_CELLS=40000,MAX_EXPANDED_BYTES=16*1024*1024;
    private static void invalid(String code,String message){throw new BusinessException(400,code,message);}
    private void preflight(Path path)throws IOException{
        int total=0,entries=0,rows=0,cells=0;
        try(var zip=new ZipFile(path.toFile())){
            var parts=zip.entries();
            while(parts.hasMoreElements()){
                var part=parts.nextElement();String name=part.getName().toLowerCase(Locale.ROOT);
                if(++entries>512)invalid("WORKBOOK_LIMIT","Workbook contains too many parts");
                if(name.contains("externallinks/"))invalid("UNSUPPORTED_WORKBOOK","Macros and external workbook references are not allowed");
                if(name.startsWith("xl/embeddings/")||name.startsWith("xl/activex/")||name.startsWith("xl/richdata/")||name.contains("cellimages"))
                    invalid("UNSUPPORTED_WORKBOOK","OLE/ActiveX and in-cell image formats are unsupported; use anchored PNG/JPEG pictures");
                try(var input=zip.getInputStream(part);var output=new ByteArrayOutputStream()){
                    byte[] buffer=new byte[8192];int n;
                    while((n=input.read(buffer))!=-1){total+=n;if(total>MAX_EXPANDED_BYTES)invalid("WORKBOOK_LIMIT","Expanded workbook exceeds 16 MiB");output.write(buffer,0,n);}
                    if(name.startsWith("xl/worksheets/")&&name.endsWith(".xml")||name.endsWith(".rels")){
                        var factory=XMLInputFactory.newFactory();factory.setProperty(XMLInputFactory.SUPPORT_DTD,false);
                        factory.setProperty("javax.xml.stream.isSupportingExternalEntities",false);
                        var reader=factory.createXMLStreamReader(new ByteArrayInputStream(output.toByteArray()));
                        try{while(reader.hasNext()){
                            if(reader.next()!=XMLStreamConstants.START_ELEMENT)continue;
                            String tag=reader.getLocalName();
                            if(tag.equals("row")&&++rows>MAX_ROWS+30)invalid("WORKBOOK_LIMIT","Workbook supports at most 2000 data rows");
                            if(tag.equals("c")&&++cells>MAX_CELLS)invalid("WORKBOOK_LIMIT","Workbook contains too many cells");
                            if("External".equalsIgnoreCase(reader.getAttributeValue(null,"TargetMode")))invalid("UNSUPPORTED_WORKBOOK","External relationships are not allowed");
                        }}finally{reader.close();}
                    }
                }
            }
        }catch(BusinessException e){throw e;}catch(Exception e){throw new BusinessException(400,"INVALID_WORKBOOK","File is not a valid supported XLSX workbook");}
    }
    @Override public List<ParsedSheet> parse(Path path,List<SheetMapping> mappings)throws IOException{return parse(path,mappings,false);}
    @Override public Map<String,String> templateMetadata(Path path)throws IOException{
        preflight(path);
        try(var workbook=new XSSFWorkbook(org.apache.poi.openxml4j.opc.OPCPackage.open(path.toFile(),org.apache.poi.openxml4j.opc.PackageAccess.READ))){
            var sheet=workbook.getSheet("_META");if(sheet==null)return Map.of();
            var formatter=new DataFormatter(Locale.ROOT);var values=new LinkedHashMap<String,String>();
            for(Row row:sheet){
                Cell keyCell=row.getCell(0),valueCell=row.getCell(1);if(keyCell==null)continue;
                if(keyCell.getCellType()==CellType.FORMULA||valueCell!=null&&valueCell.getCellType()==CellType.FORMULA)invalid("INVALID_TEMPLATE_METADATA","Template metadata formulas are not allowed");
                String key=formatter.formatCellValue(keyCell).trim().toLowerCase(Locale.ROOT);if(key.isBlank())continue;
                String value=valueCell==null?"":formatter.formatCellValue(valueCell).trim();
                if(values.putIfAbsent(key,value)!=null)invalid("INVALID_TEMPLATE_METADATA","Duplicate template metadata key: "+key);
            }
            return Map.copyOf(values);
        }catch(BusinessException e){throw e;}catch(Exception e){throw new BusinessException(400,"INVALID_WORKBOOK","File is not a valid supported XLSX workbook");}
    }
    @Override public List<ParsedSheet> parse(Path path,List<SheetMapping> mappings,boolean strict)throws IOException{
        preflight(path);
        try(var workbook=new XSSFWorkbook(org.apache.poi.openxml4j.opc.OPCPackage.open(path.toFile(),org.apache.poi.openxml4j.opc.PackageAccess.READ))){
            if(workbook.getNumberOfSheets()<1||workbook.getNumberOfSheets()>34)invalid("WORKBOOK_LIMIT","Use 1 to 30 content sheets and up to four system sheets");
            var expected=new HashSet<>(mappings.stream().map(SheetMapping::sheetName).toList());
            int contentSheets=0;for(int index=0;index<workbook.getNumberOfSheets();index++)if(!SYSTEM_SHEETS.contains(workbook.getSheetName(index)))contentSheets++;
            if(expected.size()!=mappings.size()||expected.size()!=contentSheets)invalid("SHEET_MAPPING_MISMATCH","Map every content sheet exactly once");
            var result=new ArrayList<ParsedSheet>();int rowCount=0,imageCount=0;
            for(int index=0;index<workbook.getNumberOfSheets();index++){
                var sheet=workbook.getSheetAt(index);
                if(SYSTEM_SHEETS.contains(sheet.getSheetName()))continue;
                int contentIndex=result.size();
                if(strict&&!sheet.getSheetName().equals(mappings.get(contentIndex).sheetName()))invalid("SHEET_ORDER_MISMATCH","Content sheet "+(contentIndex+1)+" must be "+mappings.get(contentIndex).sheetName());
                if(!expected.contains(sheet.getSheetName())||workbook.isSheetHidden(index)||workbook.isSheetVeryHidden(index))
                    invalid("SHEET_MAPPING_MISMATCH","Every visible worksheet must have an explicit mapping; hidden sheets are not supported");
                if(sheet.getNumMergedRegions()!=0)invalid("UNSUPPORTED_WORKBOOK","Merged cells are not supported");
                var formatter=new DataFormatter(Locale.ROOT);var columns=new LinkedHashMap<String,Integer>();
                Row header=sheet.getRow(0);if(header==null)invalid("INVALID_HEADERS","Every sheet requires a header in row 1");
                for(Cell cell:header){
                    if(cell.getCellType()==CellType.FORMULA)invalid("INVALID_HEADERS","Header formulas are not allowed");
                    String name=headerName(formatter.formatCellValue(cell));
                    if(name.isBlank())continue;
                    if(!HEADERS.contains(name)&&!V2_HEADERS.contains(name)&&!name.equals("legacy_score")||columns.putIfAbsent(name,cell.getColumnIndex())!=null)invalid("INVALID_HEADERS","Unknown or duplicate column: "+name);
                }
                boolean v2=columns.containsKey("question_type")||columns.containsKey("answer_payload")||columns.containsKey("topic_code");
                if(!columns.keySet().containsAll(v2?List.of("question_code","question_type","question_text","answer_payload","explanation"):List.of("question_code","question_text","option_a","option_b","correct_answer","explanation")))
                    invalid("INVALID_HEADERS","Missing a required column in sheet "+sheet.getSheetName());
                var pictures=WorkbookImageReader.read(sheet,columns);
                imageCount+=pictures.values().stream().mapToInt(p->p.references().size()).sum();if(imageCount>500)invalid("WORKBOOK_LIMIT","Workbook supports at most 500 picture placements");
                var rows=new ArrayList<ParsedRow>();
                for(Row row:sheet){
                    if(row.getRowNum()==0)continue;
                    var errors=new ArrayList<String>();var values=new HashMap<String,String>();boolean nonEmpty=false;
                    for(Cell cell:row){
                        if(cell.getCellType()==CellType.FORMULA){errors.add("FORMULA_NOT_ALLOWED");nonEmpty=true;}
                        else if(cell.getCellType()==CellType.ERROR){errors.add("CELL_ERROR");nonEmpty=true;}
                        else if(!formatter.formatCellValue(cell).isBlank()){
                            nonEmpty=true;if(!columns.containsValue(cell.getColumnIndex()))errors.add("UNMAPPED_CELL");
                        }
                    }
                    var rowPictures=pictures.get(row.getRowNum());
                    if(!nonEmpty&&rowPictures==null)continue;
                    if(++rowCount>MAX_ROWS)invalid("WORKBOOK_LIMIT","Workbook supports at most 2000 data rows");
                    for(var column:columns.entrySet()){
                        Cell cell=row.getCell(column.getValue());String value=cell==null||cell.getCellType()==CellType.FORMULA?"":formatter.formatCellValue(cell).trim();
                        if(value.length()>20000){errors.add("CELL_TOO_LONG");value=value.substring(0,20000);}values.put(column.getKey(),value);
                    }
                    String code=values.getOrDefault("question_code","");
                    if(!code.matches("[A-Za-z0-9][A-Za-z0-9_.-]{0,79}"))errors.add("INVALID_QUESTION_CODE");
                    if(code.length()>80)code=code.substring(0,80);
                    UUID topic=null;String topicValue=values.getOrDefault("topic_id","");String topicCode=values.getOrDefault("topic_code","").trim().toUpperCase(Locale.ROOT);
                    try{if(!topicValue.isBlank())topic=UUID.fromString(topicValue);}catch(IllegalArgumentException e){errors.add("INVALID_TOPIC_ID");}
                    String difficulty=values.getOrDefault("difficulty","").toUpperCase(Locale.ROOT);
                    difficulty=switch(difficulty){case "MUDAH"->"EASY";case "SEDANG"->"MEDIUM";case "SULIT","SUKAR"->"HARD";default->difficulty;};
                    if(difficulty.isBlank())difficulty="MEDIUM";
                    if(!List.of("EASY","MEDIUM","HARD").contains(difficulty)){errors.add("INVALID_DIFFICULTY");difficulty=null;}
                    String correct=values.getOrDefault(v2?"answer_payload":"correct_answer","").toUpperCase(Locale.ROOT);
                    String questionType=values.getOrDefault("question_type","").trim().toUpperCase(Locale.ROOT);
                    if(questionType.isBlank())questionType=null;
                    var answerKey=com.pasti_bisa.backend.modules.content.domain.AnswerKeyParser.parse(correct,questionType,values.getOrDefault("numeric_tolerance",""));
                    boolean statementTruthVector=com.pasti_bisa.backend.modules.content.domain.AnswerKeyParser.isStatementTruthVector(correct);
                    if(!answerKey.valid())errors.add("INVALID_ANSWER_KEY");
                    var options=new ArrayList<OptionDraft>();
                    for(char letter='A';letter<='E';letter++){
                        String suffix=String.valueOf(Character.toLowerCase(letter)),text=values.getOrDefault("option_"+suffix,"");
                        String weightValue=values.getOrDefault("weight_"+suffix,"");boolean key=answerKey.codes().contains(String.valueOf(letter));
                        if(statementTruthVector&&letter<='D'&&text.isBlank())text="Pernyataan ("+(letter-'A'+1)+")";
                        if(text.isBlank()&&(rowPictures==null||rowPictures.references().stream().noneMatch(i->i.target().equals("OPTION")&&String.valueOf(suffix.toUpperCase(Locale.ROOT)).equals(i.optionCode())))){if(!weightValue.isBlank())errors.add("WEIGHT_WITHOUT_OPTION");continue;}
                        if(text.length()>10000)errors.add("OPTION_TOO_LONG");
                        BigDecimal weight=key?BigDecimal.ONE:BigDecimal.ZERO;
                        try{if(!weightValue.isBlank())weight=new BigDecimal(weightValue);else if(key&&!values.getOrDefault("legacy_score","").isBlank())weight=new BigDecimal(values.get("legacy_score"));if(weight.signum()<0||weight.compareTo(BigDecimal.valueOf(1000))>0||weight.scale()>4)throw new NumberFormatException();}
                        catch(NumberFormatException e){errors.add("INVALID_WEIGHT");weight=BigDecimal.ZERO;}
                        options.add(new OptionDraft(String.valueOf(letter),text,key,weight));
                    }
                    String shuffleValue=values.getOrDefault("shuffle_allowed","").toLowerCase(Locale.ROOT);
                    if(!List.of("","true","false").contains(shuffleValue))errors.add("INVALID_SHUFFLE_FLAG");
                    var content=new QuestionContent(values.getOrDefault("question_text",""),options,values.getOrDefault("explanation",""),!shuffleValue.equals("false"),rowPictures==null?List.of():rowPictures.references(),answerKey.answerType(),answerKey.payload());
                    errors.addAll(QuestionValidator.publicationErrors(content.toDomain()));
                    rows.add(new ParsedRow(row.getRowNum()+1,code,topic,topicCode,difficulty,content,errors.stream().distinct().toList(),rowPictures==null?List.of():rowPictures.files()));
                }
                if(pictures.keySet().stream().anyMatch(indexedRow->rows.stream().noneMatch(row->row.row()==indexedRow+1)))invalid("ORPHAN_IMAGE","Every image must be anchored to an existing question row");
                if(rows.isEmpty())invalid("EMPTY_SHEET","Each mapped sheet must contain at least one question");
                result.add(new ParsedSheet(sheet.getSheetName(),index,rows));
            }
            return result;
        }catch(BusinessException e){throw e;}catch(Exception e){throw new BusinessException(400,"INVALID_WORKBOOK","File is not a valid supported XLSX workbook");}
    }
    private static String headerName(String raw){return switch(raw.trim().toUpperCase(Locale.ROOT)){
        case "NO"->"question_code";case "SOAL"->"question_text";case "IMAGE/TABLE"->"question_image";
        case "JAWABAN"->"correct_answer";case "PEMBAHASAN"->"explanation";case "GAMBAR PEMBAHASAN"->"explanation_image";
        case "TINGKAT KESULITAN"->"difficulty";case "NILAI"->"legacy_score";
        case "PILIHAN A"->"option_a";case "PILIHAN B"->"option_b";case "PILIHAN C"->"option_c";case "PILIHAN D"->"option_d";case "PILIHAN E"->"option_e";
        default->raw.trim().toLowerCase(Locale.ROOT);};}
    @Override public byte[] template(List<TemplateSheet> sheets)throws IOException{
        try(var workbook=new XSSFWorkbook();var output=new ByteArrayOutputStream()){
            var style=workbook.createCellStyle();style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            var font=workbook.createFont();font.setBold(true);font.setColor(IndexedColors.WHITE.getIndex());style.setFont(font);
            for(var definition:sheets){
                var sheet=workbook.createSheet(definition.name());var row=sheet.createRow(0);
                for(int index=0;index<HEADERS.size();index++){var cell=row.createCell(index);cell.setCellValue(HEADERS.get(index));cell.setCellStyle(style);sheet.setColumnWidth(index,(index==2||index==9?60:24)*256);}
                sheet.createFreezePane(0,1);sheet.setAutoFilter(new CellRangeAddress(0,0,0,HEADERS.size()-1));
                var helper=sheet.getDataValidationHelper();
                sheet.addValidationData(helper.createValidation(helper.createExplicitListConstraint(new String[]{"EASY","MEDIUM","HARD"}),new CellRangeAddressList(1,MAX_ROWS,10,10)));
                sheet.addValidationData(helper.createValidation(helper.createExplicitListConstraint(new String[]{"A","B","C","D","E"}),new CellRangeAddressList(1,MAX_ROWS,8,8)));
            }
            workbook.write(output);return output.toByteArray();
        }
    }
    @Override public byte[] templateV2(TemplateWorkbookV2 definition)throws IOException{
        try(var workbook=new XSSFWorkbook();var output=new ByteArrayOutputStream()){
            var heading=workbook.createCellStyle();heading.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());heading.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            var font=workbook.createFont();font.setBold(true);font.setColor(IndexedColors.WHITE.getIndex());heading.setFont(font);
            var readme=workbook.createSheet("_README");
            String[] notes={"Pasti Bisa Universal Question Template V2","One workbook = one exam type, source title, source year, category and usage scope.","Supported question_type: SINGLE_CHOICE, MULTIPLE_CHOICE_EXACT, TRUE_FALSE_MATRIX, NUMERIC_SHORT_ANSWER.","answer_payload examples: B | B,D | A=TRUE;B=FALSE | 12.5. Numeric questions also require numeric_tolerance.","Use topic_code values from _TOPICS. Do not rename content sheets."};
            for(int i=0;i<notes.length;i++)readme.createRow(i).createCell(0).setCellValue(notes[i]);readme.setColumnWidth(0,110*256);
            var meta=workbook.createSheet("_META");String[][] fields={{"schema_version","2"},{"template_version_id",definition.templateVersionId().toString()},{"category_code",definition.categoryCode()},{"exam_type_code",definition.examTypeCode()},{"exam_type_name",definition.examTypeName()},
                {"source_year",definition.sourceYear()==null?"":definition.sourceYear().toString()},{"source_title",definition.sourceTitle()==null?"":definition.sourceTitle()},{"usage_scope",definition.usageScope()==null?"":definition.usageScope()}};
            for(int i=0;i<fields.length;i++){var row=meta.createRow(i);row.createCell(0).setCellValue(fields[i][0]);row.createCell(1).setCellValue(fields[i][1]);}
            var topics=workbook.createSheet("_TOPICS");String[] topicHeaders={"topic_code","topic_name","subtest_code"};var topicHead=topics.createRow(0);
            for(int i=0;i<topicHeaders.length;i++){topicHead.createCell(i).setCellValue(topicHeaders[i]);topicHead.getCell(i).setCellStyle(heading);}
            int topicRow=1;for(var topic:definition.topics()){var row=topics.createRow(topicRow++);row.createCell(0).setCellValue(topic.code());row.createCell(1).setCellValue(topic.name());row.createCell(2).setCellValue(topic.subtestCode());}
            var stimuli=workbook.createSheet("_STIMULI");stimuli.createRow(0).createCell(0).setCellValue("Reserved for a future reusable-stimulus contract; leave unchanged in schema V2.");
            for(var definitionSheet:definition.sheets()){
                var sheet=workbook.createSheet(definitionSheet.name());var row=sheet.createRow(0);
                for(int index=0;index<V2_HEADERS.size();index++){var cell=row.createCell(index);cell.setCellValue(V2_HEADERS.get(index));cell.setCellStyle(heading);sheet.setColumnWidth(index,(index==3||index==11?60:24)*256);}
                sheet.createFreezePane(0,1);sheet.setAutoFilter(new CellRangeAddress(0,0,0,V2_HEADERS.size()-1));var helper=sheet.getDataValidationHelper();
                sheet.addValidationData(helper.createValidation(helper.createExplicitListConstraint(new String[]{"SINGLE_CHOICE","MULTIPLE_CHOICE_EXACT","TRUE_FALSE_MATRIX","NUMERIC_SHORT_ANSWER"}),new CellRangeAddressList(1,MAX_ROWS,2,2)));
                sheet.addValidationData(helper.createValidation(helper.createExplicitListConstraint(new String[]{"EASY","MEDIUM","HARD"}),new CellRangeAddressList(1,MAX_ROWS,12,12)));
            }
            workbook.write(output);return output.toByteArray();
        }
    }
}
