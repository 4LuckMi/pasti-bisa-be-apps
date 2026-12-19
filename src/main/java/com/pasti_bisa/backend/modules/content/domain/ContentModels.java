package com.pasti_bisa.backend.modules.content.domain;

import java.math.BigDecimal;
import java.util.List;

/** Content rules operate on plain values, independent of HTTP validation and persistence. */
public final class ContentModels {
    private ContentModels() {}
    public record Option(String code,String text,boolean correct,BigDecimal weight,boolean hasImage) { public Option(String code,String text,boolean correct,BigDecimal weight){this(code,text,correct,weight,false);} }
    public record Question(String stemText,List<Option> options,String explanation,boolean shuffleAllowed,List<String> imageTargets,String answerType,tools.jackson.databind.JsonNode answerPayload) {
        public Question(String stemText,List<Option> options,String explanation,boolean shuffleAllowed){this(stemText,options,explanation,shuffleAllowed,List.of(),"SINGLE_CHOICE",null);}
        public Question(String stemText,List<Option> options,String explanation,boolean shuffleAllowed,List<String> imageTargets,String answerType){this(stemText,options,explanation,shuffleAllowed,imageTargets,answerType,null);}
    }
    public record ExtractedPage(int page,String text,boolean ocr) {}
    public record ParsedCandidate(int page,int number,Question content,List<String> errors) {}
}
