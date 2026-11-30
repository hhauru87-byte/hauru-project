package com.lzh.models.interview;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 锁定新版 API Key 鉴权、Resource ID 与 submit/query 任务 ID 合同。 */
class RecordingAsrClientTest {
    private HttpServer server;
    private ExecutorService executor;

    @AfterEach
    void close() {
        if (server != null) server.stop(0);
        if (executor != null) executor.shutdownNow();
    }

    @Test
    void submitsAndQueriesWithNewConsoleApiKeyHeaders() throws Exception {
        AtomicReference<String> submitApiKey = new AtomicReference<>();
        AtomicReference<String> submitResource = new AtomicReference<>();
        AtomicReference<String> queryTaskId = new AtomicReference<>();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/submit", exchange -> {
            submitApiKey.set(exchange.getRequestHeaders().getFirst("X-Api-Key"));
            submitResource.set(exchange.getRequestHeaders().getFirst("X-Api-Resource-Id"));
            exchange.getResponseHeaders().add("X-Api-Status-Code", "20000000");
            exchange.sendResponseHeaders(200, 0);
            exchange.close();
        });
        server.createContext("/query", exchange -> {
            queryTaskId.set(exchange.getRequestHeaders().getFirst("X-Api-Request-Id"));
            exchange.getResponseHeaders().add("X-Api-Status-Code", "20000001");
            byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        executor = Executors.newFixedThreadPool(2);
        RecordingAsrProperties properties = new RecordingAsrProperties();
        properties.setEnabled(true);
        properties.setApiKey("test-api-key");
        properties.setResourceId("volc.seedasr.auc");
        properties.setSubmitUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/submit");
        properties.setQueryUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/query");
        RecordingAsrClient client = new RecordingAsrClient(properties, executor);

        client.submit("task-1", "https://example.test/interview.mp3");
        RecordingAsrClient.AsrResponse result = client.query("task-1");

        assertEquals("test-api-key", submitApiKey.get());
        assertEquals("volc.seedasr.auc", submitResource.get());
        assertEquals("task-1", queryTaskId.get());
        assertTrue(result.pending());
    }
}
