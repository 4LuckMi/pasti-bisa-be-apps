package com.pasti_bisa.backend.modules.exam.application;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.exam.application.dto.AttemptQuestionDtos.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

@Service
@Transactional(readOnly = true)
public class AttemptQuestionService {
    private final AttemptQuestionRepository repository;
    public AttemptQuestionService(AttemptQuestionRepository repository) { this.repository = repository; }

    public QuestionResponse question(QuestionQuery query) {
        QuestionRow question = repository.findQuestion(query);
        var passage = takePassage(question.stem());
        var images=repository.findImages(question.versionId());
        if(question.stem() instanceof tools.jackson.databind.node.ObjectNode stem){var ids=stem.putArray("assetIds");images.stream().filter(i->i.target().equals("STEM")).forEach(i->ids.add(i.id().toString()));}
        List<OptionRow> options = repository.findOptions(question.versionId());
        for(var option:options)if(option.content() instanceof tools.jackson.databind.node.ObjectNode node){var ids=node.putArray("assetIds");images.stream().filter(i->i.target().equals("OPTION")&&option.code().equals(i.optionCode())).forEach(i->ids.add(i.id().toString()));}
        var ordered = new ArrayList<OptionRow>();
        if (question.optionOrder().isArray() && !question.optionOrder().isEmpty()) {
            for (var code : question.optionOrder()) {
                options.stream().filter(option -> option.code().equals(code.asString())).findFirst().ifPresent(ordered::add);
            }
        } else ordered.addAll(options);

        List<OptionResponse> responseOptions = ordered.stream().map(option -> new OptionResponse(
                option.id().toString(), option.code(), option.content(), question.finalized() ? option.correct() : null,
                question.finalized() && question.scoredByOption() ? option.weight() : null)).toList();
        UUID selected = question.selectedOptionId();
        Boolean correct = question.finalized() && !question.selectedOptionIds().isEmpty()
                ? new java.util.HashSet<>(question.selectedOptionIds()).equals(options.stream().filter(OptionRow::correct).map(OptionRow::id).collect(java.util.stream.Collectors.toSet())) : null;
        return new QuestionResponse(question.position(), question.stem(), responseOptions,
                selected == null ? null : selected.toString(), question.flagged(), question.revision(), correct,
                question.finalized() ? question.explanation() : null,question.scope(),images.stream()
                .filter(image->question.finalized()||!image.target().equals("EXPLANATION"))
                .map(image->new QuestionImageResponse(image.id(),image.target(),image.optionCode(),image.position(),"/api/v1/users/current/attempts/"+query.attemptId()+"/questions/"+query.position()+"/assets/"+image.id())).toList(),question.answerType(),question.selectedOptionIds().stream().map(UUID::toString).toList(),question.responsePayload(),passage);
    }

    /** Teks soal disimpan utuh bersama bacaannya. Siswa menerima keduanya terpisah. */
    private static PassageResponse takePassage(JsonNode content) {
        if (!(content instanceof ObjectNode stem)) {
            return null;
        }
        String passage = stem.path("passage").asString("");
        stem.remove("passage");
        String text = stem.path("text").asString("");
        if (passage.isEmpty() || !text.startsWith(passage + "\n\n")) {
            return null;
        }
        stem.put("text", text.substring(passage.length() + 2));
        return new PassageResponse(null, passage);
    }
}
