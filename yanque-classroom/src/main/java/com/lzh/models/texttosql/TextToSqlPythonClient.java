package com.lzh.models.texttosql;

import com.alibaba.fastjson2.JSON;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.aichat.AiChatPythonProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Java 调用 Python Text-to-SQL 接口的同步客户端。 */
@Component
public class TextToSqlPythonClient {
    private final AiChatPythonProperties properties;
    private final HttpClient httpClient;

    public TextToSqlPythonClient(AiChatPythonProperties properties) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()))
                .build();
    }

    /** 把管理端自然语言问题交给 Python 完成生成、查询和分析。 */
    public TextToSqlModels.RouteResponse route(TextToSqlModels.RouteRequest request) {
        return post("/api/text-to-sql/route", request);
    }

    /** 沿用 Python LangGraph thread_id 继续等待澄清的分析。 */
    public TextToSqlModels.RouteResponse continueRoute(TextToSqlOperationsModels.ContinueRequest request) {
        return post("/api/text-to-sql/continue", request);
    }

    private TextToSqlModels.RouteResponse post(String path, Object body) {
        String baseUrl = properties.getPythonBaseUrl();
        if (!StringUtils.hasText(baseUrl)) {
            throw BusinessException.of(CommonCode.AI_CHAT_SERVICE_UNAVAILABLE);
        }
        String normalizedBaseUrl = baseUrl.endsWith("/")
                ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(normalizedBaseUrl + path))
                .timeout(Duration.ofSeconds(properties.getRequestTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        JSON.toJSONString(body), StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<String> response = httpClient.send(
                    httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw BusinessException.of(CommonCode.AI_CHAT_SERVICE_UNAVAILABLE,
                        "Text-to-SQL服务响应异常");
            }
            TextToSqlModels.RouteResponse result = JSON.parseObject(
                    response.body(), TextToSqlModels.RouteResponse.class);
            if (result == null || !StringUtils.hasText(result.finalAnswer())) {
                throw BusinessException.of(CommonCode.AI_CHAT_SERVICE_UNAVAILABLE,
                        "Text-to-SQL服务没有返回分析结果");
            }
            return result;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw BusinessException.of(CommonCode.AI_CHAT_SERVICE_UNAVAILABLE);
        } catch (IOException | RuntimeException exception) {
            if (exception instanceof BusinessException businessException) throw businessException;
            throw BusinessException.of(CommonCode.AI_CHAT_SERVICE_UNAVAILABLE);
        }
    }
}
