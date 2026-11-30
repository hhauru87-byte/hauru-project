package com.lzh.models.interview;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.lzh.models.aichat.AiChatPythonProperties;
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

/** Java 调用 Python 面试画像、下一问和复盘报告接口的适配器。 */
@Component
public class MockInterviewPythonClient {
    private final AiChatPythonProperties properties;
    private final HttpClient client;

    public MockInterviewPythonClient(AiChatPythonProperties properties,
            @Qualifier("aiChatExecutor") Executor executor) {
        this.properties = properties;
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()))
                .executor(executor).build();
    }

    public JSONObject generateProfile(String resumeText) {
        MockInterviewModels.ProfileRequest request = new MockInterviewModels.ProfileRequest();
        request.setResumeText(resumeText);
        return post("/api/interview-reviews/mock-interview/profile/generate", request);
    }

    public String nextQuestion(Map<String, Object> profile, java.util.List<Map<String, Object>> history,
            java.util.List<Map<String, Object>> candidates) {
        MockInterviewModels.NextQuestionRequest request = new MockInterviewModels.NextQuestionRequest();
        request.setProfile(profile);
        request.setHistory(history);
        request.setCandidates(candidates);
        String message = post("/api/mock-interview/interviewer/next-message", request).getString("message");
        if (!StringUtils.hasText(message)) throw new IllegalStateException("AI面试官没有返回问题");
        return message.trim();
    }

    public JSONObject generateReview(String resumeText, java.util.List<Map<String, Object>> messages) {
        MockInterviewModels.ReviewRequest request = new MockInterviewModels.ReviewRequest();
        request.setResumeText(resumeText);
        request.setMessages(messages);
        return post("/api/interview-reviews/report/generate", request);
    }

    public java.util.List<Map<String, Object>> polishDialogue(java.util.List<Map<String, Object>> utterances) {
        MockInterviewModels.DialoguePolishRequest request = new MockInterviewModels.DialoguePolishRequest();
        request.setUtterances(utterances);
        JSONObject response = post("/api/interview-reviews/dialogue/polish", request);
        java.util.List<Map<String, Object>> messages = new java.util.ArrayList<>();
        response.getJSONArray("messages").forEach(item -> messages.add((JSONObject) item));
        if (messages.isEmpty()) throw new IllegalStateException("AI没有返回结构化面试对话");
        return messages;
    }

    private JSONObject post(String path, Object body) {
        String base = properties.getPythonBaseUrl();
        if (!StringUtils.hasText(base)) throw new IllegalStateException("Python AI服务地址未配置");
        if (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path))
                .timeout(Duration.ofSeconds(properties.getRequestTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json");
        if (StringUtils.hasText(properties.getInternalToken())) {
            builder.header("X-Internal-Token", properties.getInternalToken());
        }
        try {
            HttpResponse<String> response = client.send(builder.POST(HttpRequest.BodyPublishers.ofString(
                    JSON.toJSONString(body), StandardCharsets.UTF_8)).build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) throw new IllegalStateException("面试AI服务响应异常");
            JSONObject result = JSON.parseObject(response.body());
            if (result == null || result.isEmpty()) throw new IllegalStateException("面试AI服务没有返回结果");
            return result;
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("面试AI调用被中断", error);
        } catch (IOException error) {
            throw new IllegalStateException("面试AI服务暂时不可用", error);
        }
    }
}
