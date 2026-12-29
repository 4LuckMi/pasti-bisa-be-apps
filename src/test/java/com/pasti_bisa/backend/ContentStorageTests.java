package com.pasti_bisa.backend;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.pasti_bisa.backend.modules.content.adapter.out.storage.LocalImportFileStorage;
import com.pasti_bisa.backend.modules.content.adapter.out.storage.RoutingImportFileStorage;
import com.pasti_bisa.backend.modules.content.application.StorageProvider;
import com.pasti_bisa.backend.modules.content.application.StoredFileLocation;
import com.pasti_bisa.backend.shared.web.BusinessException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import static org.assertj.core.api.Assertions.*;

class ContentStorageTests {
    @TempDir Path root;
    private ByteArrayInputStream input(String text) { return new ByteArrayInputStream(text.getBytes(StandardCharsets.US_ASCII)); }
    private RoutingImportFileStorage storage(long maxBytes) {
        return new RoutingImportFileStorage("LOCAL",maxBytes,new LocalImportFileStorage(root.toString()),null,new SimpleMeterRegistry());
    }
    @Test void invalidSignatureAndOversizeUploadsLeaveNoPartialFile() throws Exception {
        var storage=storage(10);
        assertThatThrownBy(()->storage.store(input("not a pdf"),"x.pdf")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(()->storage.store(input("%PDF-123456789"),"x.pdf")).isInstanceOf(BusinessException.class);
        try(var files=Files.walk(root)) { assertThat(files.filter(Files::isRegularFile).toList()).isEmpty(); }
    }
    @Test void fileNamesCannotControlStoragePaths() throws Exception {
        var storage=storage(100);
        var saved=storage.store(input("%PDF-1.7"),"../../source.pdf");
        assertThat(saved.path()).matches("imports/[0-9a-f-]{36}\\.pdf");
        try(var materialized=storage.materialize(new StoredFileLocation(saved.provider(),saved.path()))) {
            assertThat(materialized.path()).startsWith(root.toRealPath());
        }
        assertThatThrownBy(()->storage.materialize(new StoredFileLocation(StorageProvider.LOCAL,"../outside.pdf")))
                .isInstanceOf(java.io.IOException.class);
    }
}
