package com.pasti_bisa.backend.modules.content.application;
import java.util.List;
public final class WorkbookColumns {private WorkbookColumns(){}
    public static final List<String> HEADERS=List.of("question_code","topic_id","question_text","option_a","option_b","option_c","option_d","option_e",
            "correct_answer","explanation","difficulty","shuffle_allowed","weight_a","weight_b","weight_c","weight_d","weight_e","question_image","explanation_image");
    public static final List<String> V2_HEADERS=List.of("question_code","topic_code","question_type","question_text","option_a","option_b","option_c","option_d","option_e",
            "answer_payload","numeric_tolerance","explanation","difficulty","shuffle_allowed","weight_a","weight_b","weight_c","weight_d","weight_e","question_image","explanation_image");
}
