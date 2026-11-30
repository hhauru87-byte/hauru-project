package com.lzh.models.aichat;

import com.lzh.models.aichat.mapper.AiChatMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 验证长对话只保留成功问答，并在阈值处压缩较早内容。 */
@ExtendWith(MockitoExtension.class)
class AiChatHistoryContextServiceTest {

    @Mock
    private AiChatMapper mapper;
    private AiChatEnterpriseProperties properties;
    private AiChatHistoryContextService service;

    @BeforeEach
    void setUp() {
        properties = new AiChatEnterpriseProperties();
        properties.setRecentSuccessfulRounds(5);
        service = new AiChatHistoryContextService(mapper, properties);
    }

    @Test
    void belowThresholdKeepsRecentFiveRoundsWithoutCreatingSummary() {
        properties.setSummaryTriggerTokens(5);
        List<AiChatModels.SuccessfulTurn> all = turns(1, 6);
        when(mapper.selectConversationSummary(8L, 5L)).thenReturn(null);
        when(mapper.selectSuccessfulTurnsAfter(8L, 5L, 0L)).thenReturn(all);
        when(mapper.selectLatestSuccessfulTurns(8L, 5L, 5))
                .thenReturn(all.subList(1, 6));

        AiChatHistoryContextService.ConversationContext context = service.prepare(8L, 5L);

        assertNull(context.summary());
        assertEquals(10, context.recentHistory().size());
        assertEquals("问题2", context.recentHistory().get(0).getContent());
        assertEquals("回答6", context.recentHistory().get(9).getContent());
        verify(mapper, never()).insertConversationSummary(any());
    }

    @Test
    void reachingThresholdCompressesOnlyRoundsBeforeRecentFive() {
        // “问题1 + 回答1”共 6 个中文字符，估算为 3 token，正好触发边界。
        properties.setSummaryTriggerTokens(3);
        List<AiChatModels.SuccessfulTurn> all = turns(1, 6);
        when(mapper.selectConversationSummary(8L, 5L)).thenReturn(null);
        when(mapper.selectSuccessfulTurnsAfter(8L, 5L, 0L)).thenReturn(all);
        when(mapper.insertConversationSummary(any())).thenReturn(1);
        when(mapper.selectLatestSuccessfulTurns(8L, 5L, 5))
                .thenReturn(all.subList(1, 6));

        AiChatHistoryContextService.ConversationContext context = service.prepare(8L, 5L);

        ArgumentCaptor<AiChatModels.ConversationSummary> saved =
                ArgumentCaptor.forClass(AiChatModels.ConversationSummary.class);
        verify(mapper).insertConversationSummary(saved.capture());
        assertEquals(1L, saved.getValue().getSummarizedRunId());
        assertEquals(1, saved.getValue().getSummaryVersion());
        assertTrue(context.summary().contains("问题1"));
        assertEquals("问题2", context.recentHistory().get(0).getContent());
        assertEquals("回答6", context.recentHistory().get(9).getContent());
    }

    @Test
    void existingSummaryUsesVersionCompareAndSet() {
        properties.setSummaryTriggerTokens(3);
        AiChatModels.ConversationSummary current = new AiChatModels.ConversationSummary();
        current.setSessionId(8L);
        current.setStudentId(5L);
        current.setSummaryText("旧摘要");
        current.setSummaryVersion(3);
        current.setSummarizedRunId(1L);
        List<AiChatModels.SuccessfulTurn> remaining = turns(2, 7);
        when(mapper.selectConversationSummary(8L, 5L)).thenReturn(current);
        when(mapper.selectSuccessfulTurnsAfter(8L, 5L, 1L)).thenReturn(remaining);
        when(mapper.updateConversationSummary(
                org.mockito.ArgumentMatchers.eq(8L),
                org.mockito.ArgumentMatchers.eq(5L),
                org.mockito.ArgumentMatchers.eq(3), any(),
                org.mockito.ArgumentMatchers.eq(2L))).thenReturn(1);
        when(mapper.selectLatestSuccessfulTurns(8L, 5L, 5))
                .thenReturn(remaining.subList(1, 6));

        AiChatHistoryContextService.ConversationContext context = service.prepare(8L, 5L);

        assertTrue(context.summary().contains("旧摘要"));
        assertTrue(context.summary().contains("问题2"));
        assertEquals(4, current.getSummaryVersion());
        assertEquals(2L, current.getSummarizedRunId());
    }

    /** 构造 Mapper 已筛选出的完整成功问答；失败和停止运行不会进入该列表。 */
    private List<AiChatModels.SuccessfulTurn> turns(int firstId, int lastId) {
        List<AiChatModels.SuccessfulTurn> result = new ArrayList<>();
        for (int id = firstId; id <= lastId; id++) {
            AiChatModels.SuccessfulTurn turn = new AiChatModels.SuccessfulTurn();
            turn.setRunId((long) id);
            turn.setUserContent("问题" + id);
            turn.setAssistantContent("回答" + id);
            result.add(turn);
        }
        return result;
    }
}
