package com.pasti_bisa.backend.modules.content.adapter.out.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import com.pasti_bisa.backend.modules.content.application.MaterializedFile;

interface StorageBackend {
    String put(Path source, String logicalPath, String contentType) throws IOException;
    MaterializedFile materialize(String storedPath) throws IOException;
    InputStream open(String storedPath) throws IOException;
    void delete(String storedPath) throws IOException;
}
