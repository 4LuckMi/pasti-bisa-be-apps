package com.pasti_bisa.backend.modules.content.adapter.out.storage;

import com.pasti_bisa.backend.modules.content.application.ImportFileStorage;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.StoredUpload;
import com.pasti_bisa.backend.modules.exam.application.QuestionAssetStorage;
import com.pasti_bisa.backend.modules.exam.application.dto.AttemptQuestionDtos.AssetFile;
import com.pasti_bisa.backend.shared.web.BusinessException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LocalImportFileStorage implements ImportFileStorage, QuestionAssetStorage {

    private static final byte[] PDF_HEADER = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] ZIP_HEADER = {'P', 'K', 3, 4};
    private final Path root;
    private final long maxUploadBytes;

    public LocalImportFileStorage(@Value("${pastisiap.storage.root}") String root,
                                  @Value("${pastisiap.storage.max-upload-bytes}") long maxUploadBytes) {
        this.root = Path.of(root).toAbsolutePath().normalize();
        this.maxUploadBytes = maxUploadBytes;
    }

    @Override
    public StoredUpload store(InputStream stream, String originalName) throws IOException {
        return save(stream, UUID.randomUUID(), "imports", ".pdf", originalName, PDF_HEADER, "INVALID_PDF");
    }

    @Override
    public StoredUpload storeWorkbook(InputStream stream, String originalName) throws IOException {
        return save(stream, UUID.randomUUID(), "imports", ".xlsx", originalName, ZIP_HEADER, "INVALID_WORKBOOK");
    }

    @Override
    public StoredUpload storeImage(UUID id, byte[] bytes, String mime) throws IOException {
        // The workbook reader validates the image bytes before handing them to storage.
        String extension = switch (mime) {
            case "image/png" -> ".png";
            case "image/jpeg" -> ".jpg";
            default -> throw new BusinessException(400, "IMAGE_FORMAT", "Only PNG/JPEG images are supported");
        };
        return save(new ByteArrayInputStream(bytes), id, "question-assets", extension,
                id + extension, new byte[0], "INVALID_IMAGE");
    }

    private StoredUpload save(InputStream stream, UUID id, String directory, String extension,
                              String originalName, byte[] signature, String invalidCode) throws IOException {
        Path storageRoot = Files.createDirectories(root).toRealPath();
        Path directoryPath = Files.createDirectories(storageRoot.resolve(directory)).toRealPath();
        if (!directoryPath.startsWith(storageRoot)) {
            throw new IOException("Storage directory escapes the storage root");
        }

        byte[] header = stream.readNBytes(signature.length);
        if (!Arrays.equals(header, signature)) {
            throw new BusinessException(400, invalidCode, "Invalid file signature");
        }

        String relativePath = directory + "/" + id + extension;
        Path temporary = Files.createTempFile(directoryPath, ".upload-", ".tmp");
        MessageDigest digest = sha256();
        long size = header.length;
        try {
            try (var output = Files.newOutputStream(temporary)) {
                checkSize(size);
                output.write(header);
                digest.update(header);
                byte[] buffer = new byte[8192];
                int count;
                while ((count = stream.read(buffer)) != -1) {
                    size += count;
                    checkSize(size);
                    output.write(buffer, 0, count);
                    digest.update(buffer, 0, count);
                }
            }
            Files.move(temporary, directoryPath.resolve(id + extension));
            return new StoredUpload(id, relativePath, displayName(originalName, id + extension),
                    HexFormat.of().formatHex(digest.digest()), size);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private void checkSize(long size) {
        if (size > maxUploadBytes) {
            throw new BusinessException(413, "FILE_TOO_LARGE", "File exceeds the upload size limit");
        }
    }

    @Override
    public Path resolve(String relativePath) throws IOException {
        Path path = checkedPath(relativePath).toRealPath();
        if (!path.startsWith(root.toRealPath()) || !Files.isRegularFile(path)) {
            throw new IOException("Invalid stored file");
        }
        return path;
    }

    @Override
    public Optional<StoredAsset> resolve(AssetFile file) throws IOException {
        if (!"image/png".equals(file.mimeType()) && !"image/jpeg".equals(file.mimeType())) {
            return Optional.empty();
        }
        try {
            return Optional.of(new StoredAsset(resolve(file.relativePath()), file.mimeType()));
        } catch (NoSuchFileException missing) {
            return Optional.empty();
        }
    }

    @Override
    public void deleteUncommitted(StoredUpload upload) throws IOException {
        try {
            resolve(upload.path());
            Files.deleteIfExists(checkedPath(upload.path()));
        } catch (NoSuchFileException missing) {
            // The file has already been removed.
        }
    }

    private Path checkedPath(String relativePath) throws IOException {
        try {
            Path relative = Path.of(relativePath);
            Path path = root.resolve(relative).normalize();
            if (!relative.isAbsolute() && path.startsWith(root) && !path.equals(root)) {
                return path;
            }
        } catch (InvalidPathException invalid) {
            throw new IOException("Invalid stored file path", invalid);
        }
        throw new IOException("Stored file path escapes the storage root");
    }

    private static String displayName(String originalName, String fallback) {
        if (originalName == null) {
            return fallback;
        }
        String name = originalName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").strip();
        if (name.isEmpty()) {
            return fallback;
        }
        int length = Math.min(name.codePointCount(0, name.length()), 180);
        return name.substring(0, name.offsetByCodePoints(0, length));
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
