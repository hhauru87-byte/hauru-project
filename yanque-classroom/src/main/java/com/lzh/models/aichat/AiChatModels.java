package com.lzh.models.aichat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 问答模块使用的请求、响应和数据传输模型。
 *
 * <p>模型集中放置，便于初学者从接口请求一直看到 Python 调用参数。</p>
 */
public final class AiChatModels {

    private AiChatModels() {
    }

    /** 创建问答会话的请求。 */
    @Data
    public static class CreateSessionReq {
        @Size(max = 100, message = "会话标题不能超过100个字符")
        private String title;
    }

    /** 发送给 AI 的本轮问题。 */
    @Data
    public static class SendMessageReq {
        @NotBlank(message = "请输入要咨询的问题")
        @Size(max = 2000, message = "问题内容不能超过2000个字符")
        private String message;

        /** 前端为每次流式问答生成的唯一编号，用于精确停止当前回答。 */
        @Size(max = 64, message = "请求编号不能超过64个字符")
        private String requestId;
    }

    /** AI 会话表写入模型。 */
    @Data
    public static class SessionEntity {
        private Long id;
        private Long studentId;
        private String title;
        private String status;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    /** 学生端左侧会话列表响应。 */
    @Data
    public static class SessionVo {
        private Long id;
        private String title;
        private String status;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    /** 学生端聊天消息响应。 */
    @Data
    public static class MessageVo {
        private Long id;
        private Long sessionId;
        private String role;
        private String content;
        private String model;
        private Integer tokens;
        private LocalDateTime createdAt;
    }

    /** 写入消息表时使用的模型，包含数据库生成的消息 ID。 */
    @Data
    public static class MessageEntity {
        private Long id;
        private Long sessionId;
        private String role;
        private String content;
        private String model;
        private Integer tokens;
    }

    /** 一次问答运行的数据库写入模型。 */
    @Data
    public static class RunEntity {
        private Long id;
        private String requestId;
        private String traceId;
        private Long sessionId;
        private Long studentId;
        private Long userMessageId;
        private Long assistantMessageId;
        private String status;
        private String partialContent;
        private String model;
        private Integer outputTokens;
        private String errorCode;
        private String errorMessage;
        private LocalDateTime startedAt;
        private LocalDateTime finishedAt;
    }

    /** 学生刷新会话时读取的问答运行状态。 */
    @Data
    public static class RunVo {
        private Long id;
        private String requestId;
        private String traceId;
        private Long sessionId;
        private Long userMessageId;
        private Long assistantMessageId;
        private String status;
        private String partialContent;
        private String model;
        private String routeMode;
        private Integer outputTokens;
        private String errorCode;
        private String errorMessage;
        private LocalDateTime startedAt;
        private LocalDateTime finishedAt;
        /** 回答生成当时实际采用的知识片段快照。 */
        private List<ReferenceVo> references = new ArrayList<>();
    }

    /** 建立运行后交还给问答编排流程的稳定标识。 */
    @Data
    public static class StartedRun {
        private Long runId;
        private Long userMessageId;
        private String requestId;
        private String traceId;
        private String status;
        /** true 表示本次调用真正创建了运行，false 表示命中已有幂等结果。 */
        private boolean newRun;
        /** 命中成功运行时携带已经保存的完整答案。 */
        private String answer;
        private String model;
        private Integer outputTokens;
        private String routeMode;
        private List<ReferenceVo> references = new ArrayList<>();
    }

    /** 按 requestId 查询到的持久化运行快照，用于幂等判断和成功答案重放。 */
    @Data
    public static class RunSnapshot {
        private Long runId;
        private String requestId;
        private String traceId;
        private Long sessionId;
        private Long studentId;
        private Long userMessageId;
        private String status;
        private String answer;
        private String model;
        private Integer outputTokens;
        private String routeMode;
        private String errorCode;
        private String errorMessage;
    }

    /** 服务重启时用于清理遗留运行和对应 Redis 锁的最小数据。 */
    @Data
    public static class RunLease {
        private Long runId;
        private Long sessionId;
        private String requestId;
    }

    /** 发送给 Python 的历史消息。 */
    @Data
    public static class HistoryMessage {
        private String role;
        private String content;
    }

    /** 一轮已经成功的完整问答；失败和停止运行不会进入该模型。 */
    @Data
    public static class SuccessfulTurn {
        private Long runId;
        private String userContent;
        private String assistantContent;
    }

    /** 会话较早成功问答的持久化摘要，version 用于并发更新校验。 */
    @Data
    public static class ConversationSummary {
        private Long sessionId;
        private Long studentId;
        private String summaryText;
        private Integer summaryVersion;
        private Long summarizedRunId;
    }

    /** Java 调用 Python 时的请求正文。 */
    @Data
    public static class PythonChatReq {
        private String message;
        private List<HistoryMessage> history;
        /** 当前登录学生 ID，只由 Java 登录上下文赋值，前端和模型都不能指定。 */
        private Long studentId;
        /** 当前已发布的学生问答系统提示词；未发布时由 Python 使用安全默认值。 */
        private String systemPrompt;
        /** 记录本轮实际使用的模板编码，便于排查提示词版本。 */
        private String promptCode;
        /** 记录本轮实际使用的已发布版本号。 */
        private Integer promptVersionNo;
        /** 当前先传全部启用且至少有一份已索引文档的知识库 ID。 */
        private List<String> knowledgeBaseIds;
        /** Java 根据当前登录学生计算的工具白名单，Python 只能从中选择。 */
        private List<String> allowedTools;
        /** 较早成功问答的本地压缩摘要；不包含失败、停止或生成中的内容。 */
        private String conversationSummary;
    }

    /** Python 非流式接口返回的完整回答。 */
    @Data
    public static class PythonChatRes {
        private String answer;
        private String model;
        private Integer tokens;
        /** Python 最终采用的问答路径：DIRECT、RAG、TOOL 或 RAG_TOOL。 */
        private String mode;
        private List<ReferenceVo> references = new ArrayList<>();
    }

    /** Java 成功保存 DIRECT 回答后，通知 Python 写入语义缓存。 */
    @Data
    public static class PythonSemanticCacheReq {
        private String question;
        private String answer;
        private Long studentId;
        private String mode;
        private String promptCode;
        private Integer promptVersionNo;
    }

    /** Java 非流式接口返回给学生端的本轮结果。 */
    @Data
    public static class ChatReplyVo {
        private String requestId;
        private String traceId;
        private String status;
        private String answer;
        private String model;
        private Integer tokens;
        /** 本轮最终采用的问答路径。 */
        private String mode;
        private List<ReferenceVo> references = new ArrayList<>();
    }

    /** Python、Java、数据库和前端共享的一条生成时引用快照。 */
    @Data
    public static class ReferenceVo {
        private Long id;
        private Long runId;
        private Long knowledgeBaseId;
        private Long documentId;
        private String documentName;
        private String nodeId;
        private Integer chunkIndex;
        private Integer rankNo;
        private BigDecimal vectorScore;
        private BigDecimal rerankScore;
        private String headerPath;
        private String displayText;
    }
}
