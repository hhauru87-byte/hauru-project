package com.lzh.models.aichat;

import com.lzh.comon.apires.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * 学生端 AI 问答接口。
 *
 * <p>Controller 只接收参数、调用 Service 和返回结果，完整业务流程位于 Service。</p>
 */
@RestController
@RequestMapping("/student/ai-chat")
public class AiChatController {

    private final AiChatService aiChatService;

    public AiChatController(AiChatService aiChatService) {
        this.aiChatService = aiChatService;
    }

    /**
     * 创建一个新的 AI 问答会话。
     *
     * @param request 可选标题，最长 100 个字符
     * @return 新会话 ID、标题、状态和时间
     */
    @PostMapping("/sessions")
    public ApiResponse<AiChatModels.SessionVo> createSession(
            @Valid @RequestBody AiChatModels.CreateSessionReq request) {
        return ApiResponse.success(aiChatService.createSession(request));
    }

    /**
     * 查询当前登录学生自己的 AI 会话列表。
     *
     * @return 按最后活动时间倒序排列的会话
     */
    @GetMapping("/sessions")
    public ApiResponse<List<AiChatModels.SessionVo>> sessions() {
        return ApiResponse.success(aiChatService.sessions());
    }

    /**
     * 查询指定会话的全部历史消息。
     *
     * @param sessionId 会话 ID
     * @return 按创建时间正序排列的消息
     */
    @GetMapping("/sessions/{sessionId}/messages")
    public ApiResponse<List<AiChatModels.MessageVo>> messages(@PathVariable Long sessionId) {
        return ApiResponse.success(aiChatService.messages(sessionId));
    }

    /** 查询指定会话的持久化问答运行状态。 */
    @GetMapping("/sessions/{sessionId}/runs")
    public ApiResponse<List<AiChatModels.RunVo>> runs(@PathVariable Long sessionId) {
        return ApiResponse.success(aiChatService.runs(sessionId));
    }

    /**
     * 发送问题并一次性返回完整 AI 回答。
     *
     * @param sessionId 会话 ID
     * @param request 本轮问题
     * @return 完整 AI 回答、模型名称和 Token 数量
     */
    @PostMapping("/sessions/{sessionId}/messages")
    public ApiResponse<AiChatModels.ChatReplyVo> sendMessage(
            @PathVariable Long sessionId,
            @Valid @RequestBody AiChatModels.SendMessageReq request) {
        return ApiResponse.success(aiChatService.sendMessage(sessionId, request));
    }

    /**
     * 发送问题并以 message_start、chunk、done、error 事件流式返回。
     *
     * @param sessionId 会话 ID
     * @param request 本轮问题
     * @return 与浏览器保持连接的 SSE 发送器
     */
    @PostMapping("/sessions/{sessionId}/messages/stream")
    public SseEmitter streamMessage(
            @PathVariable Long sessionId,
            @Valid @RequestBody AiChatModels.SendMessageReq request) {
        return aiChatService.streamMessage(sessionId, request);
    }

    /**
     * 学生主动停止一条仍在生成的回答。
     *
     * @param sessionId 当前会话 ID
     * @param requestId 前端发起流式请求时生成的唯一编号
     * @return 无响应数据
     */
    @DeleteMapping("/sessions/{sessionId}/messages/stream/{requestId}")
    public ApiResponse<Void> stopStream(
            @PathVariable Long sessionId,
            @PathVariable String requestId) {
        aiChatService.stopStream(sessionId, requestId);
        return ApiResponse.success();
    }
}
