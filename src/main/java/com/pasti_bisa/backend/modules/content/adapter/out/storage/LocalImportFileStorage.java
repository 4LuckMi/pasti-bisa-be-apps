package com.pasti_bisa.backend.modules.content.adapter.out.storage;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.pasti_bisa.backend.modules.content.application.ImportFileStorage;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.StoredUpload;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Component
public class LocalImportFileStorage implements ImportFileStorage {
    private static final byte[] PDF_HEADER = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] ZIP_HEADER = {'P', 'K', 3, 4};
    private final Path root;
    private final long maxBytes;

    public LocalImportFileStorage(@Value("${pastisiap.storage.root}") String root,
            @Value("${pastisiap.storage.max-upload-bytes}") long maxBytes) {
        this.root = Path.of(root).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
    }

    @Override
    public StoredUpload store(InputStream stream, String originalName) throws IOException {
        Path directory = directory("imports");
        byte[] header = stream.readNBytes(PDF_HEADER.length);
        if (!Arrays.equals(header, PDF_HEADER)) {
            throw new BusinessException(400, "INVALID_PDF", "Upload a PDF file");
        }
        return save(directory, "imports", UUID.randomUUID(), ".pdf", stream, header, originalName);
    }

    @Override
    public StoredUpload storeWorkbook(InputStream stream, String originalName) throws IOException {
        Path directory = directory("workbooks");
        byte[] header = stream.readNBytes(ZIP_HEADER.length);
        if (!Arrays.equals(header, ZIP_HEADER)) {
            throw new BusinessException(400, "INVALID_WORKBOOK", "Upload an XLSX or XLSM workbook");
        }
        String extension = fileName(originalName).toLowerCase(Locale.ROOT).endsWith(".xlsm") ? ".xlsm" : ".xlsx";
        return save(directory, "workbooks", UUID.randomUUID(), extension, stream, header, originalName);
    }

    @Override
    public StoredUpload storeImage(UUID id, byte[] bytes, String mime) throws IOException {
        String extension = switch (mime) {
            case "image/png" -> ".png";
            case "image/jpeg" -> ".jpg";
            default -> throw new BusinessException(400, "INVALID_QUESTION_IMAGE", "Image must be PNG or JPEG");
        };
        return save(directory("images"), "images", id, extension, new ByteArrayInputStream(bytes), new byte[0], id + extension);
    }

    private Path directory(String name) throws IOException {
        Path directory = Files.createDirectories(root.resolve(name)).toRealPath();
        if (!directory.startsWith(root.toRealPath())) {
            throw new IOException("Storage directory is outside the configured root");
        }
        return directory;
    }

    private StoredUpload save(Path directory, String folder, UUID id, String extension, InputStream stream,
            byte[] prefix, String originalName) throws IOException {
        var digest = sha256();
        var path = directory.resolve(id + extension);
        long size = prefix.length;
        boolean created = false;
        try {
            try (var output = Files.newOutputStream(path, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                created = true;
                checkSize(size);
                output.write(prefix);
                digest.update(prefix);
                byte[] buffer = new byte[8192];
                int count;
                while ((count = stream.read(buffer)) != -1) {
                    size += count;
                    checkSize(size);
                    output.write(buffer, 0, count);
                    digest.update(buffer, 0, count);
                }
            }
        } catch (IOException | RuntimeException failure) {
            if (created) {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException cleanup) {
                    failure.addSuppressed(cleanup);
                }
            }
            throw failure;
        }
        return new StoredUpload(id, folder + "/" + path.getFileName(), fileName(originalName),
            HexFormat.of().formatHex(digest.digest()), size);
    }

    private void checkSize(long size) {
        if (size > maxBytes) {
            throw new BusinessException(413, "FILE_TOO_LARGE", "Upload exceeds the storage limit");
        }
    }

    @Override
    public Path resolve(String relativePath) throws IOException {
        Path path = root.resolve(relativePath).normalize();
        if (!path.startsWith(root)) {
            throw new IOException("File is outside the configured storage root");
        }
        Path real = path.toRealPath();
        if (!real.startsWith(root.toRealPath()) || !Files.isRegularFile(real)) {
            throw new IOException("File is outside the configured storage root or unavailable");
        }
        return real;
    }

    @Override
    public void deleteUncommitted(StoredUpload upload) throws IOException {
        try {
            Files.deleteIfExists(resolve(upload.path()));
        } catch (java.nio.file.NoSuchFileException ignored) {
            // Another cleanup may have removed the file.
        }
    }

    private static String fileName(String source) {
        if (source == null || source.isBlank()) {
            return "upload";
        }
        String normalized = source.replace((char) 92, '/');
        return normalized.substring(normalized.lastIndexOf('/') + 1);
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
