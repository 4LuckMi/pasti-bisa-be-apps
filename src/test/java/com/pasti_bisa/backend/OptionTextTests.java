package com.pasti_bisa.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.OptionDraft;

class OptionTextTests {
    private static String text(String raw) {
        return new OptionDraft("A", raw, true, BigDecimal.ONE).text();
    }

    @ParameterizedTest
    @CsvSource(quoteCharacter = '"', value = {"\". 15\",15", "\" .  Benar\",Benar", ".5 liter,.5 liter", "... lalu,... lalu", "1. 15,1. 15"})
    void onlyLeadingNumberingDotIsRemoved(String raw, String expected) {
        assertThat(text(raw)).isEqualTo(expected);
    }

    @Test
    void emptyTextStaysAsIs() {
        assertThat(text(null)).isNull();
        assertThat(text(". ")).isEqualTo(". ");
    }
}
