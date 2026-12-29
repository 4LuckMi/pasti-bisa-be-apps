package com.pasti_bisa.backend.modules.content.application;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class MaterializedFile implements AutoCloseable {
    private final Path path;
    private final boolean deleteOnClose;

    private MaterializedFile(Path path, boolean deleteOnClose) {
        this.path = path;
        this.deleteOnClose = deleteOnClose;
    }

    public static MaterializedFile persistent(Path path) {
        return new MaterializedFile(path, false);
    }

    public static MaterializedFile temporary(Path path) {
        return new MaterializedFile(path, true);
    }

    public Path path() {
        return path;
    }

    @Override
    public void close() throws IOException {
        if (deleteOnClose) {
            Files.deleteIfExists(path);
        }
    }
}
