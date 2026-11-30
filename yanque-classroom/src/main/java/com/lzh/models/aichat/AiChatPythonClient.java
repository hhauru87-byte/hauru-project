package com.lzh.models.aichat;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Iterator;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.stream.Stream;

/**
 * Java 调用 Python FastAPI 的 HTTP 客户端。
 *
 * <p>非流式接口读取完整 JSON；流式接口逐行读取 Python 返回的 SSE 事件。</p>
 */
@Component
public class AiChatPythonClient {

    private final AiChatPythonProperties properties;
    private final HttpClient httpClient;

    public AiChatPythonClient(AiChatPythonProperties properties,
                              @Qualifier("aiChatExecutor") Executor executor) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()))
                .executor(executor)
                .build();
    }

    /**
     * 调用 Python 非流式接口并取得完整回答。
     *
     * @param request 当前问题和历史消息
     * @return Python 返回的完整 AI 回答
     */
    public AiChatModels.PythonChatRes chat(AiChatModels.PythonChatReq request) {
        HttpRequest httpRequest = buildPostRequest("/api/ai-chat", request);
        try {
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw BusinessException.of(CommonCode.AI_CHAT_SERVICE_UNAVAILABLE);
            }
            AiChatModels.PythonChatRes result = JSON.parseObject(response.body(),
                    AiChatModels.PythonChatRes.class);
            if (result == null || !StringUtils.hasText(result.getAnswer())) {
                throw BusinessException.of(CommonCode.AI_CHAT_SERVICE_UNAVAILABLE);
            }
            return result;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw BusinessException.of(CommonCode.AI_CHAT_SERVICE_UNAVAILABLE);
        } catch (IOException | RuntimeException exception) {
            if (exception instanceof BusinessException businessException) {
                throw businessException;
            }
            throw BusinessException.of(CommonCode.AI_CHAT_SERVICE_UNAVAILABLE);
        }
    }

    /**
     * 异步调用 Python 流式接口，并把每个 SSE 事件交给监听器。
     *
     * @param request 当前问题和历史消息
     * @param listener Python SSE 事件监听器
     */
    public void streamChat(AiChatModels.PythonChatReq request, StreamListener listener) {
        HttpRequest httpRequest = buildPostRequest("/api/ai-chat/stream", request);
        httpClient.sendAsync(httpRequest, HttpResponse.BodyHandlers.ofLines())
                .thenAccept(response -> readStreamResponse(response, listener))
                .exceptionally(exception -> {
                    Throwable cause = exception instanceof CompletionException && exception.getCause() != null
                            ? exception.getCause() : exception;
                    listener.onError(
                            cause instanceof RejectedExecutionException
                                    ? "SYSTEM_BUSY" : "NETWORK_ERROR",
                            cause instanceof RejectedExecutionException
                                    ? CommonCode.AI_CHAT_SYSTEM_BUSY.getMessage()
                                    : "网络连接异常，请稍后重试");
                    return null;
                });
    }

    /**
     * 异步写入已经成功落库的 DIRECT 回答。
     *
     * <p>缓存是性能优化，失败不能改变主业务的成功状态，因此这里不抛出异常。</p>
     */
    public void storeSemanticCache(AiChatModels.PythonSemanticCacheReq request) {
        try {
            httpClient.sendAsync(
                    buildPostRequest("/api/ai-chat/semantic-cache", request),
                    HttpResponse.BodyHandlers.discarding());
        } catch (RuntimeException ignored) {
            // Python 暂时不可用时跳过缓存，下次问题仍可正常调用模型。
        }
    }

    /**
     * 读取 Python 返回的 SSE 文本，并按事件名称分发。
     *
     * @param response Python HTTP 响应
     * @param listener 事件监听器
     */
    private void readStreamResponse(HttpResponse<Stream<String>> response, StreamListener listener) {
        if (response.statusCode() != 200) {
            listener.onError("MODEL_ERROR", "AI服务响应异常，请稍后重试");
            return;
        }
        try (Stream<String> lines = response.body()) {
            Iterator<String> iterator = lines.iterator();
            String eventName = "";
            while (iterator.hasNext()) {
                String line = iterator.next();
                if (line.startsWith("event:")) {
                    eventName = line.substring("event:".length()).trim();
                } else if (line.startsWith("data:")) {
                    String data = line.substring("data:".length()).trim();
                    dispatchEvent(eventName, data, listener);
                } else if (line.isBlank()) {
                    eventName = "";
                }
            }
        } catch (RuntimeException exception) {
            listener.onError("NETWORK_ERROR", "网络连接异常，请稍后重试");
        }
    }

    /**
     * 解析一个 Python SSE 事件。
     *
     * @param eventName 事件名称
     * @param data JSON 数据
     * @param listener 事件监听器
     */
    void dispatchEvent(String eventName, String data, StreamListener listener) {
        JSONObject json = JSON.parseObject(data);
        if ("message_start".equals(eventName)) {
            listener.onStart(json.getString("model"));
        } else if ("route".equals(eventName)) {
            listener.onRoute(json.getString("mode"));
        } else if ("reference".equals(eventName)) {
            listener.onReference(json.toJavaObject(AiChatModels.ReferenceVo.class));
        } else if ("chunk".equals(eventName)) {
            listener.onChunk(json.getString("content"));
        } else if ("heartbeat".equals(eventName)) {
            listener.onHeartbeat();
        } else if ("done".equals(eventName)) {
            listener.onDone(json.getString("model"), json.getInteger("tokens"),
                    json.getString("mode"));
        } else if ("error".equals(eventName)) {
            listener.onError(json.getString("code"), json.getString("message"));
        }
    }

    /**
     * 创建调用 Python 的 POST 请求。
     *
     * @param path Python 接口路径
     * @param body 请求对象
     * @return 可以直接发送的 HTTP 请求
     */
    private HttpRequest buildPostRequest(String path, Object body) {
        String baseUrl = properties.getPythonBaseUrl();
        if (!StringUtils.hasText(baseUrl)) {
            throw BusinessException.of(CommonCode.AI_CHAT_SERVICE_UNAVAILABLE);
        }
        String normalizedBaseUrl = baseUrl.endsWith("/")
                ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(normalizedBaseUrl + path))
                .timeout(Duration.ofSeconds(properties.getRequestTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("Accept", "text/event-stream, application/json");
        if (StringUtils.hasText(properties.getInternalToken())) {
            builder.header("X-Internal-Token", properties.getInternalToken());
        }
        return builder.POST(HttpRequest.BodyPublishers.ofString(
                        JSON.toJSONString(body), StandardCharsets.UTF_8))
                .build();
    }

    /** Python 流式响应事件监听器。 */
    public interface StreamListener {
        /** Python 已开始生成回答。 */
        void onStart(String model);

        /** Python 已确定最终回答路径。 */
        default void onRoute(String mode) {
        }

        /** 收到一条真正参与生成的知识引用。 */
        default void onReference(AiChatModels.ReferenceVo reference) {
        }

        /** 收到一小段 AI 回答。 */
        void onChunk(String content);

        /** AI 回答已经完整生成。 */
        void onDone(String model, Integer tokens, String mode);

        /** 心跳只用于维持和观测连接，不写入回答正文。 */
        default void onHeartbeat() {
        }

        /** Python 服务或模型调用失败。 */
        void onError(String message);

        /** Python 返回稳定错误码时优先走该重载；旧监听器仍可只实现 message。 */
        default void onError(String errorCode, String message) {
            onError(message);
        }
    }
}
