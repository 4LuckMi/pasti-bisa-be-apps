package com.pasti_bisa.backend.modules.content.adapter.out.excel;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.apache.poi.xssf.usermodel.*;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.QuestionImage;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.ParsedImage;
import com.pasti_bisa.backend.shared.web.BusinessException;
/** Reads anchored raster images only. It never invokes VBA, OLE, formulas or external resources. */
final class WorkbookImageReader {
    record RowImages(List<QuestionImage> references,List<ParsedImage> files){}
    static Map<Integer,RowImages> read(XSSFSheet sheet,Map<String,Integer> columns){
        var rows=new HashMap<Integer,RowImages>();var drawing=sheet.getDrawingPatriarch();if(drawing==null)return rows;
        var imageCache=new HashMap<String,ParsedImage>();
        int total=0;
        for(var shape:drawing.getShapes())try{
            if(!(shape instanceof XSSFPicture picture))throw new BusinessException(400,"UNSUPPORTED_DRAWING","Only PNG/JPEG pictures anchored to question cells are supported");
            var anchor=picture.getClientAnchor();if(anchor==null||anchor.getRow1()<1||anchor.getRow1()>2000)throw new BusinessException(400,"IMAGE_ANCHOR_INVALID","Place images in a question row, below the header");
            String column=columns.entrySet().stream().filter(e->e.getValue()==anchor.getCol1()).map(Map.Entry::getKey).findFirst().orElse("");
            String target=List.of("question_text","question_image").contains(column)?"STEM":List.of("explanation","explanation_image").contains(column)?"EXPLANATION":column.matches("option_[a-e]")?"OPTION":null;
            if(target==null)throw new BusinessException(400,"IMAGE_ANCHOR_INVALID","Place images inside the question, option or explanation columns");
            String option=target.equals("OPTION")?column.substring(7).toUpperCase(Locale.ROOT):null;
            byte[] bytes=picture.getPictureData().getData();String mime=validate(bytes);
            if(++total>500)throw new BusinessException(400,"WORKBOOK_LIMIT","Workbook sheet exceeds 500 images");
            var row=rows.computeIfAbsent(anchor.getRow1(),key->new RowImages(new ArrayList<>(),new ArrayList<>()));
            if(row.references().size()>=20)throw new BusinessException(400,"WORKBOOK_LIMIT","At most 20 images per question");
            String hash;
            try{hash=HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
            var file=imageCache.get(hash);
            if(file==null){file=new ParsedImage(UUID.randomUUID(),bytes,mime);imageCache.put(hash,file);row.files().add(file);}
            row.references().add(new QuestionImage(file.id(),target,option,row.references().size()));
        }catch(BusinessException e){throw new BusinessException(e.status(),e.code(),e.getMessage(),Map.of(),Map.of("cell",cell(shape)));}
        return rows;
    }
    private static String cell(XSSFShape shape) {
        if (!(shape.getAnchor() instanceof XSSFClientAnchor anchor)) {
            return "";
        }
        return new org.apache.poi.ss.util.CellReference(anchor.getRow1(), anchor.getCol1()).formatAsString(false);
    }
    private static String validate(byte[] bytes){
        if(bytes.length>4*1024*1024)throw new BusinessException(400,"IMAGE_LIMIT","Image exceeds 4 MiB");
        String mime=bytes.length>=8&&bytes[0]==(byte)137&&bytes[1]=='P'&&bytes[2]=='N'&&bytes[3]=='G'?"image/png":bytes.length>=3&&bytes[0]==(byte)255&&bytes[1]==(byte)216&&bytes[2]==(byte)255?"image/jpeg":null;
        if(mime==null)throw new BusinessException(400,"IMAGE_FORMAT","Only PNG/JPEG raster images are supported");
        try(var input=ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))){
            var readers=ImageIO.getImageReaders(input);if(!readers.hasNext())throw new IOException();var reader=readers.next();
            try{reader.setInput(input);int w=reader.getWidth(0),h=reader.getHeight(0);if(w<1||h<1||(long)w*h>16_000_000)throw new IOException();if(reader.read(0)==null)throw new IOException();}
            finally{reader.dispose();}
        }catch(IOException|RuntimeException e){throw new BusinessException(400,"INVALID_IMAGE","Invalid raster image or image exceeds 16 megapixels");}
        return mime;
    }
}
