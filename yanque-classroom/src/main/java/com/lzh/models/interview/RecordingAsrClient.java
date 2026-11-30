package com.lzh.models.interview;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.Executor;

/** 只封装豆包录音文件识别标准版 submit/query 协议，不承担业务状态变更。 */
@Component
public class RecordingAsrClient {
    public static final String SUCCESS = "20000000";
    public static final String PROCESSING = "20000001";
    public static final String QUEUED = "20000002";

    private final RecordingAsrProperties properties;
    private final HttpClient client;

    public RecordingAsrClient(RecordingAsrProperties properties,
            @Qualifier("aiChatExecutor") Executor executor) {
        this.properties = properties;
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).executor(executor).build();
    }

    public void submit(String taskId, String audioUrl) {
        requireConfigured();
        JSONObject body = JSONObject.of(
                "user", Map.of("uid", taskId),
                "audio", Map.of("url", audioUrl),
                "request", Map.of(
                        "model_name", "bigmodel",
                        "enable_itn", true,
                        "enable_punc", true,
                        "enable_ddc", true,
                        "show_utterances", true,
                        "enable_speaker_info", true,
                        "ssd_version", "200",
                        "ssd_mode", 1));
        AsrResponse response = post(properties.getSubmitUrl(), taskId, body.toJSONString(), true);
        if (!SUCCESS.equals(response.statusCode())) {
            throw new IllegalStateException("录音转写任务提交失败：" + response.safeMessage());
        }
    }

    public AsrResponse query(String taskId) {
        requireConfigured();
        return post(properties.getQueryUrl(), taskId, "{}", false);
    }

    public boolean configured() {
        return properties.isEnabled() && StringUtils.hasText(properties.getApiKey())
                && StringUtils.hasText(properties.getSubmitUrl()) && StringUtils.hasText(properties.getQueryUrl())
                && StringUtils.hasText(properties.getResourceId());
    }

    private AsrResponse post(String url, String taskId, String json, boolean sequence) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .header("X-Api-Key", properties.getApiKey())
                .header("X-Api-Resource-Id", properties.getResourceId())
                .header("X-Api-Request-Id", taskId);
        if (sequence) request.header("X-Api-Sequence", "-1");
        try {
            HttpResponse<String> response = client.send(request.POST(HttpRequest.BodyPublishers.ofString(
                    json, StandardCharsets.UTF_8)).build(), HttpResponse.BodyHandlers.ofString());
            String status = response.headers().firstValue("X-Api-Status-Code").orElse("");
            String message = response.headers().firstValue("X-Api-Message").orElse("");
            String logId = response.headers().firstValue("X-Tt-Logid").orElse("");
            JSONObject body = StringUtils.hasText(response.body()) ? JSON.parseObject(response.body()) : new JSONObject();
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("录音识别HTTP异常：" + response.statusCode());
            }
            return new AsrResponse(status, message, logId, body);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("录音识别调用被中断", error);
        } catch (IOException error) {
            throw new IllegalStateException("录音识别服务暂时不可用", error);
        }
    }

    private void requireConfigured() {
        if (!configured()) throw new IllegalStateException("豆包录音文件识别尚未配置");
    }

    public record AsrResponse(String statusCode, String message, String logId, JSONObject body) {
        public boolean pending() { return PROCESSING.equals(statusCode) || QUEUED.equals(statusCode); }
        public boolean success() { return SUCCESS.equals(statusCode); }
        public String safeMessage() {
            return StringUtils.hasText(message) ? message : "状态码 " + statusCode;
        }
    }
}
