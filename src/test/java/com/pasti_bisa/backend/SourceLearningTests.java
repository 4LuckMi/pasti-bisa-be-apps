package com.pasti_bisa.backend;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import com.pasti_bisa.backend.modules.exam.application.*;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.*;
import com.pasti_bisa.backend.modules.exam.application.dto.SourceLearningDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class SourceLearningTests {
    @Test void replayDoesNotRegenerateSourceOrConsumeQuota() {
        var repository=mock(ExamRepository.class);var sources=mock(SourceLearningRepository.class);
        Instant now=Instant.now();UUID user=UUID.randomUUID(),source=UUID.randomUUID(),id=UUID.randomUUID();
        String hash=ExamService.hash("PRACTICE:source:"+source+":null:3");
        var attempt=new Attempt(id,user,UUID.randomUUID(),UUID.randomUUID(),"PRACTICE","IN_PROGRESS",hash,null,now,now.plusSeconds(360),null);
        when(repository.lockUser("student@example.com")).thenReturn(user);
        when(repository.findByKey(user,"source-replay")).thenReturn(Optional.of(attempt));
        when(repository.lock(id)).thenReturn(attempt);
        var service=new ExamService(repository,Clock.fixed(now,ZoneOffset.UTC),sources);
        assertThat(service.startSource("student@example.com","source-replay",source,new StartSourceRequest("PRACTICE",null,3)).attemptId()).isEqualTo(id);
        verifyNoInteractions(sources);verify(repository,never()).consumeQuota(any(),any(),any());
        assertThatThrownBy(()->service.startSource("student@example.com","source-replay",source,new StartSourceRequest("PRACTICE",null,4)))
                .isInstanceOfSatisfying(BusinessException.class,e->assertThat(e.code()).isEqualTo("IDEMPOTENCY_CONFLICT"));
    }
    @Test void sourceTryoutCannotSilentlyDropSubtestsOrChangeCount() {
        var repository=mock(ExamRepository.class);var sources=mock(SourceLearningRepository.class);
        var service=new ExamService(repository,Clock.systemUTC(),sources);
        for(var request:List.of(new StartSourceRequest("TRYOUT",UUID.randomUUID(),null),new StartSourceRequest("TRYOUT",null,3)))
            assertThatThrownBy(()->service.startSource("student@example.com","source-selection",UUID.randomUUID(),request))
                    .isInstanceOfSatisfying(BusinessException.class,e->assertThat(e.code()).isEqualTo("INVALID_SOURCE_SELECTION"));
        verifyNoInteractions(repository,sources);
    }
}
