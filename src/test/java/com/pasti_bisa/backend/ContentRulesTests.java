package com.pasti_bisa.backend;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.content.domain.ContentModels.*;
import com.pasti_bisa.backend.modules.content.domain.TemplateQuestionParser;
import com.pasti_bisa.backend.modules.exam.domain.ScoringModels.*;
import com.pasti_bisa.backend.modules.exam.domain.ScoreCalculator;
import static org.assertj.core.api.Assertions.*;

class ContentRulesTests {
    @Test void excelAnswerKeyReadsAnExplicitSetWithoutGuessing(){
        var key=com.pasti_bisa.backend.modules.content.domain.AnswerKeyParser.parse(" B, C, D ");
        assertThat(key.valid()).isTrue();assertThat(key.codes()).containsExactly("B","C","D");assertThat(key.answerType()).isEqualTo("MULTIPLE_CHOICE");
        for(String invalid:List.of("A,A","B,C,Z","benar, salah, benar","jawabannya B dan D",""))assertThat(com.pasti_bisa.backend.modules.content.domain.AnswerKeyParser.parse(invalid).valid()).isFalse();
    }
    @Test void excelAnswerKeyReadsFourStatementTruthVector(){
        var key=com.pasti_bisa.backend.modules.content.domain.AnswerKeyParser.parse("salah, benar, benar, salah");
        assertThat(key.valid()).isTrue();
        assertThat(key.codes()).containsExactly("B","C");
        assertThat(key.answerType()).isEqualTo("MULTIPLE_CHOICE");
    }
    @Test void multipleKeysRemainAmbiguous() {
        var parsed=TemplateQuestionParser.parse(List.of(new ExtractedPage(1,
                "1. Dua tambah dua?\nA. 3\nB. 4\nKunci: A\nKunci: B\nPembahasan: Perlu review",false)));
        assertThat(parsed.getFirst().errors()).contains("ANSWER_KEY_MISSING_OR_AMBIGUOUS");
        assertThat(parsed.getFirst().content().options()).noneMatch(Option::correct);
    }
    @Test void numericRulesAreAppliedAndUnsupportedRulesRejectedBeforeScoring() {
        var json=JsonMapper.builder().build();
        var policy=new ScorePolicy(UUID.randomUUID(),"BINARY","test",1,BigDecimal.valueOf(100),
                json.readTree("{\"correctPoints\":4,\"wrongPoints\":-1,\"emptyPoints\":0}"));
        var result=ScoreCalculator.calculate(policy,List.of(new ScoringItem(UUID.randomUUID(),UUID.randomUUID(),true,BigDecimal.ONE,BigDecimal.ONE)));
        assertThat(result.total()).isEqualByComparingTo("100");
        assertThatThrownBy(()->ScoreCalculator.validatePolicy(new ScorePolicy(UUID.randomUUID(),"BINARY","test",1,
                BigDecimal.valueOf(100),json.readTree("{\"irt\":true}")))).isInstanceOf(IllegalArgumentException.class);
    }
    @Test void parserPreservesMissingKeyAndExplanationInsteadOfGuessing() {
        var parsed=TemplateQuestionParser.parse(List.of(new ExtractedPage(1,"1. Dua tambah dua?\nA. 3\nB. 4",false)));
        assertThat(parsed).hasSize(1);
        assertThat(parsed.getFirst().errors()).contains("ANSWER_KEY_MISSING_OR_AMBIGUOUS","EXPLANATION_MISSING");
        assertThat(parsed.getFirst().content().options()).noneMatch(Option::correct);
    }
    @Test void parserRecognizesExplicitKeyAndExplanation() {
        var parsed=TemplateQuestionParser.parse(List.of(new ExtractedPage(1,"1. Dua tambah dua?\nA. 3\nB. 4\nKunci: B\nPembahasan: 2+2=4",false)));
        assertThat(parsed.getFirst().errors()).isEmpty();
        assertThat(parsed.getFirst().content().options().get(1).correct()).isTrue();
    }
    @Test void binaryAndWeightedScoresKeepWrongAndEmptySeparate() {
        var json=JsonMapper.builder().build();UUID subtest=UUID.randomUUID();
        var items=List.of(new ScoringItem(subtest,UUID.randomUUID(),true,BigDecimal.valueOf(5),BigDecimal.valueOf(5)),
                new ScoringItem(subtest,UUID.randomUUID(),false,BigDecimal.valueOf(2),BigDecimal.valueOf(5)),
                new ScoringItem(subtest,null,false,BigDecimal.ZERO,BigDecimal.valueOf(5)));
        var binary=ScoreCalculator.calculate(new ScorePolicy(UUID.randomUUID(),"BINARY","test",1,BigDecimal.valueOf(100),json.readTree("{}")),items);
        assertThat(binary.total()).isEqualByComparingTo("33.3333");
        assertThat(binary.correct()).isEqualTo(1);assertThat(binary.wrong()).isEqualTo(1);assertThat(binary.empty()).isEqualTo(1);
        var weighted=ScoreCalculator.calculate(new ScorePolicy(UUID.randomUUID(),"OPTION_WEIGHT","test",1,BigDecimal.valueOf(100),json.readTree("{}")),items);
        assertThat(weighted.total()).isEqualByComparingTo("46.6667");
    }
    @Test void fullSkdPackageScoresUpTo550() {
        var json = JsonMapper.builder().build();
        var policy = new ScorePolicy(UUID.randomUUID(), "OPTION_WEIGHT", "SKD_TRYOUT", 1, BigDecimal.valueOf(550), json.readTree("{\"emptyPoints\":0}"));
        var five = BigDecimal.valueOf(5);
        var best = new java.util.ArrayList<ScoringItem>();
        var mixed = new java.util.ArrayList<ScoringItem>();
        for (int count : List.of(30, 35, 45)) {
            UUID subtest = UUID.randomUUID();
            for (int item = 0; item < count; item++) {
                best.add(new ScoringItem(subtest, UUID.randomUUID(), true, five, five));
                // TWK dan TIU salah bernilai 0, TKP skor 4 tetap mendapat 4.
                var weight = count == 45 ? BigDecimal.valueOf(4) : BigDecimal.ZERO;
                mixed.add(new ScoringItem(subtest, UUID.randomUUID(), false, weight, five));
            }
        }
        assertThat(ScoreCalculator.calculate(policy, best).total()).isEqualByComparingTo("550");
        assertThat(ScoreCalculator.calculate(policy, best).sections()).extracting(section -> section.points().intValue()).containsExactly(150, 175, 225);
        assertThat(ScoreCalculator.calculate(policy, mixed).total()).isEqualByComparingTo("180");
    }
}
