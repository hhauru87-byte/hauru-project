package com.lzh.models.aichat;

import com.lzh.models.aichat.mapper.AiChatMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 长对话上下文模块。
 *
 * <p>只把成功完整问答交给模型；较早内容达到阈值后在 Java 本地压缩并持久化，
 * 最近五轮始终保留原文。摘要更新使用版本号，避免并发请求互相覆盖。</p>
 */
@Slf4j
@Service
public class AiChatHistoryContextService {

    private static final int SUMMARY_MAX_CHARS = 16_000;
    private static final int QUESTION_MAX_CHARS = 240;
    private static final int ANSWER_MAX_CHARS = 600;
    private final AiChatMapper mapper;
    private final AiChatEnterpriseProperties properties;

    public AiChatHistoryContextService(AiChatMapper mapper,
                                       AiChatEnterpriseProperties properties) {
        this.mapper = mapper;
        this.properties = properties;
    }

    /** 为本轮问答准备“旧摘要 + 最近完整成功问答”。 */
    public ConversationContext prepare(Long sessionId, Long studentId) {
        AiChatModels.ConversationSummary summary =
                mapper.selectConversationSummary(sessionId, studentId);
        long summarizedRunId = summary == null || summary.getSummarizedRunId() == null
                ? 0L : summary.getSummarizedRunId();
        List<AiChatModels.SuccessfulTurn> unsummarized =
                mapper.selectSuccessfulTurnsAfter(sessionId, studentId, summarizedRunId);
        int retainedRounds = Math.max(1, properties.getRecentSuccessfulRounds());
        int compressibleCount = Math.max(0, unsummarized.size() - retainedRounds);

        if (compressibleCount > 0) {
            List<AiChatModels.SuccessfulTurn> compressible =
                    unsummarized.subList(0, compressibleCount);
            if (estimateTokens(compressible) >= properties.getSummaryTriggerTokens()) {
                summary = persistCompressedSummary(sessionId, studentId, summary, compressible);
            }
        }

        List<AiChatModels.SuccessfulTurn> latest = mapper.selectLatestSuccessfulTurns(
                sessionId, studentId, retainedRounds);
        return new ConversationContext(
                flatten(latest), summary == null ? null : summary.getSummaryText());
    }

    private AiChatModels.ConversationSummary persistCompressedSummary(
            Long sessionId,
            Long studentId,
            AiChatModels.ConversationSummary current,
            List<AiChatModels.SuccessfulTurn> turns) {
        String compressed = compressLocally(
                current == null ? null : current.getSummaryText(), turns);
        Long lastRunId = turns.get(turns.size() - 1).getRunId();
        if (current == null) {
            AiChatModels.ConversationSummary created = new AiChatModels.ConversationSummary();
            created.setSessionId(sessionId);
            created.setStudentId(studentId);
            created.setSummaryText(compressed);
            created.setSummaryVersion(1);
            created.setSummarizedRunId(lastRunId);
            try {
                if (mapper.insertConversationSummary(created) == 1) return created;
            } catch (DuplicateKeyException exception) {
                log.info("会话摘要已被并发请求创建，重新读取，会话ID：{}", sessionId);
            }
        } else if (mapper.updateConversationSummary(
                sessionId, studentId, current.getSummaryVersion(),
                compressed, lastRunId) == 1) {
            current.setSummaryText(compressed);
            current.setSummaryVersion(current.getSummaryVersion() + 1);
            current.setSummarizedRunId(lastRunId);
            return current;
        } else {
            log.info("会话摘要版本已变化，使用数据库中的最新版本，会话ID：{}", sessionId);
        }
        return mapper.selectConversationSummary(sessionId, studentId);
    }

    /**
     * 本地结构化压缩，不把历史额外发送给外部服务。
     * 每轮只保留问题和答案开头的关键片段，并限制摘要总体积。
     */
    String compressLocally(String previousSummary, List<AiChatModels.SuccessfulTurn> turns) {
        StringBuilder summary = new StringBuilder();
        if (previousSummary != null && !previousSummary.isBlank()) {
            summary.append(previousSummary.strip()).append('\n');
        }
        for (AiChatModels.SuccessfulTurn turn : turns) {
            summary.append("- 学生：")
                    .append(abbreviate(turn.getUserContent(), QUESTION_MAX_CHARS))
                    .append("\n  助手：")
                    .append(abbreviate(turn.getAssistantContent(), ANSWER_MAX_CHARS))
                    .append('\n');
        }
        if (summary.length() <= SUMMARY_MAX_CHARS) return summary.toString().strip();
        return "较早摘要已截断：\n" + summary.substring(summary.length() - SUMMARY_MAX_CHARS);
    }

    /** 粗略按两个字符一个 token 估算，只用于触发阈值，不用于计费。 */
    int estimateTokens(List<AiChatModels.SuccessfulTurn> turns) {
        long characters = 0;
        for (AiChatModels.SuccessfulTurn turn : turns) {
            characters += codePoints(turn.getUserContent());
            characters += codePoints(turn.getAssistantContent());
        }
        return (int) Math.min(Integer.MAX_VALUE, Math.max(1L, (characters + 1L) / 2L));
    }

    private int codePoints(String content) {
        return content == null ? 0 : content.codePointCount(0, content.length());
    }

    private String abbreviate(String content, int maxChars) {
        String value = content == null ? "" : content.strip();
        if (value.length() <= maxChars) return value;
        return value.substring(0, maxChars) + "…";
    }

    private List<AiChatModels.HistoryMessage> flatten(
            List<AiChatModels.SuccessfulTurn> turns) {
        List<AiChatModels.HistoryMessage> history = new ArrayList<>();
        for (AiChatModels.SuccessfulTurn turn : turns) {
            history.add(historyMessage("user", turn.getUserContent()));
            history.add(historyMessage("assistant", turn.getAssistantContent()));
        }
        return history;
    }

    private AiChatModels.HistoryMessage historyMessage(String role, String content) {
        AiChatModels.HistoryMessage message = new AiChatModels.HistoryMessage();
        message.setRole(role);
        message.setContent(content);
        return message;
    }

    /** 本轮发送给 Python 的稳定上下文。 */
    public record ConversationContext(
            List<AiChatModels.HistoryMessage> recentHistory,
            String summary) {
    }
}
