package com.lzh.models.aichat;

import com.lzh.models.aichat.mapper.AiChatMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

/** 通过运行模块的公开接口验证用户消息、运行记录和完整回答的短事务行为。 */
@ExtendWith(MockitoExtension.class)
class AiChatRunCoordinatorTest {

    @Mock
    private AiChatMapper mapper;

    @Test
    void beginPersistsUserMessageAndProcessingRun() {
        AiChatRunCoordinator coordinator = new AiChatRunCoordinator(mapper);
        when(mapper.insertMessage(any())).thenAnswer(invocation -> {
            AiChatModels.MessageEntity message = invocation.getArgument(0);
            message.setId(21L);
            return 1;
        });
        when(mapper.insertRun(any())).thenAnswer(invocation -> {
            AiChatModels.RunEntity run = invocation.getArgument(0);
            run.setId(31L);
            return 1;
        });
        when(mapper.updateSessionAfterUserMessage(8L, 5L, "JVM是什么")).thenReturn(1);

        AiChatModels.StartedRun started = coordinator.begin(
                8L, 5L, "request-1", "trace-1", "JVM是什么");

        assertEquals(31L, started.getRunId());
        assertEquals(21L, started.getUserMessageId());
        assertEquals("request-1", started.getRequestId());
        assertEquals(AiChatRunState.PROCESSING.name(), started.getStatus());
    }

    @Test
    void lateSuccessCannotOverwriteStoppedRun() {
        AiChatRunCoordinator coordinator = new AiChatRunCoordinator(mapper);
        when(mapper.insertMessage(any())).thenAnswer(invocation -> {
            AiChatModels.MessageEntity message = invocation.getArgument(0);
            message.setId(41L);
            return 1;
        });
        when(mapper.completeRun(31L, 41L, "qwen", 30, "DIRECT")).thenReturn(0);

        assertThrows(IllegalStateException.class,
                () -> coordinator.succeed(
                        31L, 8L, 5L, "完整回答", "qwen", 30, "DIRECT", List.of()));
    }

    @Test
    void stopKeepsPartialContentOutsideAssistantMessages() {
        AiChatRunCoordinator coordinator = new AiChatRunCoordinator(mapper);
        when(mapper.stopRun(31L, "已经生成的部分", "qwen")).thenReturn(1);

        assertTrue(coordinator.stop(31L, "已经生成的部分", "qwen"));
    }

    @Test
    void successPersistsReferenceSnapshotInTheSameOperation() {
        AiChatRunCoordinator coordinator = new AiChatRunCoordinator(mapper);
        when(mapper.insertMessage(any())).thenAnswer(invocation -> {
            AiChatModels.MessageEntity message = invocation.getArgument(0);
            message.setId(41L);
            return 1;
        });
        when(mapper.completeRun(31L, 41L, "qwen", 30, "RAG")).thenReturn(1);
        when(mapper.insertReference(any())).thenReturn(1);
        when(mapper.touchSession(8L, 5L)).thenReturn(1);
        AiChatModels.ReferenceVo reference = new AiChatModels.ReferenceVo();
        reference.setKnowledgeBaseId(1L);
        reference.setDocumentId(2L);
        reference.setDocumentName("手册.md");
        reference.setNodeId("node-1");
        reference.setChunkIndex(3);
        reference.setRankNo(1);
        reference.setDisplayText("请假需要审批");

        Long messageId = coordinator.succeed(
                31L, 8L, 5L, "请先提交申请", "qwen", 30, "RAG", List.of(reference));

        assertEquals(41L, messageId);
        ArgumentCaptor<AiChatModels.ReferenceVo> saved =
                ArgumentCaptor.forClass(AiChatModels.ReferenceVo.class);
        verify(mapper).insertReference(saved.capture());
        assertEquals(31L, saved.getValue().getRunId());
        assertEquals("请假需要审批", saved.getValue().getDisplayText());
    }

    @Test
    void repeatedSucceededRequestReplaysSavedAnswerWithoutNewMessages() {
        AiChatRunCoordinator coordinator = new AiChatRunCoordinator(mapper);
        AiChatModels.RunSnapshot snapshot = new AiChatModels.RunSnapshot();
        snapshot.setRunId(31L);
        snapshot.setSessionId(8L);
        snapshot.setStudentId(5L);
        snapshot.setRequestId("request-1");
        snapshot.setTraceId("trace-1");
        snapshot.setStatus(AiChatRunState.SUCCEEDED.name());
        snapshot.setAnswer("已经保存的回答");
        snapshot.setModel("qwen");
        snapshot.setOutputTokens(12);
        when(mapper.selectRunByRequestId("request-1", 8L, 5L)).thenReturn(snapshot);

        AiChatModels.StartedRun result = coordinator.beginOrReuse(
                8L, 5L, "request-1", "new-trace", "重复问题");

        assertFalse(result.isNewRun());
        assertEquals(AiChatRunState.SUCCEEDED.name(), result.getStatus());
        assertEquals("已经保存的回答", result.getAnswer());
    }
}
