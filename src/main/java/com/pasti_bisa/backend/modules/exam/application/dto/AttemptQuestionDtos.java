package com.pasti_bisa.backend.modules.exam.application.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;
import tools.jackson.databind.JsonNode;
import com.pasti_bisa.backend.modules.content.application.StorageProvider;

public final class AttemptQuestionDtos {
    private AttemptQuestionDtos() {}

    public record QuestionQuery(UUID attemptId, int position, String email) {}

    public record OptionResponse(String id, String code,
            @Schema(type = "object", implementation = Object.class) JsonNode content, Boolean correct,
            @Schema(description = "Points for choosing this option. Null before the result and for attempts scored right or wrong")
            BigDecimal score) {}
    public record QuestionScope(UUID subtestId,String subtestName,UUID topicId,String topicName) {}

    @Schema(name = "AttemptQuestionResponse")
    public record QuestionResponse(
            int position,
            @Schema(type = "object", implementation = Object.class) JsonNode stem,
            List<OptionResponse> options,
            String selectedOptionId,
            boolean flagged,
            int revision,
            Boolean correct,
            String explanation,
            QuestionScope scope,List<QuestionImageResponse> images,String answerType,List<String> selectedOptionIds,
            @Schema(type="object",implementation=Object.class) JsonNode response,
            PassageResponse passage) {}

    @Schema(description = "Reading text shown next to the question. Null for questions stored as one text")
    public record PassageResponse(String title, String text) {}

    // Database projections stay internal; services control which fields reach the response.
    public record QuestionRow(
            UUID versionId,
            int position,
            JsonNode stem,
            JsonNode optionOrder,
            UUID selectedOptionId,
            boolean flagged,
            int revision,
            boolean finalized,
            String explanation,
            QuestionScope scope,String answerType,List<UUID> selectedOptionIds,JsonNode responsePayload,
            boolean scoredByOption) {
        public QuestionRow(UUID versionId,int position,JsonNode stem,JsonNode optionOrder,UUID selectedOptionId,boolean flagged,int revision,boolean finalized,String explanation,QuestionScope scope){this(versionId,position,stem,optionOrder,selectedOptionId,flagged,revision,finalized,explanation,scope,"SINGLE_CHOICE",selectedOptionId==null?List.of():List.of(selectedOptionId),null,false);}
        public QuestionRow(UUID versionId,int position,JsonNode stem,JsonNode optionOrder,UUID selectedOptionId,boolean flagged,int revision,boolean finalized,String explanation,QuestionScope scope,String answerType,List<UUID> selectedOptionIds){this(versionId,position,stem,optionOrder,selectedOptionId,flagged,revision,finalized,explanation,scope,answerType,selectedOptionIds,null,false);}
    }

    public record OptionRow(UUID id, String code, JsonNode content, boolean correct, BigDecimal weight) {}
    public record QuestionImageResponse(UUID assetId,String target,String optionCode,int position,String url){}
    public record ImageRow(UUID id,String target,String optionCode,int position){}
    public record AssetFile(StorageProvider provider, String relativePath, String mimeType) {}
}
