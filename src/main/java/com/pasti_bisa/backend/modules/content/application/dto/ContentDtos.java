package com.pasti_bisa.backend.modules.content.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;
import tools.jackson.databind.JsonNode;
import com.pasti_bisa.backend.modules.content.application.StorageProvider;

public final class ContentDtos {
    private ContentDtos() {}
    public record TaxonomyResponse(UUID categoryId,String categoryCode,String categoryName,UUID examTypeId,
            String examTypeCode,String examTypeName,UUID subtestId,String subtestName,UUID topicId,String topicName) {}
    public record ImportMetadata(@NotNull UUID subtestId,UUID topicId,@NotBlank @Size(max=180) String sourceTitle,
            @Min(1900) @Max(2200) Integer sourceYear,@Pattern(regexp="PRACTICE|TRYOUT|BOTH") String usageScope) {
        public ImportMetadata(UUID subtestId,UUID topicId,String sourceTitle,Integer sourceYear){this(subtestId,topicId,sourceTitle,sourceYear,"BOTH");}
    }
    public record OptionDraft(@NotBlank @Pattern(regexp="[A-E]") String code,@Size(max=10000) String text,
            boolean correct,@NotNull @DecimalMin("0") @DecimalMax("1000") @Digits(integer=4,fraction=4) BigDecimal weight) {
        /** Membuang sisa penomoran seperti ". 15". Angka ".5" tidak berubah. */
        public OptionDraft {
            text = text == null ? null : text.replaceFirst("^\\s*\\.\\s+(?=\\S)", "");
        }
    }
    public record QuestionContent(@Size(max=20000) String stemText,@NotNull @Size(max=5) List<@NotNull @Valid OptionDraft> options,
            @Size(max=20000) String explanation,boolean shuffleAllowed,@Size(max=20) List<@NotNull @Valid QuestionImage> images,
            @Pattern(regexp="SINGLE_CHOICE|MULTIPLE_CHOICE|MULTIPLE_CHOICE_EXACT|TRUE_FALSE_MATRIX|NUMERIC_SHORT_ANSWER") String answerType,
            JsonNode answerPayload,
            @Schema(description="Reading text at the start of stemText. Null when the stem has no separate passage") @Size(max=20000) String passage) {
        public QuestionContent{passage=startsWithPassage(stemText,passage)?passage:null;options=options==null?List.of():List.copyOf(options);images=images==null?List.of():List.copyOf(images);if(answerType==null)answerType=options.stream().filter(OptionDraft::correct).count()>1?"MULTIPLE_CHOICE_EXACT":"SINGLE_CHOICE";
            if(answerType.equals("TRUE_FALSE_MATRIX"))options=withStatementKeys(options,answerPayload);}
        private static boolean startsWithPassage(String stemText,String passage){
            return stemText!=null&&passage!=null&&!passage.isBlank()&&stemText.startsWith(passage+"\n\n");
        }
        /** Editor hanya mengirim stemText. Pemisahan bertahan selama bacaan atau pertanyaannya masih sama. */
        public QuestionContent keepPassage(QuestionContent previous){
            if(passage!=null||stemText==null||previous==null||previous.passage==null)return this;
            String question=previous.stemText.substring(previous.passage.length());
            boolean passageEdited=!startsWithPassage(stemText,previous.passage)&&stemText.endsWith(question);
            String kept=passageEdited?stemText.substring(0,stemText.length()-question.length()):previous.passage;
            return new QuestionContent(stemText,options,explanation,shuffleAllowed,images,answerType,answerPayload,kept);
        }
        /** Kunci Benar/Salah diisi lewat answerPayload, jadi tanda correct di tiap pernyataan selalu mengikutinya. */
        private static List<OptionDraft> withStatementKeys(List<OptionDraft> options,JsonNode payload){
            if(payload==null||!payload.isObject())return options;
            return options.stream()
                    .map(option->option!=null&&option.code()!=null&&payload.path(option.code()).isBoolean()
                            ?new OptionDraft(option.code(),option.text(),payload.get(option.code()).asBoolean(),option.weight()):option)
                    .toList();
        }
        public QuestionContent(String stemText,List<OptionDraft> options,String explanation,boolean shuffleAllowed,List<QuestionImage> images,String answerType,JsonNode answerPayload){this(stemText,options,explanation,shuffleAllowed,images,answerType,answerPayload,null);}
        public QuestionContent(String stemText,List<OptionDraft> options,String explanation,boolean shuffleAllowed,List<QuestionImage> images,String answerType){this(stemText,options,explanation,shuffleAllowed,images,answerType,null);}
        public QuestionContent(String stemText,List<OptionDraft> options,String explanation,boolean shuffleAllowed,List<QuestionImage> images){this(stemText,options,explanation,shuffleAllowed,images,null,null);}
        public QuestionContent(String stemText,List<OptionDraft> options,String explanation,boolean shuffleAllowed){this(stemText,options,explanation,shuffleAllowed,List.of(),null,null);}
        public com.pasti_bisa.backend.modules.content.domain.ContentModels.Question toDomain() {
            return new com.pasti_bisa.backend.modules.content.domain.ContentModels.Question(stemText,
                    options==null?null:options.stream().map(o->new com.pasti_bisa.backend.modules.content.domain.ContentModels.Option(
                        o.code(),o.text(),o.correct(),o.weight(),images.stream().anyMatch(i->i.target().equals("OPTION")&&o.code().equals(i.optionCode())))).toList(),explanation,shuffleAllowed,images.stream().map(QuestionImage::target).toList(),answerType,answerPayload);
        }
    }
    public record QuestionImage(@NotNull UUID fileId,@NotBlank @Pattern(regexp="STEM|OPTION|EXPLANATION") String target,
        @Pattern(regexp="[A-E]") String optionCode,@Min(0) @Max(19) int position){}
    public record CreateQuestionRequest(@NotNull UUID subtestId,UUID topicId,@NotBlank @Size(max=180) String sourceTitle,
            @Min(1900) @Max(2200) Integer sourceYear,@NotNull @Valid QuestionContent content,@Pattern(regexp="PRACTICE|TRYOUT|BOTH") String usageScope) {
        public CreateQuestionRequest(UUID subtestId,UUID topicId,String sourceTitle,Integer sourceYear,QuestionContent content){this(subtestId,topicId,sourceTitle,sourceYear,content,"BOTH");}
    }
    public record CandidateResponse(UUID id,int sourcePage,int sourceItemNo,QuestionContent extractedContent,
            QuestionContent draftContent,List<String> validationErrors,UUID questionId) {}
    public record ImportResponse(UUID id,String status,UUID fileId,UUID subtestId,UUID topicId,String sourceTitle,
            Integer sourceYear,Integer pageCount,int candidateCount,int validCount,int invalidCount,String errorCode,
            String jobStatus,String jobErrorCode,Instant createdAt) {}
    @Schema(name = "StaffQuestionResponse")
    public record QuestionResponse(UUID id,UUID versionId,String code,int version,String status,UUID subtestId,
            UUID topicId,Integer sourceYear,String sourceTitle,Integer sourcePage,QuestionContent content) {}
    public record StoredUpload(UUID id,StorageProvider provider,String path,String originalName,String sha256,long size) {}
    public record ImportWork(UUID id,StorageProvider provider,String path,UUID subtestId,UUID topicId) {}
}
