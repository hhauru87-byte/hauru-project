package com.lzh.models.aichat;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.aichat.mapper.AiChatMapper;
import com.lzh.models.prompt.PromptModels;
import com.lzh.models.prompt.PromptService;
import com.lzh.models.student.StudentContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 学生端 AI 问答业务服务。
 *
 * <p>主流程保持为：校验会话、查询旧历史、保存用户问题、调用 Python、保存完整回答。</p>
 */
@Slf4j
@Service
public class AiChatService {

    private static final long SSE_TIMEOUT_MILLIS = 180_000L;
    private final AiChatMapper aiChatMapper;
    private final AiChatPythonClient pythonClient;
    private final PromptService promptService;
    private final AiChatRunCoordinator runCoordinator;
    private final AiChatSessionLock sessionLock;
    private final AiChatUsageGuard usageGuard;
    private final AiChatHistoryContextService historyContextService;
    /** 只保存正在生成的请求，完成、失败或主动停止后立即移除。 */
    private final ConcurrentMap<String, ActiveStream> activeStreams = new ConcurrentHashMap<>();

    public AiChatService(AiChatMapper aiChatMapper, AiChatPythonClient pythonClient,
                         PromptService promptService, AiChatRunCoordinator runCoordinator,
                         AiChatSessionLock sessionLock, AiChatUsageGuard usageGuard,
                         AiChatHistoryContextService historyContextService) {
        this.aiChatMapper = aiChatMapper;
        this.pythonClient = pythonClient;
        this.promptService = promptService;
        this.runCoordinator = runCoordinator;
        this.sessionLock = sessionLock;
        this.usageGuard = usageGuard;
        this.historyContextService = historyContextService;
    }

    /**
     * 为当前登录学生创建一个新会话。
     *
     * @param request 可选的会话标题
     * @return 新创建的会话信息
     */
    @Transactional(rollbackFor = Exception.class)
    public AiChatModels.SessionVo createSession(AiChatModels.CreateSessionReq request) {
        // 1、学生 ID 只能来自登录上下文，不能相信前端传值。
        Long studentId = StudentContext.requireStudentId();
        String title = normalizeOptionalTitle(request.getTitle());

        // 2、创建 ACTIVE 状态的会话。
        AiChatModels.SessionEntity entity = new AiChatModels.SessionEntity();
        entity.setStudentId(studentId);
        entity.setTitle(title);
        entity.setStatus("ACTIVE");
        if (aiChatMapper.insertSession(entity) != 1) {
            throw BusinessException.of(CommonCode.AI_CHAT_OPERATION_FAILED);
        }

        // 3、重新查询数据库生成的 ID 和时间并返回。
        AiChatModels.SessionEntity saved = requireOwnedSession(entity.getId(), studentId);
        return toSessionVo(saved);
    }

    /**
     * 查询当前学生自己的有效会话列表。
     *
     * @return 按最后活动时间倒序排列的会话
     */
    public List<AiChatModels.SessionVo> sessions() {
        Long studentId = StudentContext.requireStudentId();
        return aiChatMapper.selectSessions(studentId);
    }

    /**
     * 查询一个会话中的全部历史消息。
     *
     * @param sessionId 会话 ID
     * @return 按时间正序排列的消息
     */
    public List<AiChatModels.MessageVo> messages(Long sessionId) {
        Long studentId = StudentContext.requireStudentId();
        requireOwnedSession(sessionId, studentId);
        return aiChatMapper.selectMessages(sessionId);
    }

    /** 查询一个会话的问答运行，用于刷新后恢复生成、失败和停止状态。 */
    public List<AiChatModels.RunVo> runs(Long sessionId) {
        Long studentId = StudentContext.requireStudentId();
        requireOwnedSession(sessionId, studentId);
        List<AiChatModels.RunVo> runs = aiChatMapper.selectRuns(sessionId, studentId);
        Map<Long, List<AiChatModels.ReferenceVo>> referencesByRun = new LinkedHashMap<>();
        for (AiChatModels.ReferenceVo reference
                : aiChatMapper.selectReferencesBySession(sessionId, studentId)) {
            referencesByRun.computeIfAbsent(reference.getRunId(), ignored -> new ArrayList<>())
                    .add(reference);
        }
        runs.forEach(run -> run.setReferences(
                referencesByRun.getOrDefault(run.getId(), List.of())));
        return runs;
    }

    /**
     * 发送问题并等待 Python 一次性返回完整回答。
     *
     * @param sessionId 当前会话 ID
     * @param request 本轮问题
     * @return 完整 AI 回答
     */
    public AiChatModels.ChatReplyVo sendMessage(Long sessionId, AiChatModels.SendMessageReq request) {
        // 1、校验学生身份、问题内容和会话归属。
        Long studentId = StudentContext.requireStudentId();
        String question = normalizeQuestion(request.getMessage());
        requireOwnedSession(sessionId, studentId);

        // 2、只读取成功完整问答：旧内容在本地压缩，最近五轮保留原文。
        AiChatHistoryContextService.ConversationContext context =
                historyContextService.prepare(sessionId, studentId);
        List<AiChatModels.HistoryMessage> history = context.recentHistory();

        // 3、短事务保存用户问题和 PROCESSING 运行；模型调用不占用数据库事务。
        String requestId = normalizeRequestId(request.getRequestId());
        String traceId = newTraceId();
        AiChatModels.StartedRun started = admitRun(
                sessionId, studentId, requestId, traceId, question);
        if (!started.isNewRun()) {
            return replayReply(started);
        }
        requireAvailableUsage(started, studentId, sessionId, requestId);

        try {
            // 4、调用 Python FastAPI 获取完整 AI 回答。
            AiChatModels.PythonChatReq pythonRequest = buildPythonRequest(
                    studentId, question, history, context.summary());
            AiChatModels.PythonChatRes pythonResponse = pythonClient.chat(pythonRequest);

            // 5、第二个短事务保存完整回答并把运行更新为 SUCCEEDED。
            runCoordinator.succeed(started.getRunId(), sessionId, studentId,
                    pythonResponse.getAnswer(), pythonResponse.getModel(), pythonResponse.getTokens(),
                    pythonResponse.getMode(), pythonResponse.getReferences());
            recordSuccessfulUsage(studentId, pythonResponse.getTokens());
            cacheSuccessfulDirect(
                    question, pythonResponse.getAnswer(), studentId,
                    pythonResponse.getMode(), history, pythonRequest);

            AiChatModels.ChatReplyVo result = new AiChatModels.ChatReplyVo();
            result.setRequestId(requestId);
            result.setTraceId(traceId);
            result.setStatus(AiChatRunState.SUCCEEDED.name());
            result.setAnswer(pythonResponse.getAnswer());
            result.setModel(pythonResponse.getModel());
            result.setTokens(pythonResponse.getTokens());
            result.setMode(pythonResponse.getMode());
            result.setReferences(pythonResponse.getReferences());
            sessionLock.release(sessionId, requestId);
            return result;
        } catch (RuntimeException exception) {
            // 失败状态单独落库；原异常继续交给全局异常处理器转换响应。
            try {
                runCoordinator.fail(started.getRunId(), "MODEL_ERROR",
                        CommonCode.AI_CHAT_SERVICE_UNAVAILABLE.getMessage(), null);
            } finally {
                sessionLock.release(sessionId, requestId);
            }
            throw exception;
        }
    }

    /**
     * 发送问题并通过 SSE 持续向学生端推送 AI 回答。
     *
     * @param sessionId 当前会话 ID
     * @param request 本轮问题
     * @return 与浏览器保持连接的 SSE 发送器
     */
    public SseEmitter streamMessage(Long sessionId, AiChatModels.SendMessageReq request) {
        // 1、校验学生身份、问题内容和会话归属。
        Long studentId = StudentContext.requireStudentId();
        String question = normalizeQuestion(request.getMessage());
        requireOwnedSession(sessionId, studentId);

        // 2、只读取成功完整问答；失败、停止和仍在生成的内容不进入后续上下文。
        AiChatHistoryContextService.ConversationContext context =
                historyContextService.prepare(sessionId, studentId);
        List<AiChatModels.HistoryMessage> history = context.recentHistory();
        String requestId = normalizeRequestId(request.getRequestId());
        String traceId = newTraceId();
        AiChatModels.StartedRun started = admitRun(
                sessionId, studentId, requestId, traceId, question);
        if (!started.isNewRun()) {
            return replayStream(sessionId, started);
        }
        requireAvailableUsage(started, studentId, sessionId, requestId);

        // 3、创建 SSE 通道，并异步调用 Python 流式接口。
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MILLIS);
        // StringBuffer 允许“接收模型分片”和“停止接口保存部分回答”安全并发读取。
        StringBuffer assistantContent = new StringBuffer();
        AtomicBoolean modelFinished = new AtomicBoolean(false);
        AtomicReference<String> responseModel = new AtomicReference<>();
        AtomicReference<String> routeMode = new AtomicReference<>();
        List<AiChatModels.ReferenceVo> references = new CopyOnWriteArrayList<>();
        ActiveStream activeStream = new ActiveStream(
                studentId, sessionId, started.getRunId(), traceId,
                modelFinished, emitter, assistantContent, responseModel,
                routeMode, references);
        activeStreams.put(requestId, activeStream);
        try {
            AiChatModels.PythonChatReq pythonRequest = buildPythonRequest(
                    studentId, question, history, context.summary());
            pythonClient.streamChat(pythonRequest, new AiChatPythonClient.StreamListener() {
            @Override
            public void onStart(String model) {
                responseModel.set(model);
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("sessionId", sessionId);
                data.put("requestId", requestId);
                data.put("traceId", traceId);
                data.put("status", AiChatRunState.PROCESSING.name());
                data.put("model", model);
                sendEvent(emitter, "message_start", data);
            }

            @Override
            public void onChunk(String content) {
                if (modelFinished.get() || !StringUtils.hasText(content)) return;
                assistantContent.append(content);
                sendEvent(emitter, "chunk", Map.of("content", content));
            }

            @Override
            public void onRoute(String mode) {
                if (modelFinished.get() || !StringUtils.hasText(mode)) return;
                routeMode.set(mode);
                sendEvent(emitter, "route", Map.of(
                        "requestId", requestId,
                        "traceId", traceId,
                        "mode", mode));
            }

            @Override
            public void onReference(AiChatModels.ReferenceVo reference) {
                if (modelFinished.get() || reference == null) return;
                references.add(reference);
                sendEvent(emitter, "reference", reference);
            }

            @Override
            public void onHeartbeat() {
                if (!modelFinished.get()) {
                    sendEvent(emitter, "heartbeat", Map.of(
                            "requestId", requestId,
                            "traceId", traceId,
                            "status", AiChatRunState.PROCESSING.name()));
                }
            }

            @Override
            public void onDone(String model, Integer tokens, String mode) {
                if (modelFinished.get()) return;
                if (!StringUtils.hasText(assistantContent.toString())) {
                    onError("AI没有返回有效内容，请重新提问");
                    return;
                }
                // 先抢占完成状态再写库，避免“停止”和“完成”并发时仍保存已取消回答。
                if (!modelFinished.compareAndSet(false, true)) return;
                activeStreams.remove(requestId, activeStream);
                try {
                    String finalMode = StringUtils.hasText(mode) ? mode : routeMode.get();
                    // 4、只在回答完成后保存一条完整 assistant 消息。
                    Long assistantMessageId = runCoordinator.succeed(
                            started.getRunId(), sessionId, studentId,
                            assistantContent.toString(), model, tokens,
                            finalMode, references);
                    recordSuccessfulUsage(studentId, tokens);
                    cacheSuccessfulDirect(
                            question, assistantContent.toString(), studentId,
                            finalMode, history, pythonRequest);
                    Map<String, Object> data = new LinkedHashMap<>();
                    data.put("message", "完成");
                    data.put("requestId", requestId);
                    data.put("traceId", traceId);
                    data.put("messageId", assistantMessageId);
                    data.put("status", AiChatRunState.SUCCEEDED.name());
                    data.put("model", model);
                    data.put("tokens", tokens);
                    data.put("mode", finalMode);
                    data.put("referenceCount", references.size());
                    sendEvent(emitter, "done", data);
                    sessionLock.release(sessionId, requestId);
                    emitter.complete();
                } catch (RuntimeException exception) {
                    runCoordinator.fail(started.getRunId(), "MODEL_ERROR",
                            "保存AI回答失败，请稍后重试", assistantContent.toString());
                    sessionLock.release(sessionId, requestId);
                    sendEvent(emitter, "error", Map.of("message", "保存AI回答失败，请稍后重试"));
                    emitter.complete();
                }
            }

            @Override
            public void onError(String message) {
                onError("MODEL_ERROR", message);
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!modelFinished.compareAndSet(false, true)) return;
                activeStreams.remove(requestId, activeStream);
                String friendlyMessage = StringUtils.hasText(message)
                        ? message : CommonCode.AI_CHAT_SERVICE_UNAVAILABLE.getMessage();
                String stableErrorCode = normalizeAiErrorCode(errorCode);
                runCoordinator.fail(started.getRunId(), stableErrorCode,
                        friendlyMessage, assistantContent.toString());
                sessionLock.release(sessionId, requestId);
                sendEvent(emitter, "error", Map.of(
                        "requestId", requestId,
                        "traceId", traceId,
                        "status", AiChatRunState.FAILED.name(),
                        "errorCode", stableErrorCode,
                        "message", friendlyMessage));
                emitter.complete();
            }
            });
        } catch (RuntimeException exception) {
            // Python 地址配置错误、连接器创建失败等同步异常不会进入异步 onError，
            // 因此必须在这里结束运行，避免数据库中的状态永久停留在 PROCESSING。
            if (modelFinished.compareAndSet(false, true)) {
                activeStreams.remove(requestId, activeStream);
                boolean rejected = exception instanceof RejectedExecutionException;
                String errorCode = rejected ? "SYSTEM_BUSY" : "NETWORK_ERROR";
                String friendlyMessage = rejected
                        ? CommonCode.AI_CHAT_SYSTEM_BUSY.getMessage()
                        : "网络连接异常，请稍后重试";
                try {
                    runCoordinator.fail(started.getRunId(), errorCode,
                            friendlyMessage, assistantContent.toString());
                } finally {
                    sessionLock.release(sessionId, requestId);
                }
                sendEvent(emitter, "error", Map.of(
                        "requestId", requestId,
                        "traceId", traceId,
                        "status", AiChatRunState.FAILED.name(),
                        "message", friendlyMessage));
                emitter.complete();
            }
            return emitter;
        }
        emitter.onTimeout(() -> {
            if (modelFinished.compareAndSet(false, true)) {
                runCoordinator.fail(started.getRunId(), "TIMEOUT",
                        "AI回答超时，请重新生成", assistantContent.toString());
                sessionLock.release(sessionId, requestId);
            }
            activeStreams.remove(requestId, activeStream);
            log.warn("AI问答SSE连接超时，会话ID：{}", sessionId);
        });
        emitter.onError(exception -> {
            if (modelFinished.compareAndSet(false, true)) {
                activeStreams.remove(requestId, activeStream);
                runCoordinator.fail(started.getRunId(), "NETWORK_ERROR",
                        "网络连接异常，请稍后重试", assistantContent.toString());
                sessionLock.release(sessionId, requestId);
            }
            log.warn("AI问答SSE连接中断，会话ID：{}", sessionId);
        });
        emitter.onCompletion(() -> {
            // 浏览器关闭页面但没有显式调用停止接口时，也要终止运行并释放会话。
            if (modelFinished.compareAndSet(false, true)) {
                activeStreams.remove(requestId, activeStream);
                runCoordinator.stop(started.getRunId(), assistantContent.toString(),
                        responseModel.get());
                sessionLock.release(sessionId, requestId);
            }
        });
        return emitter;
    }

    /**
     * 停止指定流式回答。只允许当前学生停止自己会话中的请求。
     * 停止标记会让后续 Python 回调失效，因此未完成回答不会写入消息表。
     */
    public void stopStream(Long sessionId, String requestId) {
        Long studentId = StudentContext.requireStudentId();
        requireOwnedSession(sessionId, studentId);
        ActiveStream activeStream = activeStreams.get(requestId);
        if (activeStream == null) {
            // 进程内连接不存在时仍以 MySQL 运行记录为准，支持刷新页面后的重复停止请求。
            AiChatModels.StartedRun persisted =
                    runCoordinator.findExisting(sessionId, studentId, requestId);
            if (persisted != null
                    && AiChatRunState.PROCESSING.name().equals(persisted.getStatus())) {
                try {
                    runCoordinator.stop(persisted.getRunId(), null, persisted.getModel());
                } finally {
                    sessionLock.release(sessionId, requestId);
                }
            }
            return;
        }
        if (!studentId.equals(activeStream.studentId())
                || !sessionId.equals(activeStream.sessionId())) {
            return;
        }
        if (activeStream.finished().compareAndSet(false, true)) {
            String partialAnswer = activeStream.content().toString();
            try {
                // 部分内容只保存到运行记录，不作为完整 assistant 消息进入后续上下文。
                runCoordinator.stop(activeStream.runId(), partialAnswer,
                        activeStream.model().get());
                log.info("学生主动停止AI回答并保存已有内容，会话ID：{}，请求ID：{}",
                        sessionId, requestId);
            } finally {
                sessionLock.release(sessionId, requestId);
                activeStreams.remove(requestId, activeStream);
                activeStream.emitter().complete();
            }
        }
    }

    /**
     * 查询并校验会话属于当前学生。
     *
     * @param sessionId 会话 ID
     * @param studentId 当前登录学生 ID
     * @return 有效会话
     */
    private AiChatModels.SessionEntity requireOwnedSession(Long sessionId, Long studentId) {
        AiChatModels.SessionEntity session = aiChatMapper.selectOwnedSession(sessionId, studentId);
        if (session == null) {
            throw BusinessException.of(CommonCode.AI_CHAT_SESSION_NOT_FOUND);
        }
        return session;
    }

    /**
     * 认领会话并创建或复用运行。
     *
     * <p>Redis 先解决会话级并发，MySQL 再根据 requestId 决定新建、返回处理中状态
     * 或重放成功答案。锁竞争发生在数据库提交前时，相同 requestId 直接返回处理中，
     * 不会插入第二条用户消息。</p>
     */
    private AiChatModels.StartedRun admitRun(Long sessionId, Long studentId, String requestId,
                                             String traceId, String question) {
        AiChatSessionLock.Claim claim = sessionLock.claim(sessionId, requestId);
        if (claim == AiChatSessionLock.Claim.BUSY) {
            throw new BusinessException(CommonCode.AI_CHAT_SESSION_BUSY);
        }
        if (claim == AiChatSessionLock.Claim.SAME_REQUEST) {
            AiChatModels.StartedRun existing =
                    runCoordinator.findExisting(sessionId, studentId, requestId);
            if (existing != null) {
                return validateReplay(sessionId, requestId, existing);
            }
            AiChatModels.StartedRun committing = new AiChatModels.StartedRun();
            committing.setRequestId(requestId);
            committing.setTraceId(traceId);
            committing.setStatus(AiChatRunState.PROCESSING.name());
            committing.setNewRun(false);
            return committing;
        }

        try {
            AiChatModels.StartedRun started = runCoordinator.beginOrReuse(
                    sessionId, studentId, requestId, traceId, question);
            if (!started.isNewRun()) {
                sessionLock.release(sessionId, requestId);
            }
            return validateReplay(sessionId, requestId, started);
        } catch (RuntimeException exception) {
            sessionLock.release(sessionId, requestId);
            throw exception;
        }
    }

    /** 限流或额度不足也会结束刚建立的运行并释放锁，不留下 PROCESSING 脏数据。 */
    private void requireAvailableUsage(AiChatModels.StartedRun started, Long studentId,
                                       Long sessionId, String requestId) {
        try {
            usageGuard.admit(studentId);
        } catch (BusinessException exception) {
            String errorCode = exception.getCode().equals(CommonCode.AI_CHAT_RATE_LIMITED.getCode())
                    ? "RATE_LIMITED" : "QUOTA_EXCEEDED";
            try {
                runCoordinator.fail(started.getRunId(), errorCode, exception.getMessage(), null);
            } finally {
                sessionLock.release(sessionId, requestId);
            }
            throw exception;
        } catch (RuntimeException exception) {
            // Redis 数据异常或连接中断时也必须结束运行；不能让它永久占用会话锁。
            try {
                runCoordinator.fail(started.getRunId(), "CACHE_ERROR",
                        CommonCode.CACHE_SERVICE_UNAVAILABLE.getMessage(), null);
            } finally {
                sessionLock.release(sessionId, requestId);
            }
            throw new BusinessException(CommonCode.CACHE_SERVICE_UNAVAILABLE);
        }
    }

    /** 用量统计失败不回滚已经成功保存的回答，只记录告警等待缓存恢复。 */
    private void recordSuccessfulUsage(Long studentId, Integer tokens) {
        try {
            usageGuard.recordSuccess(studentId, tokens);
        } catch (RuntimeException exception) {
            log.warn("记录AI问答Token用量失败，学生ID：{}", studentId, exception);
        }
    }

    /** 只接受公开合同中的错误码，未知值统一收敛为 MODEL_ERROR。 */
    private String normalizeAiErrorCode(String errorCode) {
        if (!StringUtils.hasText(errorCode)) return "MODEL_ERROR";
        return switch (errorCode) {
            case "TIMEOUT", "NETWORK_ERROR", "MODEL_ERROR", "RAG_ERROR",
                    "TOOL_ERROR", "RATE_LIMITED", "QUOTA_EXCEEDED", "SYSTEM_BUSY" ->
                    errorCode;
            default -> "MODEL_ERROR";
        };
    }

    /** 失败和停止属于不可复活终态，必须由前端换一个 requestId 再发起。 */
    private AiChatModels.StartedRun validateReplay(Long sessionId, String requestId,
                                                   AiChatModels.StartedRun started) {
        AiChatRunState state = AiChatRunState.valueOf(started.getStatus());
        if (state == AiChatRunState.FAILED || state == AiChatRunState.STOPPED) {
            sessionLock.release(sessionId, requestId);
            throw new BusinessException(CommonCode.AI_CHAT_REQUEST_FINISHED);
        }
        return started;
    }

    /** 把处理中状态或已经成功保存的答案转换为非流式接口响应。 */
    private AiChatModels.ChatReplyVo replayReply(AiChatModels.StartedRun started) {
        AiChatModels.ChatReplyVo result = new AiChatModels.ChatReplyVo();
        result.setRequestId(started.getRequestId());
        result.setTraceId(started.getTraceId());
        result.setStatus(started.getStatus());
        result.setAnswer(started.getAnswer());
        result.setModel(started.getModel());
        result.setTokens(started.getOutputTokens());
        result.setMode(started.getRouteMode());
        result.setReferences(started.getReferences());
        return result;
    }

    /**
     * 用 SSE 协议返回幂等结果。
     *
     * <p>PROCESSING 只回传当前状态，不会再次调用模型；SUCCEEDED 会把数据库中的
     * 完整答案按标准事件重放，使前端无需维护第二套协议。</p>
     */
    private SseEmitter replayStream(Long sessionId, AiChatModels.StartedRun started) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MILLIS);
        Map<String, Object> start = new LinkedHashMap<>();
        start.put("sessionId", sessionId);
        start.put("requestId", started.getRequestId());
        start.put("traceId", started.getTraceId());
        start.put("status", started.getStatus());
        if (started.getModel() != null) {
            start.put("model", started.getModel());
        }
        sendEvent(emitter, "message_start", start);

        if (AiChatRunState.SUCCEEDED.name().equals(started.getStatus())) {
            if (StringUtils.hasText(started.getRouteMode())) {
                sendEvent(emitter, "route", Map.of("mode", started.getRouteMode()));
            }
            started.getReferences().forEach(reference ->
                    sendEvent(emitter, "reference", reference));
            if (StringUtils.hasText(started.getAnswer())) {
                sendEvent(emitter, "chunk", Map.of("content", started.getAnswer()));
            }
            Map<String, Object> done = new LinkedHashMap<>();
            done.put("message", "已返回保存的回答");
            done.put("requestId", started.getRequestId());
            done.put("traceId", started.getTraceId());
            done.put("status", AiChatRunState.SUCCEEDED.name());
            if (started.getModel() != null) {
                done.put("model", started.getModel());
            }
            done.put("tokens", started.getOutputTokens() == null ? 0 : started.getOutputTokens());
            if (StringUtils.hasText(started.getRouteMode())) {
                done.put("mode", started.getRouteMode());
            }
            done.put("referenceCount", started.getReferences().size());
            sendEvent(emitter, "done", done);
        }
        emitter.complete();
        return emitter;
    }

    /**
     * 创建 Python 需要的当前问题和历史消息结构。
     *
     * @param question 本轮问题
     * @param history 旧历史消息
     * @return Python 请求对象
     */
    private AiChatModels.PythonChatReq buildPythonRequest(
            Long studentId, String question, List<AiChatModels.HistoryMessage> history,
            String conversationSummary) {
        AiChatModels.PythonChatReq request = new AiChatModels.PythonChatReq();
        request.setMessage(question);
        request.setHistory(history);
        // 用户已明确授权：只发送本地压缩后的较早成功对话摘要，不发送淘汰的逐条原文。
        request.setConversationSummary(conversationSummary);
        request.setStudentId(studentId);
        request.setKnowledgeBaseIds(aiChatMapper.selectSearchableKnowledgeBaseIds()
                .stream().map(String::valueOf).toList());
        // 当前学生接口只开放“查询自己的日课表”，不开放任何管理端或他人数据工具。
        request.setAllowedTools(List.of("get_student_day_schedule"));

        // 管理端没有发布模板时继续使用 Python 默认提示词，避免问答入口整体不可用。
        try {
            PromptModels.ActivePromptVo activePrompt =
                    promptService.active("student_chat", "student_chat_system");
            request.setSystemPrompt(activePrompt.getContent());
            request.setPromptCode(activePrompt.getCode());
            request.setPromptVersionNo(activePrompt.getVersionNo());
        } catch (BusinessException exception) {
            log.info("学生问答尚未发布 student_chat_system 提示词，使用 Python 默认提示词");
        }
        return request;
    }

    /**
     * 只缓存无历史上下文且已成功落库的 DIRECT 回答。
     *
     * <p>RAG 和工具结果可能随资料或业务数据变化；带历史的问题依赖当前会话，
     * 都不能通过语义相似度跨轮复用。</p>
     */
    private void cacheSuccessfulDirect(
            String question,
            String answer,
            Long studentId,
            String mode,
            List<AiChatModels.HistoryMessage> history,
            AiChatModels.PythonChatReq pythonRequest) {
        if (!"DIRECT".equals(mode) || !history.isEmpty()) return;
        AiChatModels.PythonSemanticCacheReq cacheRequest =
                new AiChatModels.PythonSemanticCacheReq();
        cacheRequest.setQuestion(question);
        cacheRequest.setAnswer(answer);
        cacheRequest.setStudentId(studentId);
        cacheRequest.setMode(mode);
        cacheRequest.setPromptCode(pythonRequest.getPromptCode());
        cacheRequest.setPromptVersionNo(pythonRequest.getPromptVersionNo());
        pythonClient.storeSemanticCache(cacheRequest);
    }

    /**
     * 发送一个 SSE 事件；浏览器断开时记录原因，模型回答仍可继续保存。
     *
     * @param emitter SSE 发送器
     * @param eventName 事件名称
     * @param data 事件数据
     */
    private void sendEvent(SseEmitter emitter, String eventName, Object data) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(data));
        } catch (IOException | IllegalStateException exception) {
            log.warn("AI问答SSE事件发送失败，事件：{}", eventName);
        }
    }

    /** 当前正在生成的回答及其归属，用于校验停止请求。 */
    private record ActiveStream(
            Long studentId,
            Long sessionId,
            Long runId,
            String traceId,
            AtomicBoolean finished,
            SseEmitter emitter,
            StringBuffer content,
            AtomicReference<String> model,
            AtomicReference<String> routeMode,
            List<AiChatModels.ReferenceVo> references) {
    }

    /**
     * 处理可选标题。
     *
     * @param title 前端输入标题
     * @return 去除空白后的标题，空标题返回 null
     */
    private String normalizeOptionalTitle(String title) {
        return StringUtils.hasText(title) ? title.trim() : null;
    }

    /**
     * 校验并清理本轮问题。
     *
     * @param message 前端输入内容
     * @return 去除前后空白的问题
     */
    private String normalizeQuestion(String message) {
        if (!StringUtils.hasText(message)) {
            throw BusinessException.of(CommonCode.AI_CHAT_MESSAGE_INVALID);
        }
        return message.trim();
    }

    /** 使用前端幂等标识；旧客户端未传时由后端补一个兼容值。 */
    private String normalizeRequestId(String requestId) {
        return StringUtils.hasText(requestId) ? requestId.trim() : UUID.randomUUID().toString();
    }

    /** 生成不包含分隔符的链路标识，便于日志和跨服务传递。 */
    private String newTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 把数据库会话对象转换为学生端响应。
     *
     * @param entity 数据库会话
     * @return 学生端会话信息
     */
    private AiChatModels.SessionVo toSessionVo(AiChatModels.SessionEntity entity) {
        AiChatModels.SessionVo result = new AiChatModels.SessionVo();
        result.setId(entity.getId());
        result.setTitle(entity.getTitle());
        result.setStatus(entity.getStatus());
        result.setCreatedAt(entity.getCreatedAt());
        result.setUpdatedAt(entity.getUpdatedAt());
        return result;
    }
}
