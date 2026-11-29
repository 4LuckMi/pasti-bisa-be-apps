package com.pasti_bisa.backend;

import java.util.*;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.administration.application.*;
import com.pasti_bisa.backend.modules.administration.application.dto.CatalogManagementDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminCatalogMutationTests {
    static class Requests implements AdminCatalogRequestRepository {
        final Map<String,StoredRequest> records=new HashMap<>();
        public Optional<StoredRequest> lock(UUID actor,String key){return Optional.ofNullable(records.get(actor+":"+key));}
        public void save(UUID actor,String key,String hash,String response){records.put(actor+":"+key,new StoredRequest(hash,response));}
    }
    @Test void replayReturnsOriginalResponseWithoutAnotherCreateAndConflictingBodyIsRejected(){
        var catalog=mock(CatalogManagementService.class);var admins=mock(AdministrationRepository.class);var requests=new Requests();
        when(admins.requireAdmin("admin")).thenReturn(UUID.randomUUID());
        var request=new BlueprintRequest(UUID.randomUUID(),"TEST","Test","Review");
        var result=new BlueprintResponse(UUID.randomUUID(),request.examTypeId(),"TEST","Test","DRAFT",null,0);
        when(catalog.createBlueprint("admin",request,"rid")).thenReturn(result);
        var service=new AdminCatalogMutationService(catalog,admins,requests,JsonMapper.builder().build());
        assertThat(service.create("admin",request,"rid","create-key-1")).isEqualTo(result);
        assertThat(service.create("admin",request,"retry-rid","create-key-1")).isEqualTo(result);
        verify(catalog,times(1)).createBlueprint(anyString(),any(),anyString());
        assertThatThrownBy(()->service.create("admin",new BlueprintRequest(request.examTypeId(),"TEST","Changed","Review"),"rid","create-key-1"))
            .isInstanceOfSatisfying(BusinessException.class,e->assertThat(e.code()).isEqualTo("IDEMPOTENCY_CONFLICT"));
        assertThat(requests.records).hasSize(1);
    }
    @Test void versionReplayPreservesTargetAndSerializesEnrichedMetadata(){
        var catalog=mock(CatalogManagementService.class);var admins=mock(AdministrationRepository.class);var requests=new Requests();
        when(admins.requireAdmin("admin")).thenReturn(UUID.randomUUID());UUID id=UUID.randomUUID(),policyId=UUID.randomUUID();
        var request=new BlueprintVersionRequest(600,policyId,List.of(new SectionRequest(UUID.randomUUID(),2,null,null,List.of(),List.of(),"RECYCLE_OLDEST")),"Review");
        var policy=new PolicyResponse(policyId,"TEST",1,"BINARY",java.math.BigDecimal.valueOf(100),new ScoreRules(java.math.BigDecimal.ONE,null,null),"ACTIVE");
        var result=new BlueprintVersion(UUID.randomUUID(),1,"DRAFT",600,policyId,List.of(),false,policy);
        when(catalog.version("admin",id,request,"rid")).thenReturn(result);
        var service=new AdminCatalogMutationService(catalog,admins,requests,JsonMapper.builder().build());
        assertThat(service.version("admin",id,request,"rid","version-key-1")).isEqualTo(result);
        assertThat(service.version("admin",id,request,"retry","version-key-1")).isEqualTo(result);
        assertThatThrownBy(()->service.version("admin",UUID.randomUUID(),request,"rid","version-key-1"))
            .isInstanceOfSatisfying(BusinessException.class,e->assertThat(e.code()).isEqualTo("IDEMPOTENCY_CONFLICT"));
        verify(catalog,times(1)).version(anyString(),any(),any(),anyString());
    }
    @Test void failedMutationDoesNotReserveKeyAndInvalidKeyDoesNotMutate(){
        var catalog=mock(CatalogManagementService.class);var admins=mock(AdministrationRepository.class);var requests=new Requests();
        when(admins.requireAdmin("admin")).thenReturn(UUID.randomUUID());
        var body=new BlueprintRequest(UUID.randomUUID(),"TEST","Test","Review");
        var service=new AdminCatalogMutationService(catalog,admins,requests,JsonMapper.builder().build());
        assertThatThrownBy(()->service.create("admin",body,"rid","bad key")).isInstanceOf(BusinessException.class);
        verifyNoInteractions(catalog);
        when(catalog.createBlueprint("admin",body,"rid")).thenThrow(new BusinessException(409,"INVALID_CONTENT_SCOPE","Inactive scope"));
        assertThatThrownBy(()->service.create("admin",body,"rid","create-key-1")).isInstanceOf(BusinessException.class);
        assertThat(requests.records).isEmpty();
    }
}
