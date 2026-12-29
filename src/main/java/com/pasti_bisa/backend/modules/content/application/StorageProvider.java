package com.pasti_bisa.backend.modules.content.application;

public enum StorageProvider {
    LOCAL,
    S3;

    public static StorageProvider parse(String value) {
        return StorageProvider.valueOf(value.toUpperCase(java.util.Locale.ROOT));
    }
}
