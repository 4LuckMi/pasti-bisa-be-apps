package com.pasti_bisa.backend.modules.exam.adapter.out.persistence;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import com.pasti_bisa.backend.modules.exam.application.dto.SourceLearningDtos.SourceSection;
import static org.assertj.core.api.Assertions.assertThat;

class JdbcSourceLearningRepositoryTests {
    @Test void sourcePracticeWithoutSubtestSpreadsQuestionsAcrossAvailableSubtests() {
        UUID first=UUID.randomUUID(),second=UUID.randomUUID();
        var counts=JdbcSourceLearningRepository.practiceSectionCounts(List.of(
                new SourceSection(first,"FIRST","First",2),new SourceSection(second,"SECOND","Second",4)),5);
        assertThat(counts).containsEntry(first,2).containsEntry(second,3);
        assertThat(counts.values().stream().mapToInt(Integer::intValue).sum()).isEqualTo(5);
    }
}
