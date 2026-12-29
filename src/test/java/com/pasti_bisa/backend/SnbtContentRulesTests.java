package com.pasti_bisa.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.OptionDraft;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.QuestionContent;
import com.pasti_bisa.backend.modules.content.domain.AnswerKeyParser;
import com.pasti_bisa.backend.modules.content.domain.OptionRules;
import com.pasti_bisa.backend.modules.content.domain.SnbtContentRules;

class SnbtContentRulesTests {
    private static final String STEM = "Pernyataan yang benar tentang bilangan itu adalah ....";
    private static final List<String> TEXTS = List.of("Satu", "Dua", "Tiga", "Empat", "Lima");
    private static final String REASON = " Penjelasan ini cukup panjang untuk dibaca siswa.";

    private static List<String> errors(String type, int options, Set<String> key, String payload, String explanation) {
        var drafts = new ArrayList<OptionDraft>();
        for (int index = 0; index < options; index++) {
            String code = String.valueOf((char) ('A' + index));
            boolean correct = key.contains(code);
            drafts.add(new OptionDraft(code, TEXTS.get(index), correct, correct ? BigDecimal.ONE : BigDecimal.ZERO));
        }
        return errors(type, drafts, payload, explanation);
    }

    private static List<String> errors(String type, List<OptionDraft> options, String payload, String explanation) {
        return SnbtContentRules.errors(new QuestionContent(STEM, options, explanation, false, List.of(), type, json(payload)).toDomain(), true, OptionRules.STANDARD);
    }

    private static JsonNode json(String value) {
        return value == null ? null : JsonMapper.builder().build().readTree(value);
    }

    @Test
    void acceptsEveryQuestionType() {
        assertThat(errors("SINGLE_CHOICE", 5, Set.of("D"), null, "Jawaban: D." + REASON)).isEmpty();
        assertThat(errors("MULTIPLE_CHOICE_EXACT", 4, Set.of("A", "C"), null, "Jawaban: A,C." + REASON)).isEmpty();
        assertThat(errors("TRUE_FALSE_MATRIX", 3, Set.of(), "{\"A\":true,\"B\":false,\"C\":true}", "Jawaban: Benar,Salah,Benar." + REASON)).isEmpty();
        assertThat(errors("TRUE_FALSE_MATRIX", 2, Set.of(), "{\"A\":false,\"B\":false}", "Jawaban: Salah,Salah." + REASON)).isEmpty();
        assertThat(errors("NUMERIC_SHORT_ANSWER", 0, Set.of(), "{\"value\":37.5,\"tolerance\":0}", "Jawaban: 37,5." + REASON)).isEmpty();
    }

    @Test
    void checksTheNumberOfOptionsPerType() {
        assertThat(errors("SINGLE_CHOICE", 4, Set.of("D"), null, "Jawaban: D." + REASON)).containsExactly("OPTIONS_INCOMPLETE");
        assertThat(errors("MULTIPLE_CHOICE_EXACT", 3, Set.of("A", "C"), null, "Jawaban: A,C." + REASON)).containsExactly("MULTIPLE_OPTIONS_INCOMPLETE");
        assertThat(errors("TRUE_FALSE_MATRIX", 1, Set.of(), "{\"A\":true}", "Jawaban: Benar." + REASON)).containsExactly("STATEMENTS_INCOMPLETE");
        assertThat(errors("NUMERIC_SHORT_ANSWER", 2, Set.of(), "{\"value\":7,\"tolerance\":0}", "Jawaban: 7." + REASON)).containsExactly("NUMERIC_OPTIONS_NOT_ALLOWED");
        var gap = List.of(new OptionDraft("A", "Satu", false, BigDecimal.ZERO), new OptionDraft("C", "Tiga", false, BigDecimal.ZERO));
        assertThat(errors("TRUE_FALSE_MATRIX", gap, "{\"A\":true,\"C\":false}", "Jawaban: Benar,Salah." + REASON)).containsExactly("OPTIONS_GAP");
    }

    @Test
    void rejectsKeysThatDoNotFitTheType() {
        assertThat(errors("SINGLE_CHOICE", 5, Set.of("A", "B"), null, "Jawaban: A." + REASON)).containsExactly("INVALID_ANSWER_KEY");
        assertThat(errors("MULTIPLE_CHOICE_EXACT", 5, Set.of("A"), null, "Jawaban: A." + REASON)).containsExactly("MULTIPLE_KEY_INVALID");
        assertThat(errors("TRUE_FALSE_MATRIX", 3, Set.of(), "{\"A\":true}", "Jawaban: Benar." + REASON)).containsExactly("MATRIX_KEY_INVALID");
        assertThat(errors("NUMERIC_SHORT_ANSWER", 0, Set.of(), null, "Jawaban: 7." + REASON)).containsExactly("NUMERIC_KEY_INVALID");
    }

    @Test
    void explanationMustStartWithTheSameKey() {
        assertThat(errors("MULTIPLE_CHOICE_EXACT", 5, Set.of("A", "C"), null, "Jawaban: A,B." + REASON)).containsExactly("EXPLANATION_KEY_MISMATCH");
        assertThat(errors("TRUE_FALSE_MATRIX", 2, Set.of(), "{\"A\":true,\"B\":false}", "Jawaban: Salah,Benar." + REASON)).containsExactly("EXPLANATION_KEY_MISMATCH");
        assertThat(errors("NUMERIC_SHORT_ANSWER", 0, Set.of(), "{\"value\":37.5,\"tolerance\":0}", "Jawaban: 375." + REASON)).containsExactly("EXPLANATION_KEY_MISMATCH");
        assertThat(errors("NUMERIC_SHORT_ANSWER", 0, Set.of(), "{\"value\":7,\"tolerance\":0}", "Nilainya tujuh." + REASON)).containsExactly("EXPLANATION_PREFIX");
    }

    @Test
    void readsKeysAsStaffWritesThem() {
        assertThat(SnbtContentRules.letters("a, c")).containsExactly("A", "C");
        assertThat(SnbtContentRules.letters("A,A")).isEmpty();
        assertThat(SnbtContentRules.letters("AC")).isEmpty();
        assertThat(SnbtContentRules.truths("Benar, salah")).containsExactly(true, false);
        assertThat(SnbtContentRules.truths("B,S")).isEmpty();
        assertThat(SnbtContentRules.number("-37,5")).contains(new BigDecimal("-37.5"));
        for (String invalid : List.of("", "1.500", "37.5", "1/2", "7 km", "1,2,3", "7,", "50%")) {
            assertThat(SnbtContentRules.number(invalid)).as(invalid).isEmpty();
        }
    }

    @Test
    void statementKeysFollowThePayload() {
        var options = List.of(new OptionDraft("A", "Satu", false, BigDecimal.ZERO), new OptionDraft("B", "Dua", true, BigDecimal.ZERO));
        var content = new QuestionContent(STEM, options, null, false, List.of(), "TRUE_FALSE_MATRIX", json("{\"A\":true,\"B\":false}"));
        assertThat(content.options()).extracting(OptionDraft::correct).containsExactly(true, false);
    }

    @Test
    void templateV2AcceptsDecimalCommas() {
        var key = AnswerKeyParser.parse("37,5", "NUMERIC_SHORT_ANSWER", "0,01");
        assertThat(key.valid()).isTrue();
        assertThat(key.payload().get("value").decimalValue()).isEqualByComparingTo("37.5");
        assertThat(key.payload().get("tolerance").decimalValue()).isEqualByComparingTo("0.01");
    }

    @Test
    void detectsPassagesMentionedInEnglish() {
        assertThat(SnbtContentRules.mentionsMissingPassage("What is the main idea of the passage?")).isTrue();
        assertThat(SnbtContentRules.mentionsMissingPassage("Gagasan utama teks tersebut adalah ....")).isTrue();
        assertThat(SnbtContentRules.mentionsMissingPassage("Choose the correct word.")).isFalse();
    }
}
