package com.pasti_bisa.backend.modules.content.application;

import java.io.IOException;
import java.io.InputStream;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.StoredUpload;

public interface ImportFileStorage {
    StoredUpload store(InputStream stream,String originalName) throws IOException;
    StoredUpload storeWorkbook(InputStream stream,String originalName) throws IOException;
    StoredUpload storeImage(java.util.UUID id,byte[] bytes,String mime) throws IOException;
    MaterializedFile materialize(StoredFileLocation file) throws IOException;
    InputStream open(StoredFileLocation file) throws IOException;
    void deleteUncommitted(StoredUpload upload) throws IOException;
}
