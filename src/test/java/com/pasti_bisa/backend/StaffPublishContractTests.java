package com.pasti_bisa.backend;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import com.pasti_bisa.backend.modules.content.adapter.in.web.ContentController;
import com.pasti_bisa.backend.modules.content.application.ContentImportService;
import com.pasti_bisa.backend.modules.content.application.StaffRevisionService;
import com.pasti_bisa.backend.modules.content.application.dto.StaffRevisionDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class StaffPublishContractTests {
    @Test void tokensIncludingZeroRevisionUseAtomicReviewPath(){
        var content=mock(ContentImportService.class);var reviews=mock(StaffRevisionService.class);var auth=mock(Authentication.class);
        when(auth.getName()).thenReturn("staff@example.com");UUID master=UUID.randomUUID(),version=UUID.randomUUID();
        new ContentController(content,reviews).publish(auth,master,new PublishOptions(version,0L,"Reviewed source"));
        verify(reviews).publishReviewed("staff@example.com",master,new PublishReviewedRequest(version,0L,"Reviewed source"));
        verifyNoInteractions(content);
    }
    @Test void incompleteTokenCannotFallBackToLegacyPublish(){
        var content=mock(ContentImportService.class);var reviews=mock(StaffRevisionService.class);
        var controller=new ContentController(content,reviews);var auth=mock(Authentication.class);
        for(var body:java.util.List.of(new PublishOptions(UUID.randomUUID(),null,null),new PublishOptions(null,0L,"Reason"),new PublishOptions(UUID.randomUUID(),0L," ")))
            assertThatThrownBy(()->controller.publish(auth,UUID.randomUUID(),body))
                .isInstanceOfSatisfying(BusinessException.class,e->assertThat(e.code()).isEqualTo("PUBLICATION_TOKEN_REQUIRED"));
        verifyNoInteractions(content,reviews);
    }
    @Test void emptyLegacyRequestsRemainCompatible(){
        var content=mock(ContentImportService.class);var reviews=mock(StaffRevisionService.class);var auth=mock(Authentication.class);
        when(auth.getName()).thenReturn("staff@example.com");UUID id=UUID.randomUUID();var controller=new ContentController(content,reviews);
        controller.publish(auth,id,null);controller.publish(auth,id,new PublishOptions(null,null,null));
        verify(content,times(2)).publish("staff@example.com",id);verifyNoInteractions(reviews);
    }
}
