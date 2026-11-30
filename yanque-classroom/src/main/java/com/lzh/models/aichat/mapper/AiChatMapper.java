package com.lzh.models.aichat.mapper;

import com.lzh.models.aichat.AiChatModels;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.time.LocalDateTime;

/** AI 问答会话和消息的数据访问接口。 */
public interface AiChatMapper {

    /** 新增一个属于当前学生的问答会话。 */
    int insertSession(AiChatModels.SessionEntity entity);

    /** 根据会话 ID 和学生 ID 查询有效会话，用于校验数据归属。 */
    AiChatModels.SessionEntity selectOwnedSession(@Param("sessionId") Long sessionId,
                                                   @Param("studentId") Long studentId);

    /** 查询当前学生的有效会话列表。 */
    List<AiChatModels.SessionVo> selectSessions(@Param("studentId") Long studentId);

    /** 查询一个会话下的全部消息。 */
    List<AiChatModels.MessageVo> selectMessages(@Param("sessionId") Long sessionId);

    /** 查询属于当前学生指定会话的全部问答运行。 */
    List<AiChatModels.RunVo> selectRuns(@Param("sessionId") Long sessionId,
                                        @Param("studentId") Long studentId);

    /** 一次读取会话内全部引用，Service 按 runId 分组，避免逐运行查询。 */
    List<AiChatModels.ReferenceVo> selectReferencesBySession(
            @Param("sessionId") Long sessionId,
            @Param("studentId") Long studentId);

    /** 幂等重放时读取一条运行已经保存的引用。 */
    List<AiChatModels.ReferenceVo> selectReferencesByRun(@Param("runId") Long runId);

    /** 按幂等编号查询当前学生当前会话中的运行，并带回已成功保存的答案。 */
    AiChatModels.RunSnapshot selectRunByRequestId(@Param("requestId") String requestId,
                                                   @Param("sessionId") Long sessionId,
                                                   @Param("studentId") Long studentId);

    /** 查询服务启动前遗留的全部正在生成运行。 */
    List<AiChatModels.RunLease> selectProcessingRuns();

    /** 定时查询超过合理生成时长仍处于 PROCESSING 的运行。 */
    List<AiChatModels.RunLease> selectStaleProcessingRuns(
            @Param("deadline") LocalDateTime deadline);

    /** 查询本轮问题之前最近的历史消息。 */
    List<AiChatModels.HistoryMessage> selectRecentHistory(@Param("sessionId") Long sessionId,
                                                          @Param("limit") int limit);

    /** 查询摘要游标之后的成功完整问答，失败和停止运行天然排除。 */
    List<AiChatModels.SuccessfulTurn> selectSuccessfulTurnsAfter(
            @Param("sessionId") Long sessionId,
            @Param("studentId") Long studentId,
            @Param("afterRunId") Long afterRunId);

    /** 查询最近 N 轮成功完整问答，作为模型的原始短期记忆。 */
    List<AiChatModels.SuccessfulTurn> selectLatestSuccessfulTurns(
            @Param("sessionId") Long sessionId,
            @Param("studentId") Long studentId,
            @Param("limit") int limit);

    /** 查询当前会话已经持久化的较早历史摘要。 */
    AiChatModels.ConversationSummary selectConversationSummary(
            @Param("sessionId") Long sessionId,
            @Param("studentId") Long studentId);

    int insertConversationSummary(AiChatModels.ConversationSummary summary);

    /** 只允许基于读取时版本推进摘要，防止并发覆盖更新。 */
    int updateConversationSummary(
            @Param("sessionId") Long sessionId,
            @Param("studentId") Long studentId,
            @Param("expectedVersion") Integer expectedVersion,
            @Param("summaryText") String summaryText,
            @Param("summarizedRunId") Long summarizedRunId);

    /** 查询学生问答当前允许检索的全部启用知识库。 */
    List<Long> selectSearchableKnowledgeBaseIds();

    /** 保存一条用户或 AI 消息，并回填数据库生成的消息 ID。 */
    int insertMessage(AiChatModels.MessageEntity entity);

    /** 新增正在生成的问答运行，并回填运行 ID。 */
    int insertRun(AiChatModels.RunEntity entity);

    /** 仅把仍为 PROCESSING 的运行更新为成功。 */
    int completeRun(@Param("runId") Long runId,
                    @Param("assistantMessageId") Long assistantMessageId,
                    @Param("model") String model,
                    @Param("outputTokens") Integer outputTokens,
                    @Param("routeMode") String routeMode);

    /** 在成功事务内保存一条生成时引用快照。 */
    int insertReference(AiChatModels.ReferenceVo reference);

    /** 仅把仍为 PROCESSING 的运行更新为失败。 */
    int failRun(@Param("runId") Long runId,
                @Param("errorCode") String errorCode,
                @Param("errorMessage") String errorMessage,
                @Param("partialContent") String partialContent);

    /** 仅把仍为 PROCESSING 的运行更新为已停止。 */
    int stopRun(@Param("runId") Long runId,
                @Param("partialContent") String partialContent,
                @Param("model") String model);

    /** 首次提问时生成标题，并更新会话最后活动时间。 */
    int updateSessionAfterUserMessage(@Param("sessionId") Long sessionId,
                                      @Param("studentId") Long studentId,
                                      @Param("title") String title);

    /** AI 回答保存后更新会话最后活动时间。 */
    int touchSession(@Param("sessionId") Long sessionId,
                     @Param("studentId") Long studentId);
}
