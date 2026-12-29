package com.pasti_bisa.backend.modules.content.adapter.out.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.pasti_bisa.backend.modules.content.application.MaterializedFile;

@Component
public class LocalImportFileStorage implements StorageBackend {
    private final Path root;

    public LocalImportFileStorage(@Value("${pastisiap.storage.root}") String root) {
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    @Override
    public String put(Path source, String logicalPath, String contentType) throws IOException {
        Path target = checkedPath(logicalPath);
        Path directory = Files.createDirectories(target.getParent()).toRealPath();
        Path storageRoot = Files.createDirectories(root).toRealPath();
        if (!directory.startsWith(storageRoot)) {
            throw new IOException("Storage directory escapes the storage root");
        }
        Path temporary = Files.createTempFile(directory, ".upload-", ".tmp");
        try {
            Files.copy(source, temporary, StandardCopyOption.REPLACE_EXISTING);
            moveIntoPlace(temporary, target);
            return logicalPath;
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    @Override
    public MaterializedFile materialize(String storedPath) throws IOException {
        return MaterializedFile.persistent(resolve(storedPath));
    }

    @Override
    public InputStream open(String storedPath) throws IOException {
        return Files.newInputStream(resolve(storedPath));
    }

    @Override
    public void delete(String storedPath) throws IOException {
        try {
            Files.deleteIfExists(resolve(storedPath));
        } catch (NoSuchFileException missing) {
            // Cleanup is idempotent because another request may already have removed the file.
        }
    }

    private Path resolve(String storedPath) throws IOException {
        Path path = checkedPath(storedPath).toRealPath();
        if (!path.startsWith(root.toRealPath()) || !Files.isRegularFile(path)) {
            throw new IOException("Invalid stored file");
        }
        return path;
    }

    private Path checkedPath(String storedPath) throws IOException {
        try {
            Path relative = Path.of(storedPath);
            Path path = root.resolve(relative).normalize();
            if (!relative.isAbsolute() && path.startsWith(root) && !path.equals(root)) {
                return path;
            }
        } catch (InvalidPathException invalid) {
            throw new IOException("Invalid stored file path", invalid);
        }
        throw new IOException("Stored file path escapes the storage root");
    }

    private static void moveIntoPlace(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(source, target);
        }
    }
}
