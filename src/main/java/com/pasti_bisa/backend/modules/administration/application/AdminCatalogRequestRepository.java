package com.pasti_bisa.backend.modules.administration.application;

import java.util.Optional;
import java.util.UUID;

public interface AdminCatalogRequestRepository {
    record StoredRequest(String requestHash,String response) {}
    Optional<StoredRequest> lock(UUID actor,String key);
    void save(UUID actor,String key,String requestHash,String response);
}
