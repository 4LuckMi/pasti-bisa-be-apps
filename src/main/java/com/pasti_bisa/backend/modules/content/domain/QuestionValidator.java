package com.pasti_bisa.backend.modules.content.domain;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import com.pasti_bisa.backend.modules.content.domain.ContentModels.Question;

public final class QuestionValidator {
    private QuestionValidator() {}
    public static List<String> publicationErrors(Question content) {
        var errors=new ArrayList<String>();
        if((content.stemText()==null||content.stemText().isBlank())&&!content.imageTargets().contains("STEM")) errors.add("STEM_MISSING");
        if(content.stemText()!=null&&content.stemText().length()>20000) errors.add("STEM_TOO_LONG");
        boolean numeric="NUMERIC_SHORT_ANSWER".equals(content.answerType());
        if(!numeric&&(content.options()==null||content.options().size()<2||content.options().size()>5)) errors.add("OPTIONS_INCOMPLETE");
        if(numeric&&content.options()!=null&&!content.options().isEmpty())errors.add("NUMERIC_OPTIONS_NOT_ALLOWED");
        var codes=new HashSet<String>();
        if(content.options()!=null) {
            for(var option:content.options()) {
                if(option.code()==null||!option.code().matches("[A-E]")||!codes.add(option.code())) errors.add("OPTION_CODE_INVALID");
                if(((option.text()==null||option.text().isBlank())&&!option.hasImage())||(option.text()!=null&&option.text().length()>10000)) errors.add("OPTION_TEXT_INVALID");
                if(option.weight()==null||option.weight().signum()<0||option.weight().compareTo(java.math.BigDecimal.valueOf(1000))>0||option.weight().scale()>4) errors.add("OPTION_WEIGHT_INVALID");
            }
            long keys=content.options().stream().filter(o->o.correct()).count();
            boolean matrix="TRUE_FALSE_MATRIX".equals(content.answerType());
            if(!List.of("SINGLE_CHOICE","MULTIPLE_CHOICE","MULTIPLE_CHOICE_EXACT","TRUE_FALSE_MATRIX","NUMERIC_SHORT_ANSWER").contains(content.answerType())
                    ||(!numeric&&!matrix&&keys<1)||(content.answerType().equals("SINGLE_CHOICE")&&keys!=1)
                    ||(List.of("MULTIPLE_CHOICE","MULTIPLE_CHOICE_EXACT").contains(content.answerType())&&keys<2)) errors.add("ANSWER_KEY_MISSING_OR_AMBIGUOUS");
        }
        if(numeric&&(content.answerPayload()==null||!content.answerPayload().has("value")||!content.answerPayload().has("tolerance")))errors.add("NUMERIC_ANSWER_INVALID");
        if("TRUE_FALSE_MATRIX".equals(content.answerType())&&(content.answerPayload()==null||!content.answerPayload().isObject()
                ||content.answerPayload().size()!=content.options().size()||content.options().stream().anyMatch(option->
                !content.answerPayload().has(option.code())||!content.answerPayload().get(option.code()).isBoolean())))errors.add("MATRIX_ANSWER_INVALID");
        if((content.explanation()==null||content.explanation().isBlank())&&!content.imageTargets().contains("EXPLANATION")) errors.add("EXPLANATION_MISSING");
        return errors.stream().distinct().toList();
    }
}
