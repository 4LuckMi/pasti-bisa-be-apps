package com.pasti_bisa.backend.modules.content.adapter.out.storage;

import java.net.URI;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

@Configuration
class StorageConfiguration {
    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(name = "pastisiap.storage.s3.enabled", havingValue = "true")
    S3Client storageS3Client(@Value("${pastisiap.storage.s3.endpoint}") URI endpoint,
                             @Value("${pastisiap.storage.s3.region}") String region,
                             @Value("${pastisiap.storage.s3.access-key}") String accessKey,
                             @Value("${pastisiap.storage.s3.secret-key}") String secretKey,
                             @Value("${pastisiap.storage.s3.path-style:true}") boolean pathStyle,
                             @Value("${pastisiap.storage.s3.connect-timeout:PT5S}") Duration connectTimeout,
                             @Value("${pastisiap.storage.s3.request-timeout:PT30S}") Duration requestTimeout,
                             @Value("${pastisiap.storage.s3.max-attempts:3}") int maxAttempts) {
        if (accessKey.isBlank() || secretKey.isBlank()) {
            throw new IllegalStateException("S3 access key and secret key are required");
        }
        return S3Client.builder()
                .endpointOverride(endpoint)
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(pathStyle)
                        .chunkedEncodingEnabled(false).build())
                .httpClient(UrlConnectionHttpClient.builder()
                        .connectionTimeout(connectTimeout)
                        .socketTimeout(requestTimeout)
                        .build())
                .overrideConfiguration(ClientOverrideConfiguration.builder()
                        .apiCallTimeout(requestTimeout)
                        .retryStrategy(StandardRetryStrategy.builder()
                                .maxAttempts(Math.max(1, maxAttempts))
                                .build())
                        .build())
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "pastisiap.storage.s3.enabled", havingValue = "true")
    S3ImportFileStorage s3ImportFileStorage(S3Client storageS3Client,
                                            @Value("${pastisiap.storage.s3.bucket}") String bucket,
                                            @Value("${pastisiap.storage.s3.prefix}") String prefix) {
        return new S3ImportFileStorage(storageS3Client, bucket, prefix);
    }
}
