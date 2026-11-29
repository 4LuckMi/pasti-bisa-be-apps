package com.pasti_bisa.backend.modules.administration.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.administration.application.dto.CatalogManagementDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Service
public class AdminCatalogMutationService {
    private final CatalogManagementService catalog;
    private final AdministrationRepository admins;
    private final AdminCatalogRequestRepository requests;
    private final JsonMapper json;
    public AdminCatalogMutationService(CatalogManagementService catalog,AdministrationRepository admins,AdminCatalogRequestRepository requests,JsonMapper json){
        this.catalog=catalog;this.admins=admins;this.requests=requests;this.json=json;
    }
    @Transactional public BlueprintResponse create(String email,BlueprintRequest body,String requestId,String key){
        return execute(email,key,"CREATE_BLUEPRINT",body,BlueprintResponse.class,()->catalog.createBlueprint(email,body,requestId));
    }
    @Transactional public BlueprintVersion version(String email,UUID id,BlueprintVersionRequest body,String requestId,String key){
        return execute(email,key,"CREATE_VERSION:"+id,body,BlueprintVersion.class,()->catalog.version(email,id,body,requestId));
    }
    private <T> T execute(String email,String key,String operation,Object body,Class<T> type,Supplier<T> action){
        UUID actor=admins.requireAdmin(email);
        // Keep existing clients working; replay protection is enabled when a key is supplied.
        if(key==null)return action.get();
        if(!key.matches("[A-Za-z0-9._:-]{8,128}"))throw new BusinessException(400,"INVALID_IDEMPOTENCY_KEY","Use 8 to 128 safe characters for Idempotency-Key");
        String hash;
        try{hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((operation+":"+json.writeValueAsString(body)).getBytes(StandardCharsets.UTF_8)));}
        catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
        var previous=requests.lock(actor,key);
        if(previous.isPresent()){
            if(!hash.equals(previous.get().requestHash()))throw new BusinessException(409,"IDEMPOTENCY_CONFLICT","This key was used for a different operation, target or request");
            return json.readValue(previous.get().response(),type);
        }
        T result=action.get();requests.save(actor,key,hash,json.writeValueAsString(result));return result;
    }
}
