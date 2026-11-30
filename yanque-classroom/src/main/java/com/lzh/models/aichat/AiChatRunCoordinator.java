package com.lzh.models.aichat;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.aichat.mapper.AiChatMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 问答运行持久化模块。
 *
 * <p>该模块把“用户消息 + 运行开始”和“完整回答 + 运行成功”分别放进短事务。
 * 调用大模型的耗时过程位于事务之外，避免长时间占用数据库连接和行锁。</p>
 */
@Service
public class AiChatRunCoordinator {

    private final AiChatMapper mapper;

    public AiChatRunCoordinator(AiChatMapper mapper) {
        this.mapper = mapper;
    }

    /** 保存用户问题，并建立一条正在生成的问答运行。 */
    @Transactional(rollbackFor = Exception.class)
    public AiChatModels.StartedRun begin(Long sessionId, Long studentId, String requestId,
                                         String traceId, String question) {
        AiChatModels.MessageEntity userMessage = message(sessionId, "user", question, null, null);
        requireOne(mapper.insertMessage(userMessage));

        AiChatModels.RunEntity run = new AiChatModels.RunEntity();
        run.setRequestId(requestId);
        run.setTraceId(traceId);
        run.setSessionId(sessionId);
        run.setStudentId(studentId);
        run.setUserMessageId(userMessage.getId());
        run.setStatus(AiChatRunState.PROCESSING.name());
        requireOne(mapper.insertRun(run));
        requireOne(mapper.updateSessionAfterUserMessage(sessionId, studentId, buildTitle(question)));

        AiChatModels.StartedRun result = new AiChatModels.StartedRun();
        result.setRunId(run.getId());
        result.setUserMessageId(userMessage.getId());
        result.setRequestId(requestId);
        result.setTraceId(traceId);
        result.setStatus(AiChatRunState.PROCESSING.name());
        result.setNewRun(true);
        return result;
    }

    /**
     * 优先复用已经存在的 requestId；不存在时才保存用户消息并创建运行。
     *
     * <p>Redis 锁负责挡住正常并发，数据库唯一索引仍是最终幂等保护。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public AiChatModels.StartedRun beginOrReuse(Long sessionId, Long studentId, String requestId,
                                                String traceId, String question) {
        AiChatModels.RunSnapshot snapshot =
                mapper.selectRunByRequestId(requestId, sessionId, studentId);
        if (snapshot != null) {
            return fromSnapshot(snapshot);
        }
        return begin(sessionId, studentId, requestId, traceId, question);
    }

    /** 查询已经持久化的幂等运行；并发重试尚未落库时可能返回 null。 */
    public AiChatModels.StartedRun findExisting(Long sessionId, Long studentId, String requestId) {
        AiChatModels.RunSnapshot snapshot =
                mapper.selectRunByRequestId(requestId, sessionId, studentId);
        return snapshot == null ? null : fromSnapshot(snapshot);
    }

    /** 保存完整回答，并且只允许仍在生成的运行进入成功状态。 */
    @Transactional(rollbackFor = Exception.class)
    public Long succeed(Long runId, Long sessionId, Long studentId, String answer,
                        String model, Integer outputTokens, String routeMode,
                        List<AiChatModels.ReferenceVo> references) {
        AiChatRunState.PROCESSING.requireTransitionTo(AiChatRunState.SUCCEEDED);
        AiChatModels.MessageEntity assistant = message(
                sessionId, "assistant", answer, model, outputTokens);
        requireOne(mapper.insertMessage(assistant));
        if (mapper.completeRun(runId, assistant.getId(), model, outputTokens, routeMode) != 1) {
            // 抛出异常会回滚刚插入的 assistant，防止停止后迟到的 done 产生正式回答。
            throw new IllegalStateException("问答运行已经结束，不能再次标记为成功");
        }
        // 引用与回答处于同一事务：任何一条保存失败都会回滚完整回答和运行状态。
        for (AiChatModels.ReferenceVo reference : safeReferences(references)) {
            reference.setRunId(runId);
            requireOne(mapper.insertReference(reference));
        }
        requireOne(mapper.touchSession(sessionId, studentId));
        return assistant.getId();
    }

    /** 把仍在生成的运行标记为失败；终态运行保持原状态。 */
    @Transactional(rollbackFor = Exception.class)
    public boolean fail(Long runId, String errorCode, String errorMessage, String partialContent) {
        AiChatRunState.PROCESSING.requireTransitionTo(AiChatRunState.FAILED);
        return mapper.failRun(runId, errorCode, errorMessage, partialContent) == 1;
    }

    /** 把仍在生成的运行标记为已停止，并保留仅供展示的部分内容。 */
    @Transactional(rollbackFor = Exception.class)
    public boolean stop(Long runId, String partialContent, String model) {
        AiChatRunState.PROCESSING.requireTransitionTo(AiChatRunState.STOPPED);
        return mapper.stopRun(runId, partialContent, model) == 1;
    }

    private AiChatModels.MessageEntity message(Long sessionId, String role, String content,
                                                String model, Integer tokens) {
        AiChatModels.MessageEntity entity = new AiChatModels.MessageEntity();
        entity.setSessionId(sessionId);
        entity.setRole(role);
        entity.setContent(content);
        entity.setModel(model);
        entity.setTokens(tokens);
        return entity;
    }

    private AiChatModels.StartedRun fromSnapshot(AiChatModels.RunSnapshot snapshot) {
        AiChatModels.StartedRun result = new AiChatModels.StartedRun();
        result.setRunId(snapshot.getRunId());
        result.setUserMessageId(snapshot.getUserMessageId());
        result.setRequestId(snapshot.getRequestId());
        result.setTraceId(snapshot.getTraceId());
        result.setStatus(snapshot.getStatus());
        result.setNewRun(false);
        result.setAnswer(snapshot.getAnswer());
        result.setModel(snapshot.getModel());
        result.setOutputTokens(snapshot.getOutputTokens());
        result.setRouteMode(snapshot.getRouteMode());
        result.setReferences(safeReferences(mapper.selectReferencesByRun(snapshot.getRunId())));
        return result;
    }

    /** Python 不返回引用时按空集合处理，避免成功事务出现空指针。 */
    private List<AiChatModels.ReferenceVo> safeReferences(
            List<AiChatModels.ReferenceVo> references) {
        return references == null ? List.of() : references;
    }

    private void requireOne(int affectedRows) {
        if (affectedRows != 1) {
            throw BusinessException.of(CommonCode.AI_CHAT_OPERATION_FAILED);
        }
    }

    /** 首次提问用问题摘要作为会话标题。 */
    private String buildTitle(String question) {
        return question.length() <= 30 ? question : question.substring(0, 30) + "...";
    }
}
