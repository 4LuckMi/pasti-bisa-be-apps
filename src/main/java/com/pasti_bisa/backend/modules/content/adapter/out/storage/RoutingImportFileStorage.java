package com.pasti_bisa.backend.modules.content.adapter.out.storage;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import io.micrometer.core.instrument.MeterRegistry;
import com.pasti_bisa.backend.modules.content.application.ImportFileStorage;
import com.pasti_bisa.backend.modules.content.application.MaterializedFile;
import com.pasti_bisa.backend.modules.content.application.StorageProvider;
import com.pasti_bisa.backend.modules.content.application.StoredFileLocation;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.StoredUpload;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Component
public class RoutingImportFileStorage implements ImportFileStorage {
    private static final Logger log = LoggerFactory.getLogger(RoutingImportFileStorage.class);
    private static final byte[] PDF_HEADER = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] ZIP_HEADER = {'P', 'K', 3, 4};

    private final StorageProvider writeProvider;
    private final LocalImportFileStorage local;
    private final S3ImportFileStorage s3;
    private final StorageMetrics metrics;
    private final long maxUploadBytes;

    @Autowired
    public RoutingImportFileStorage(@Value("${pastisiap.storage.provider:LOCAL}") String writeProvider,
                                    @Value("${pastisiap.storage.max-upload-bytes}") long maxUploadBytes,
                                    LocalImportFileStorage local,
                                    ObjectProvider<S3ImportFileStorage> s3,
                                    StorageMetrics metrics) {
        this.writeProvider = StorageProvider.parse(writeProvider);
        this.maxUploadBytes = maxUploadBytes;
        this.local = local;
        this.s3 = s3.getIfAvailable();
        this.metrics = metrics;
        if (this.writeProvider == StorageProvider.S3 && this.s3 == null) {
            throw new IllegalStateException("S3 storage provider requires pastisiap.storage.s3.enabled=true");
        }
    }

    public RoutingImportFileStorage(String writeProvider, long maxUploadBytes, LocalImportFileStorage local,
                                    S3ImportFileStorage s3, MeterRegistry registry) {
        this.writeProvider = StorageProvider.parse(writeProvider);
        this.maxUploadBytes = maxUploadBytes;
        this.local = local;
        this.s3 = s3;
        this.metrics = new StorageMetrics(registry);
        if (this.writeProvider == StorageProvider.S3 && this.s3 == null) {
            throw new IllegalStateException("S3 storage provider requires S3 configuration");
        }
    }

    @Override
    public StoredUpload store(InputStream stream, String originalName) throws IOException {
        return save(stream, UUID.randomUUID(), "imports", ".pdf", originalName, PDF_HEADER,
                "INVALID_PDF", "application/pdf");
    }

    @Override
    public StoredUpload storeWorkbook(InputStream stream, String originalName) throws IOException {
        String name = displayName(originalName, "workbook.xlsx");
        boolean macro = name.toLowerCase(Locale.ROOT).endsWith(".xlsm");
        return save(stream, UUID.randomUUID(), "workbooks", macro ? ".xlsm" : ".xlsx", name, ZIP_HEADER,
                "INVALID_WORKBOOK", macro ? "application/vnd.ms-excel.sheet.macroEnabled.12"
                        : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    @Override
    public StoredUpload storeImage(UUID id, byte[] bytes, String mime) throws IOException {
        String extension = switch (mime) {
            case "image/png" -> ".png";
            case "image/jpeg" -> ".jpg";
            default -> throw new BusinessException(400, "IMAGE_FORMAT", "Only PNG/JPEG images are supported");
        };
        return save(new ByteArrayInputStream(bytes), id, "images", extension, id + extension, new byte[0],
                "INVALID_IMAGE", mime);
    }

    @Override
    public MaterializedFile materialize(StoredFileLocation file) throws IOException {
        long startedAt = System.nanoTime();
        MaterializedFile materialized = null;
        try {
            materialized = backend(file.provider()).materialize(file.path());
            metrics.record(file.provider(), "materialize", "success", startedAt, Files.size(materialized.path()));
            return materialized;
        } catch (IOException | RuntimeException exception) {
            if (materialized != null) {
                try { materialized.close(); }
                catch (IOException cleanup) { exception.addSuppressed(cleanup); }
            }
            recordFailure(file.provider(), "materialize", startedAt, exception);
            throw exception;
        }
    }

    @Override
    public InputStream open(StoredFileLocation file) throws IOException {
        long startedAt = System.nanoTime();
        try {
            return new ObservedInputStream(backend(file.provider()).open(file.path()), file.provider(), startedAt);
        } catch (IOException | RuntimeException exception) {
            recordFailure(file.provider(), "get", startedAt, exception);
            throw exception;
        }
    }

    @Override
    public void deleteUncommitted(StoredUpload upload) throws IOException {
        observe(upload.provider(), "delete", upload.size(), () -> {
            backend(upload.provider()).delete(upload.path());
            return null;
        });
    }

    private StoredUpload save(InputStream stream, UUID id, String directory, String extension,
                              String originalName, byte[] signature, String invalidCode, String contentType)
            throws IOException {
        Path temporary = Files.createTempFile("pastisiap-upload-", ".tmp");
        MessageDigest digest = sha256();
        long size = 0;
        try {
            byte[] header = stream.readNBytes(signature.length);
            if (!Arrays.equals(header, signature)) {
                throw new BusinessException(400, invalidCode, "Invalid file signature");
            }
            try (var output = Files.newOutputStream(temporary)) {
                size = header.length;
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
            StorageBackend backend = backend(writeProvider);
            long storedSize = size;
            String path = observe(writeProvider, "put", size,
                    () -> backend.put(temporary, directory + "/" + id + extension, contentType));
            return new StoredUpload(id, writeProvider, path, displayName(originalName, id + extension),
                    HexFormat.of().formatHex(digest.digest()), storedSize);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private StorageBackend backend(StorageProvider provider) throws IOException {
        if (provider == StorageProvider.LOCAL) {
            return local;
        }
        if (s3 != null) {
            return s3;
        }
        throw new IOException("S3 storage is not configured");
    }

    private <T> T observe(StorageProvider provider, String operation, long bytes, IoSupplier<T> action)
            throws IOException {
        long startedAt = System.nanoTime();
        try {
            T result = action.get();
            metrics.record(provider, operation, "success", startedAt, bytes);
            return result;
        } catch (IOException | RuntimeException exception) {
            recordFailure(provider, operation, startedAt, exception);
            throw exception;
        }
    }

    private void recordFailure(StorageProvider provider, String operation, long startedAt, Exception exception) {
        metrics.record(provider, operation, "failure", startedAt, -1);
        log.warn("Storage operation failed provider={} operation={} error={}", provider, operation,
                exception.getClass().getSimpleName());
    }

    private void checkSize(long size) {
        if (size > maxUploadBytes) {
            throw new BusinessException(413, "FILE_TOO_LARGE", "File exceeds the upload size limit");
        }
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

    @FunctionalInterface
    private interface IoSupplier<T> {
        T get() throws IOException;
    }

    private final class ObservedInputStream extends java.io.FilterInputStream {
        private final StorageProvider provider;
        private final long startedAt;
        private long bytes;
        private boolean recorded;

        private ObservedInputStream(InputStream input, StorageProvider provider, long startedAt) {
            super(input);
            this.provider = provider;
            this.startedAt = startedAt;
        }

        @Override
        public int read() throws IOException {
            try {
                int value = super.read();
                if (value >= 0) bytes++;
                else recordSuccess();
                return value;
            } catch (IOException exception) {
                recordReadFailure(exception);
                throw exception;
            }
        }

        @Override
        public int read(byte[] bytes, int offset, int length) throws IOException {
            try {
                int count = super.read(bytes, offset, length);
                if (count >= 0) this.bytes += count;
                else recordSuccess();
                return count;
            } catch (IOException exception) {
                recordReadFailure(exception);
                throw exception;
            }
        }

        @Override
        public void close() throws IOException {
            try {
                super.close();
                recordSuccess();
            } catch (IOException exception) {
                recordReadFailure(exception);
                throw exception;
            }
        }

        private void recordSuccess() {
            if (!recorded) {
                recorded = true;
                metrics.record(provider, "get", "success", startedAt, bytes);
            }
        }

        private void recordReadFailure(IOException exception) {
            if (!recorded) {
                recorded = true;
                recordFailure(provider, "get", startedAt, exception);
            }
        }
    }
}
