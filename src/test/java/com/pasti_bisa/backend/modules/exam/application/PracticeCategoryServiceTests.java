package com.pasti_bisa.backend.modules.exam.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import com.pasti_bisa.backend.modules.exam.application.dto.PracticeCategoryDtos.PracticeStock;
import com.pasti_bisa.backend.shared.web.BusinessException;

class PracticeCategoryServiceTests {
    private static final UUID EXAM = UUID.randomUUID();

    private static PracticeStock stock(int weight, int available) {
        return new PracticeStock("CPNS", "CPNS", EXAM, "SKD", UUID.randomUUID(), "Subtes", weight, available, 50, List.of());
    }

    @Test
    void questionsFollowTheAdminShare() {
        var sections = List.of(stock(30, 100), stock(35, 100), stock(45, 100));
        assertThat(PracticeCategoryService.allocate(sections, 11).values()).containsExactly(3, 4, 4);
        assertThat(PracticeCategoryService.allocate(sections, 22).values()).containsExactly(6, 7, 9);
    }

    @Test
    void longTitleFitsTheDatabaseColumn() {
        assertThat(PracticeCategoryService.title("TKA SMA Matematika")).isEqualTo("Latihan TKA SMA Matematika");
        assertThat(PracticeCategoryService.title("a".repeat(120) + " " + "b".repeat(120))).hasSize(180).startsWith("Latihan a");
    }

    @Test
    void shortSubtestIsFilledByTheOthers() {
        var sections = List.of(stock(50, 2), stock(10, 20));
        assertThat(PracticeCategoryService.allocate(sections, 12).values()).containsExactly(2, 10);
        assertThatThrownBy(() -> PracticeCategoryService.allocate(sections, 23)).isInstanceOf(BusinessException.class);
    }
}
