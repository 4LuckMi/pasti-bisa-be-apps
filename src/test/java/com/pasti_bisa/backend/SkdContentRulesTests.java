package com.pasti_bisa.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import com.pasti_bisa.backend.modules.content.domain.ContentModels.Option;
import com.pasti_bisa.backend.modules.content.domain.ContentModels.Question;
import com.pasti_bisa.backend.modules.content.domain.SkdContentRules;
import com.pasti_bisa.backend.modules.content.domain.WorkbookIssueCatalog;

class SkdContentRulesTests {
    private static final String STEM = "Sila keempat Pancasila dilambangkan dengan ....";
    private static final String EXPLANATION = "Jawaban: D. Sila keempat dilambangkan dengan kepala banteng.";
    private static final List<String> TEXTS = List.of("Bintang", "Rantai", "Pohon beringin", "Kepala banteng", "Padi dan kapas");

    private static Question choice(String stem, List<String> texts, String key, String explanation) {
        var options = new ArrayList<Option>();
        for (int index = 0; index < texts.size(); index++) {
            String code = String.valueOf((char) ('A' + index));
            boolean correct = code.equals(key);
            options.add(new Option(code, texts.get(index), correct, correct ? BigDecimal.ONE : BigDecimal.ZERO));
        }
        return new Question(stem, options, explanation, false);
    }

    private static Question scored(List<Integer> scores, String explanation) {
        var options = new ArrayList<Option>();
        for (int index = 0; index < scores.size(); index++) {
            int score = scores.get(index);
            options.add(new Option(String.valueOf((char) ('A' + index)), TEXTS.get(index), score == 5, new BigDecimal(score).setScale(4)));
        }
        return new Question(STEM, options, explanation, false);
    }

    private static List<String> errors(Question question) {
        return SkdContentRules.errors(question, false, true);
    }

    @Test
    void acceptsCompleteQuestions() {
        assertThat(errors(choice(STEM, TEXTS, "D", EXPLANATION))).isEmpty();
        assertThat(SkdContentRules.errors(scored(List.of(1, 2, 3, 5, 4), EXPLANATION), true, true)).isEmpty();
        // Beda huruf besar adalah inti soal ejaan, bukan pilihan ganda yang sama.
        assertThat(errors(choice(STEM, List.of("bali", "Bali", "BALI", "bALI", "BAli"), "D", EXPLANATION))).isEmpty();
    }

    @Test
    void rejectsBrokenStemsAndOptions() {
        assertThat(errors(choice("Pendek", TEXTS, "D", EXPLANATION))).containsExactly("STEM_TOO_SHORT");
        assertThat(errors(choice(STEM + " A. satu B. dua C. tiga", TEXTS, "D", EXPLANATION))).containsExactly("OPTIONS_IN_STEM");
        assertThat(errors(choice(STEM, TEXTS.subList(0, 4), "D", EXPLANATION))).containsExactly("OPTIONS_INCOMPLETE");
        assertThat(errors(choice(STEM, List.of("Sama", "Sama", "Tiga", "Empat", "Lima"), "D", EXPLANATION))).containsExactly("OPTIONS_DUPLICATE");
        assertThat(errors(choice(STEM, List.of("A. Satu", "Dua", "Tiga", "Empat", "Lima"), "D", EXPLANATION))).containsExactly("OPTION_PREFIX");
        assertThat(errors(choice(STEM, List.of("® Satu", "Dua", "Tiga", "Empat", "Lima"), "D", EXPLANATION))).containsExactly("SCAN_SYMBOLS");
    }

    @Test
    void rejectsKeysThatDisagreeWithTheExplanation() {
        assertThat(errors(choice(STEM, TEXTS, "A", EXPLANATION))).containsExactly("EXPLANATION_KEY_MISMATCH");
        assertThat(errors(choice(STEM, TEXTS, "", EXPLANATION))).containsExactly("INVALID_ANSWER_KEY");
        assertThat(errors(choice(STEM, TEXTS, "D", "Sila keempat dilambangkan dengan kepala banteng."))).containsExactly("EXPLANATION_PREFIX");
        assertThat(errors(choice(STEM, TEXTS, "D", "Jawaban: D. Singkat."))).containsExactly("EXPLANATION_TOO_SHORT");
        assertThat(SkdContentRules.errors(choice(STEM, TEXTS, "D", EXPLANATION), false, false)).containsExactly("TOPIC_REQUIRED");
    }

    @Test
    void requiresEveryTkpScoreOnce() {
        assertThat(SkdContentRules.errors(scored(List.of(0, 0, 0, 5, 0), EXPLANATION), true, true)).containsExactly("SCORES_INVALID");
        assertThat(SkdContentRules.errors(scored(List.of(5, 2, 3, 4, 1), EXPLANATION), true, true)).containsExactly("EXPLANATION_KEY_MISMATCH");
    }

    @Test
    void detectsReferencesWithoutTheirSource() {
        assertThat(SkdContentRules.mentionsImage("Perhatikan gambar di bawah ini!")).isTrue();
        assertThat(SkdContentRules.mentionsImage("Ia menggambar di papan tulis.")).isFalse();
        assertThat(SkdContentRules.mentionsMissingPassage("Gagasan utama teks di atas adalah ....")).isTrue();
        assertThat(SkdContentRules.mentionsMissingPassage("Kalimat ".repeat(30) + "Gagasan utama teks tersebut adalah ....")).isFalse();
    }

    @Test
    void unknownCodesStillHaveAReadableMessage() {
        assertThat(WorkbookIssueCatalog.describe("SOMETHING_NEW").message()).contains("SOMETHING_NEW");
    }
}
