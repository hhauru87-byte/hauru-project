package com.lzh.models.interview;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.Executor;

/** 封装豆包语音合成 2.0 单向流式 HTTP 协议，并把音频分片合并成可播放的 MP3。 */
@Component
public class DoubaoTtsClient {
    private final DoubaoTtsProperties properties;
    private final RecordingAsrProperties asrProperties;
    private final HttpClient client;

    public DoubaoTtsClient(DoubaoTtsProperties properties, RecordingAsrProperties asrProperties,
            @Qualifier("aiChatExecutor") Executor executor) {
        this.properties = properties;
        this.asrProperties = asrProperties;
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).executor(executor).build();
    }

    public boolean configured() {
        return properties.isEnabled() && StringUtils.hasText(apiKey())
                && StringUtils.hasText(properties.getEndpoint())
                && StringUtils.hasText(properties.getResourceId())
                && StringUtils.hasText(properties.getSpeaker());
    }

    public byte[] synthesize(String text) {
        if (!configured()) throw new IllegalStateException("豆包语音合成尚未配置");
        if (!StringUtils.hasText(text)) throw new IllegalArgumentException("朗读文本不能为空");

        JSONObject body = JSONObject.of("req_params", JSONObject.of(
                "text", text.trim(),
                "speaker", properties.getSpeaker(),
                "audio_params", JSONObject.of("format", "mp3", "sample_rate", 24000)));
        HttpRequest request = HttpRequest.newBuilder(URI.create(properties.getEndpoint()))
                .timeout(Duration.ofSeconds(properties.getRequestTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("X-Api-Key", apiKey())
                .header("X-Api-Resource-Id", properties.getResourceId())
                .header("X-Api-Request-Id", UUID.randomUUID().toString())
                .POST(HttpRequest.BodyPublishers.ofString(body.toJSONString(), StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("语音合成HTTP异常：" + response.statusCode());
            }
            byte[] audio = decodeChunks(response.body());
            if (audio.length == 0) throw new IllegalStateException("语音合成未返回音频数据");
            return audio;
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("语音合成调用被中断", error);
        } catch (IOException error) {
            throw new IllegalStateException("语音合成服务暂时不可用", error);
        }
    }

    private byte[] decodeChunks(String responseBody) throws IOException {
        ByteArrayOutputStream audio = new ByteArrayOutputStream();
        for (String rawLine : responseBody.split("\\R")) {
            String line = rawLine.trim();
            if (line.isEmpty()) continue;
            if (line.startsWith("data:")) line = line.substring(5).trim();
            JSONObject chunk = JSON.parseObject(line);
            Integer code = chunk.getInteger("code");
            // 音频分片使用 0，流结束帧使用 20000000；两者都表示成功。
            if (code != null && code != 0 && code != 20000000) {
                String message = chunk.getString("message");
                throw new IllegalStateException("语音合成失败：" + (StringUtils.hasText(message) ? message : code));
            }
            String data = chunk.getString("data");
            if (StringUtils.hasText(data)) audio.write(Base64.getDecoder().decode(data));
        }
        return audio.toByteArray();
    }

    private String apiKey() {
        return StringUtils.hasText(properties.getApiKey()) ? properties.getApiKey() : asrProperties.getApiKey();
    }
}
