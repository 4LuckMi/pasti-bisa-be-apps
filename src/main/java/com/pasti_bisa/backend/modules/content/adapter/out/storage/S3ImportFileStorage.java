package com.pasti_bisa.backend.modules.content.adapter.out.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import com.pasti_bisa.backend.modules.content.application.MaterializedFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

public class S3ImportFileStorage implements StorageBackend {
    private final S3Client client;
    private final String bucket;
    private final String prefix;

    public S3ImportFileStorage(S3Client client, String bucket, String prefix) {
        this.client = client;
        this.bucket = requireValue(bucket, "S3 bucket");
        this.prefix = normalizePrefix(prefix);
    }

    @Override
    public String put(Path source, String logicalPath, String contentType) throws IOException {
        String key = prefix + "/" + checkedRelativePath(logicalPath);
        try {
            client.putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType(contentType).build(),
                    RequestBody.fromFile(source));
            return key;
        } catch (RuntimeException exception) {
            throw storageFailure("put", key, exception);
        }
    }

    @Override
    public MaterializedFile materialize(String storedPath) throws IOException {
        String key = checkedStoredKey(storedPath);
        Path temporary = Files.createTempFile("pastisiap-object-", suffix(key));
        Files.deleteIfExists(temporary);
        try {
            client.getObject(GetObjectRequest.builder().bucket(bucket).key(key).build(),
                    ResponseTransformer.toFile(temporary));
            return MaterializedFile.temporary(temporary);
        } catch (RuntimeException exception) {
            Files.deleteIfExists(temporary);
            throw storageFailure("get", key, exception);
        }
    }

    @Override
    public InputStream open(String storedPath) throws IOException {
        String key = checkedStoredKey(storedPath);
        try {
            ResponseInputStream<GetObjectResponse> response = client.getObject(
                    GetObjectRequest.builder().bucket(bucket).key(key).build());
            return response;
        } catch (RuntimeException exception) {
            throw storageFailure("get", key, exception);
        }
    }

    @Override
    public void delete(String storedPath) throws IOException {
        String key = checkedStoredKey(storedPath);
        try {
            client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
        } catch (RuntimeException exception) {
            throw storageFailure("delete", key, exception);
        }
    }

    void probe() {
        client.listObjectsV2(ListObjectsV2Request.builder().bucket(bucket).prefix(prefix + "/").maxKeys(1).build());
    }

    private String checkedStoredKey(String value) throws IOException {
        String key = checkedRelativePath(value);
        if (!key.startsWith(prefix + "/")) {
            throw new IOException("Stored S3 object is outside the configured prefix");
        }
        return key;
    }

    private static String checkedRelativePath(String value) throws IOException {
        if (value == null || value.isBlank() || value.startsWith("/") || value.startsWith("\\")) {
            throw new IOException("Invalid S3 object key");
        }
        String key = value.replace('\\', '/');
        for (String segment : key.split("/")) {
            if (segment.isBlank() || segment.equals(".") || segment.equals("..")) {
                throw new IOException("Invalid S3 object key");
            }
        }
        return key;
    }

    private static IOException storageFailure(String operation, String key, RuntimeException exception) {
        if (exception instanceof NoSuchKeyException
                || exception instanceof S3Exception s3 && s3.statusCode() == 404) {
            return new NoSuchFileException(key);
        }
        return new IOException("S3 " + operation + " failed", exception);
    }

    private static String normalizePrefix(String value) {
        String prefix = requireValue(value, "S3 prefix").replace('\\', '/');
        while (prefix.startsWith("/")) prefix = prefix.substring(1);
        while (prefix.endsWith("/")) prefix = prefix.substring(0, prefix.length() - 1);
        if (prefix.isBlank() || prefix.contains("../") || prefix.equals("..")) {
            throw new IllegalArgumentException("S3 prefix must isolate application objects");
        }
        return prefix;
    }

    private static String suffix(String key) {
        int slash = key.lastIndexOf('/');
        int dot = key.lastIndexOf('.');
        return dot > slash ? key.substring(dot) : ".tmp";
    }

    private static String requireValue(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value.strip();
    }
}
