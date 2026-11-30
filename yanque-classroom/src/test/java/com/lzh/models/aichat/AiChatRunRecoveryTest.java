package com.lzh.models.aichat;

import com.lzh.models.aichat.mapper.AiChatMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.time.LocalDateTime;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

/** 验证服务重启会结束旧进程遗留的 PROCESSING 运行并释放对应会话锁。 */
class AiChatRunRecoveryTest {

    @Test
    void startupFailsOrphanedRunsAndReleasesLocks() {
        AiChatMapper mapper = mock(AiChatMapper.class);
        AiChatRunCoordinator coordinator = mock(AiChatRunCoordinator.class);
        AiChatSessionLock lock = mock(AiChatSessionLock.class);
        AiChatModels.RunLease orphan = new AiChatModels.RunLease();
        orphan.setRunId(31L);
        orphan.setSessionId(8L);
        orphan.setRequestId("request-1");
        when(mapper.selectProcessingRuns()).thenReturn(List.of(orphan));
        when(coordinator.fail(31L, "SERVER_RESTARTED",
                "服务已重启，请重新提问", null)).thenReturn(true);

        new AiChatRunRecovery(
                mapper, coordinator, lock, new AiChatEnterpriseProperties()).run(null);

        verify(lock).release(8L, "request-1");
    }

    @Test
    void scheduledRecoveryFailsOnlyStaleProcessingRunsAsTimeout() {
        AiChatMapper mapper = mock(AiChatMapper.class);
        AiChatRunCoordinator coordinator = mock(AiChatRunCoordinator.class);
        AiChatSessionLock lock = mock(AiChatSessionLock.class);
        AiChatModels.RunLease stale = new AiChatModels.RunLease();
        stale.setRunId(41L);
        stale.setSessionId(9L);
        stale.setRequestId("request-timeout");
        when(mapper.selectStaleProcessingRuns(any(LocalDateTime.class)))
                .thenReturn(List.of(stale));

        new AiChatRunRecovery(
                mapper, coordinator, lock, new AiChatEnterpriseProperties())
                .recoverTimedOutRuns();

        verify(coordinator).fail(
                41L, "TIMEOUT", "AI回答超时，请重新生成", null);
        verify(lock).release(9L, "request-timeout");
    }
}
