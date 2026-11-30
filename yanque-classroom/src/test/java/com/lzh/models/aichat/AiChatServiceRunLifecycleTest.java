package com.lzh.models.aichat;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.aichat.mapper.AiChatMapper;
import com.lzh.models.prompt.PromptModels;
import com.lzh.models.prompt.PromptService;
import com.lzh.models.student.StudentContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.concurrent.RejectedExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 从问答服务公开入口验证一次发送动作最终进入成功或失败状态。 */
@ExtendWith(MockitoExtension.class)
class AiChatServiceRunLifecycleTest {

    @Mock private AiChatMapper mapper;
    @Mock private AiChatPythonClient pythonClient;
    @Mock private PromptService promptService;
    @Mock private AiChatRunCoordinator runCoordinator;
    @Mock private AiChatSessionLock sessionLock;
    @Mock private AiChatUsageGuard usageGuard;
    @Mock private AiChatHistoryContextService historyContextService;
    private AiChatService service;

    @BeforeEach
    void setUp() {
        StudentContext.setStudentId(5L);
        service = new AiChatService(
                mapper, pythonClient, promptService, runCoordinator, sessionLock, usageGuard,
                historyContextService);
        lenient().when(sessionLock.claim(eq(8L), any()))
                .thenReturn(AiChatSessionLock.Claim.ACQUIRED);
        AiChatModels.SessionEntity session = new AiChatModels.SessionEntity();
        session.setId(8L);
        session.setStudentId(5L);
        when(mapper.selectOwnedSession(8L, 5L)).thenReturn(session);
        lenient().when(historyContextService.prepare(8L, 5L))
                .thenReturn(new AiChatHistoryContextService.ConversationContext(
                        List.of(), "用户此前正在学习 JVM 内存模型。"));
        lenient().when(mapper.selectSearchableKnowledgeBaseIds()).thenReturn(List.of());
        PromptModels.ActivePromptVo prompt = new PromptModels.ActivePromptVo();
        prompt.setCode("student_chat_system");
        prompt.setVersionNo(1);
        prompt.setContent("测试提示词");
        lenient().when(promptService.active("student_chat", "student_chat_system")).thenReturn(prompt);
    }

    @AfterEach
    void tearDown() {
        StudentContext.clear();
    }

    @Test
    void successfulAnswerReturnsSucceededRun() {
        AiChatModels.StartedRun started = startedRun();
        when(runCoordinator.beginOrReuse(eq(8L), eq(5L), eq("request-1"), any(), eq("JVM是什么")))
                .thenReturn(started);
        AiChatModels.PythonChatRes pythonResponse = new AiChatModels.PythonChatRes();
        pythonResponse.setAnswer("JVM是Java虚拟机");
        pythonResponse.setModel("qwen");
        pythonResponse.setTokens(18);
        pythonResponse.setMode("DIRECT");
        when(pythonClient.chat(any())).thenReturn(pythonResponse);
        when(runCoordinator.succeed(31L, 8L, 5L,
                "JVM是Java虚拟机", "qwen", 18, "DIRECT", List.of()))
                .thenReturn(41L);

        AiChatModels.ChatReplyVo reply = service.sendMessage(8L, request("request-1"));

        assertEquals("request-1", reply.getRequestId());
        assertEquals(AiChatRunState.SUCCEEDED.name(), reply.getStatus());
        assertEquals("JVM是Java虚拟机", reply.getAnswer());
        assertEquals("DIRECT", reply.getMode());
        assertTrue(reply.getTraceId() != null && !reply.getTraceId().isBlank());
        verify(usageGuard).recordSuccess(5L, 18);
        ArgumentCaptor<AiChatModels.PythonChatReq> pythonRequest =
                ArgumentCaptor.forClass(AiChatModels.PythonChatReq.class);
        verify(pythonClient).chat(pythonRequest.capture());
        assertEquals(List.of("get_student_day_schedule"),
                pythonRequest.getValue().getAllowedTools());
        assertEquals("用户此前正在学习 JVM 内存模型。",
                pythonRequest.getValue().getConversationSummary());
        ArgumentCaptor<AiChatModels.PythonSemanticCacheReq> cacheRequest =
                ArgumentCaptor.forClass(AiChatModels.PythonSemanticCacheReq.class);
        verify(pythonClient).storeSemanticCache(cacheRequest.capture());
        assertEquals("JVM是什么", cacheRequest.getValue().getQuestion());
        assertEquals("DIRECT", cacheRequest.getValue().getMode());
        assertEquals(5L, cacheRequest.getValue().getStudentId());
        assertEquals("student_chat_system", cacheRequest.getValue().getPromptCode());
        assertEquals(1, cacheRequest.getValue().getPromptVersionNo());
    }

    @Test
    void ragAnswerNeverWritesDirectSemanticCache() {
        AiChatModels.StartedRun started = startedRun();
        when(runCoordinator.beginOrReuse(eq(8L), eq(5L), eq("request-1"), any(), eq("JVM是什么")))
                .thenReturn(started);
        AiChatModels.PythonChatRes pythonResponse = new AiChatModels.PythonChatRes();
        pythonResponse.setAnswer("依据课程资料的回答");
        pythonResponse.setModel("qwen");
        pythonResponse.setTokens(22);
        pythonResponse.setMode("RAG");
        when(pythonClient.chat(any())).thenReturn(pythonResponse);
        when(runCoordinator.succeed(31L, 8L, 5L,
                "依据课程资料的回答", "qwen", 22, "RAG", List.of()))
                .thenReturn(42L);

        service.sendMessage(8L, request("request-1"));

        verify(pythonClient, never()).storeSemanticCache(any());
    }

    @Test
    void modelFailureEndsProcessingRunAsFailed() {
        AiChatModels.StartedRun started = startedRun();
        when(runCoordinator.beginOrReuse(eq(8L), eq(5L), eq("request-2"), any(), eq("JVM是什么")))
                .thenReturn(started);
        when(pythonClient.chat(any()))
                .thenThrow(new BusinessException(CommonCode.AI_CHAT_SERVICE_UNAVAILABLE));

        assertThrows(BusinessException.class,
                () -> service.sendMessage(8L, request("request-2")));
        verify(runCoordinator).fail(31L, "MODEL_ERROR",
                CommonCode.AI_CHAT_SERVICE_UNAVAILABLE.getMessage(), null);
        verify(pythonClient, never()).storeSemanticCache(any());
    }

    @Test
    void synchronousStreamConnectionFailureEndsRunAsFailed() {
        AiChatModels.StartedRun started = startedRun();
        when(runCoordinator.beginOrReuse(eq(8L), eq(5L), eq("request-3"), any(), eq("JVM是什么")))
                .thenReturn(started);
        doThrow(new IllegalArgumentException("invalid python url"))
                .when(pythonClient).streamChat(any(), any());

        service.streamMessage(8L, request("request-3"));

        verify(runCoordinator).fail(31L, "NETWORK_ERROR",
                "网络连接异常，请稍后重试", "");
    }

    @Test
    void saturatedExecutorEndsRunWithFriendlyBusyError() {
        AiChatModels.StartedRun started = startedRun();
        when(runCoordinator.beginOrReuse(eq(8L), eq(5L), eq("request-3"), any(), eq("JVM是什么")))
                .thenReturn(started);
        doThrow(new RejectedExecutionException("queue full"))
                .when(pythonClient).streamChat(any(), any());

        service.streamMessage(8L, request("request-3"));

        verify(runCoordinator).fail(31L, "SYSTEM_BUSY",
                CommonCode.AI_CHAT_SYSTEM_BUSY.getMessage(), "");
        verify(sessionLock).release(8L, "request-3");
    }

    @Test
    void rateLimitFailureEndsNewRunAndReleasesSession() {
        AiChatModels.StartedRun started = startedRun();
        when(runCoordinator.beginOrReuse(eq(8L), eq(5L), eq("request-1"), any(), eq("JVM是什么")))
                .thenReturn(started);
        doThrow(new BusinessException(CommonCode.AI_CHAT_RATE_LIMITED))
                .when(usageGuard).admit(5L);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.sendMessage(8L, request("request-1")));

        assertEquals(CommonCode.AI_CHAT_RATE_LIMITED.getCode(), exception.getCode());
        verify(runCoordinator).fail(31L, "RATE_LIMITED",
                CommonCode.AI_CHAT_RATE_LIMITED.getMessage(), null);
        verify(sessionLock).release(8L, "request-1");
    }

    @Test
    void repeatedProcessingRequestDoesNotCallModelAgain() {
        when(sessionLock.claim(8L, "request-1"))
                .thenReturn(AiChatSessionLock.Claim.SAME_REQUEST);
        AiChatModels.StartedRun existing = startedRun();
        existing.setNewRun(false);
        when(runCoordinator.findExisting(8L, 5L, "request-1")).thenReturn(existing);

        AiChatModels.ChatReplyVo reply = service.sendMessage(8L, request("request-1"));

        assertEquals(AiChatRunState.PROCESSING.name(), reply.getStatus());
        verify(pythonClient, never()).chat(any());
    }

    @Test
    void repeatedSucceededRequestReplaysAnswerWithoutCallingModel() {
        when(sessionLock.claim(8L, "request-1"))
                .thenReturn(AiChatSessionLock.Claim.SAME_REQUEST);
        AiChatModels.StartedRun existing = startedRun();
        existing.setNewRun(false);
        existing.setStatus(AiChatRunState.SUCCEEDED.name());
        existing.setAnswer("已经保存的回答");
        existing.setModel("qwen");
        existing.setOutputTokens(12);
        when(runCoordinator.findExisting(8L, 5L, "request-1")).thenReturn(existing);

        AiChatModels.ChatReplyVo reply = service.sendMessage(8L, request("request-1"));

        assertEquals("已经保存的回答", reply.getAnswer());
        assertEquals(AiChatRunState.SUCCEEDED.name(), reply.getStatus());
        verify(pythonClient, never()).chat(any());
    }

    @Test
    void anotherRequestCannotRunInTheSameSession() {
        when(sessionLock.claim(8L, "request-1"))
                .thenReturn(AiChatSessionLock.Claim.BUSY);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.sendMessage(8L, request("request-1")));

        assertEquals(CommonCode.AI_CHAT_SESSION_BUSY.getCode(), exception.getCode());
        verify(runCoordinator, never()).beginOrReuse(any(), any(), any(), any(), any());
    }

    @Test
    void stoppingStreamReleasesSessionForTheNextQuestion() {
        AiChatModels.StartedRun started = startedRun();
        when(runCoordinator.beginOrReuse(eq(8L), eq(5L), eq("request-1"), any(), eq("JVM是什么")))
                .thenReturn(started);

        assertNotNull(service.streamMessage(8L, request("request-1")));
        service.stopStream(8L, "request-1");

        verify(runCoordinator).stop(31L, "", null);
        verify(sessionLock).release(8L, "request-1");
    }

    @Test
    void stopCanUsePersistedRunAfterBrowserConnectionIsGone() {
        AiChatModels.StartedRun persisted = startedRun();
        persisted.setNewRun(false);
        when(runCoordinator.findExisting(8L, 5L, "request-1")).thenReturn(persisted);

        service.stopStream(8L, "request-1");

        verify(runCoordinator).stop(31L, null, null);
        verify(sessionLock).release(8L, "request-1");
    }

    private AiChatModels.SendMessageReq request(String requestId) {
        AiChatModels.SendMessageReq request = new AiChatModels.SendMessageReq();
        request.setMessage("JVM是什么");
        request.setRequestId(requestId);
        return request;
    }

    private AiChatModels.StartedRun startedRun() {
        AiChatModels.StartedRun started = new AiChatModels.StartedRun();
        started.setRunId(31L);
        started.setUserMessageId(21L);
        started.setRequestId("request-1");
        started.setTraceId("trace-1");
        started.setStatus(AiChatRunState.PROCESSING.name());
        started.setNewRun(true);
        return started;
    }
}
