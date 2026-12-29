package com.pasti_bisa.backend.modules.content.adapter.out.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

class S3ImportFileStorageTests {
    @TempDir Path temporaryDirectory;
    private HttpServer server;
    private S3Client client;

    @AfterEach
    void closeResources() {
        if (client != null) client.close();
        if (server != null) server.stop(0);
    }

    @Test
    void putReadMaterializeAndDeleteStayInsideConfiguredPrefix() throws Exception {
        Map<String,byte[]> objects=new ConcurrentHashMap<>();
        server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/",exchange->handle(exchange,objects));
        server.start();
        client=S3Client.builder()
                .endpointOverride(URI.create("http://127.0.0.1:"+server.getAddress().getPort()))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("access","secret")))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).chunkedEncodingEnabled(false).build())
                .httpClient(UrlConnectionHttpClient.create())
                .build();
        var storage=new S3ImportFileStorage(client,"bucket","question-bank");
        Path source=temporaryDirectory.resolve("source.pdf");
        byte[] payload="%PDF-1.7 object storage".getBytes(StandardCharsets.US_ASCII);
        Files.write(source,payload);

        String key=storage.put(source,"imports/file.pdf","application/pdf");

        assertThat(key).isEqualTo("question-bank/imports/file.pdf");
        assertThat(objects.get("/bucket/"+key)).isEqualTo(payload);
        try(var stream=storage.open(key)) { assertThat(stream.readAllBytes()).isEqualTo(payload); }
        Path materialized;
        try(var file=storage.materialize(key)) {
            materialized=file.path();
            assertThat(Files.readAllBytes(materialized)).isEqualTo(payload);
        }
        assertThat(materialized).doesNotExist();

        storage.delete(key);
        assertThatThrownBy(()->storage.open(key)).isInstanceOf(NoSuchFileException.class);
        assertThatThrownBy(()->storage.open("other-prefix/file.pdf")).isInstanceOf(java.io.IOException.class);
    }

    private static void handle(HttpExchange exchange,Map<String,byte[]> objects) throws java.io.IOException {
        String path=exchange.getRequestURI().getPath();
        switch(exchange.getRequestMethod()) {
            case "PUT" -> {
                objects.put(path,exchange.getRequestBody().readAllBytes());
                exchange.getResponseHeaders().add("ETag","\"test-etag\"");
                exchange.sendResponseHeaders(200,-1);
            }
            case "GET" -> {
                byte[] value=objects.get(path);
                if(value==null) {
                    byte[] error=("<Error><Code>NoSuchKey</Code><Message>missing</Message><Key>"+path+"</Key><RequestId>1</RequestId></Error>").getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add("Content-Type","application/xml");
                    exchange.sendResponseHeaders(404,error.length);
                    exchange.getResponseBody().write(error);
                } else {
                    exchange.getResponseHeaders().add("Content-Type","application/octet-stream");
                    exchange.sendResponseHeaders(200,value.length);
                    exchange.getResponseBody().write(value);
                }
            }
            case "DELETE" -> {
                objects.remove(path);
                exchange.sendResponseHeaders(204,-1);
            }
            default -> exchange.sendResponseHeaders(405,-1);
        }
        exchange.close();
    }
}
