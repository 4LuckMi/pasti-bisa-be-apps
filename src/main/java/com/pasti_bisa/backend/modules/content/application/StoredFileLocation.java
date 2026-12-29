package com.pasti_bisa.backend.modules.content.application;

import java.util.Objects;

public record StoredFileLocation(StorageProvider provider, String path) {
    public StoredFileLocation {
        Objects.requireNonNull(provider, "provider");
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("Stored file path is required");
        }
    }
}
