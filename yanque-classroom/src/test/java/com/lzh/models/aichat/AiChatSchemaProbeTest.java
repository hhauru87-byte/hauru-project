package com.lzh.models.aichat;

import com.lzh.models.aichat.mapper.AiChatMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * AI 问答数据库只读探针，确认用户已经创建的会话表和消息表可被 Mapper 正常查询。
 */
@SpringBootTest
class AiChatSchemaProbeTest {

    @Autowired
    private AiChatMapper aiChatMapper;

    /**
     * 使用不存在的 ID 执行只读查询，既验证表结构又不会修改业务数据。
     */
    @Test
    void aiChatTablesMatchMapper() {
        assertNotNull(aiChatMapper.selectSessions(Long.MAX_VALUE));
        assertNotNull(aiChatMapper.selectMessages(Long.MAX_VALUE));
        assertNotNull(aiChatMapper.selectRecentHistory(Long.MAX_VALUE, 20));
        // 两个查询都只联结 SUCCEEDED 且拥有完整用户/助手消息的运行。
        assertNotNull(aiChatMapper.selectSuccessfulTurnsAfter(
                Long.MAX_VALUE, Long.MAX_VALUE, 0L));
        assertNotNull(aiChatMapper.selectLatestSuccessfulTurns(
                Long.MAX_VALUE, Long.MAX_VALUE, 5));
        assertNull(aiChatMapper.selectConversationSummary(Long.MAX_VALUE, Long.MAX_VALUE));
        assertNotNull(aiChatMapper.selectRuns(Long.MAX_VALUE, Long.MAX_VALUE));
        assertNotNull(aiChatMapper.selectReferencesBySession(Long.MAX_VALUE, Long.MAX_VALUE));
        assertNotNull(aiChatMapper.selectReferencesByRun(Long.MAX_VALUE));
        assertNull(aiChatMapper.selectRunByRequestId(
                "schema-probe-missing", Long.MAX_VALUE, Long.MAX_VALUE));
        assertNotNull(aiChatMapper.selectProcessingRuns());
        assertNotNull(aiChatMapper.selectStaleProcessingRuns(
                java.time.LocalDateTime.now().minusYears(100)));
    }
}
