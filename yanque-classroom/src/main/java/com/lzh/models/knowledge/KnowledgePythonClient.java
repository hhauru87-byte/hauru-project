package com.lzh.models.knowledge;

import com.alibaba.fastjson2.JSON;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.aichat.AiChatPythonProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Java 调用 Python LlamaIndex 服务的专用 HTTP 客户端。 */
@Component
public class KnowledgePythonClient {
    private final AiChatPythonProperties properties;
    private final HttpClient client;

    public KnowledgePythonClient(AiChatPythonProperties properties) {
        this.properties = properties;
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds())).build();
    }

    /** 触发下载、切分、Embedding 和 Milvus 入库。 */
    public KnowledgeModels.PythonIndexRes index(KnowledgeModels.PythonIndexReq body) {
        KnowledgeModels.PythonIndexRes result = send(post("/api/knowledge/documents/index", body),
                KnowledgeModels.PythonIndexRes.class);
        if (result.getChunkCount() == null || result.getVectorDim() == null) {
            throw unavailable("Python入库结果不完整");
        }
        return result;
    }

    /** 分页读取向量库内保存的 Node，用于检查切分效果。 */
    public KnowledgeModels.ChunkPageVo chunks(Long knowledgeBaseId, Long documentId, int pageNum, int pageSize) {
        String path = "/api/knowledge/documents/chunks?knowledgeBaseId=" + knowledgeBaseId
                + "&documentId=" + documentId + "&pageNum=" + pageNum + "&pageSize=" + pageSize;
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl() + path))
                .timeout(Duration.ofSeconds(properties.getRequestTimeoutSeconds())).GET().build();
        return send(request, KnowledgeModels.ChunkPageVo.class);
    }

    /** 删除某个 documentId 的全部旧向量。 */
    public void delete(KnowledgeModels.PythonDeleteReq body) {
        sendText(post("/api/knowledge/documents/delete", body));
    }

    /** 调用 Python 完成问题向量化、Milvus 召回、Rerank 和基于证据的回答生成。 */
    public KnowledgeModels.PythonSearchRes search(KnowledgeModels.PythonSearchReq body) {
        KnowledgeModels.PythonSearchRes result = send(post("/api/knowledge/search", body),
                KnowledgeModels.PythonSearchRes.class);
        if (result.getHits() == null || result.getRerankDegraded() == null) {
            throw unavailable("Python检索结果不完整");
        }
        return result;
    }

    private HttpRequest post(String path, Object body) {
        return HttpRequest.newBuilder(URI.create(baseUrl() + path))
                .timeout(Duration.ofSeconds(properties.getRequestTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.toJSONString(body), StandardCharsets.UTF_8))
                .build();
    }

    private <T> T send(HttpRequest request, Class<T> type) {
        T result = JSON.parseObject(sendText(request), type);
        if (result == null) throw unavailable("Python响应内容为空");
        return result;
    }

    /** 统一隐藏内部堆栈和下载地址，只向管理端返回可理解的错误。 */
    private String sendText(HttpRequest request) {
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw unavailable("知识库处理服务响应异常（HTTP " + response.statusCode() + "）");
            }
            return response.body();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw unavailable("知识库处理被中断");
        } catch (IOException | IllegalArgumentException exception) {
            throw unavailable("知识库处理服务连接失败");
        }
    }

    private String baseUrl() {
        if (!StringUtils.hasText(properties.getPythonBaseUrl())) throw unavailable("Python服务地址未配置");
        String value = properties.getPythonBaseUrl().trim();
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private BusinessException unavailable(String message) {
        return BusinessException.of(CommonCode.AI_CHAT_SERVICE_UNAVAILABLE, message);
    }
}
