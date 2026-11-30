package com.lzh.models.interview;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 锁定豆包 TTS V3 鉴权、音色参数和分片音频合并合同。 */
class DoubaoTtsClientTest {
    private HttpServer server;
    private ExecutorService executor;

    @AfterEach
    void close() {
        if (server != null) server.stop(0);
        if (executor != null) executor.shutdownNow();
    }

    @Test
    void synthesizesMp3WithConfiguredSpeakerAndMergesChunks() throws Exception {
        AtomicReference<String> apiKey = new AtomicReference<>();
        AtomicReference<String> resourceId = new AtomicReference<>();
        AtomicReference<String> requestBody = new AtomicReference<>();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/tts", exchange -> {
            apiKey.set(exchange.getRequestHeaders().getFirst("X-Api-Key"));
            resourceId.set(exchange.getRequestHeaders().getFirst("X-Api-Resource-Id"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String first = Base64.getEncoder().encodeToString(new byte[] {1, 2});
            String second = Base64.getEncoder().encodeToString(new byte[] {3, 4});
            byte[] response = ("{\"code\":0,\"message\":\"OK\",\"data\":\"" + first + "\"}\n"
                    + "{\"code\":0,\"message\":\"OK\",\"data\":\"" + second + "\"}\n"
                    + "{\"code\":20000000,\"message\":\"OK\"}\n")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        executor = Executors.newFixedThreadPool(2);
        DoubaoTtsProperties properties = new DoubaoTtsProperties();
        properties.setEnabled(true);
        properties.setEndpoint("http://127.0.0.1:" + server.getAddress().getPort() + "/tts");
        properties.setResourceId("seed-tts-2.0");
        properties.setSpeaker("zh_female_tiexinnvsheng_uranus_bigtts");
        RecordingAsrProperties asr = new RecordingAsrProperties();
        asr.setApiKey("shared-api-key");
        DoubaoTtsClient client = new DoubaoTtsClient(properties, asr, executor);

        byte[] audio = client.synthesize("请介绍一下你自己");

        assertArrayEquals(new byte[] {1, 2, 3, 4}, audio);
        assertEquals("shared-api-key", apiKey.get());
        assertEquals("seed-tts-2.0", resourceId.get());
        assertTrue(requestBody.get().contains("zh_female_tiexinnvsheng_uranus_bigtts"));
        assertTrue(requestBody.get().contains("请介绍一下你自己"));
    }
}
