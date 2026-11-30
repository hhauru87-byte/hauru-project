package com.lzh.models.aichat;

import com.lzh.models.aichat.mapper.AiChatMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.time.LocalDateTime;

/**
 * AI 问答启动恢复器。
 *
 * <p>应用进程重启后，旧进程不可能再完成先前的模型调用，因此把遗留的
 * PROCESSING 运行明确标记为失败，学生刷新后即可看到原因并使用新 requestId 重试。</p>
 */
@Slf4j
@Component
@Order(130)
public class AiChatRunRecovery implements ApplicationRunner {

    private final AiChatMapper mapper;
    private final AiChatRunCoordinator coordinator;
    private final AiChatSessionLock sessionLock;
    private final AiChatEnterpriseProperties properties;

    public AiChatRunRecovery(AiChatMapper mapper, AiChatRunCoordinator coordinator,
                             AiChatSessionLock sessionLock,
                             AiChatEnterpriseProperties properties) {
        this.mapper = mapper;
        this.coordinator = coordinator;
        this.sessionLock = sessionLock;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<AiChatModels.RunLease> orphanedRuns = mapper.selectProcessingRuns();
        recover(orphanedRuns, "SERVER_RESTARTED", "服务已重启，请重新提问");
        if (!orphanedRuns.isEmpty()) {
            log.warn("应用启动时已恢复 {} 条遗留AI问答运行", orphanedRuns.size());
        }
    }

    /**
     * 每分钟回收一次超时运行。
     *
     * <p>它处理的是“进程仍在但模型回调永久丢失”的场景；数据库状态更新和
     * Redis compare-and-delete 共同保证不会覆盖已经完成的新请求。</p>
     */
    @Scheduled(fixedDelay = 60_000L, initialDelay = 60_000L)
    public void recoverTimedOutRuns() {
        LocalDateTime deadline = LocalDateTime.now()
                .minusSeconds(Math.max(30, properties.getProcessingTimeoutSeconds()));
        List<AiChatModels.RunLease> staleRuns =
                mapper.selectStaleProcessingRuns(deadline);
        recover(staleRuns, "TIMEOUT", "AI回答超时，请重新生成");
        if (!staleRuns.isEmpty()) {
            log.warn("定时任务已恢复 {} 条超时AI问答运行", staleRuns.size());
        }
    }

    private void recover(List<AiChatModels.RunLease> runs,
                         String errorCode, String errorMessage) {
        for (AiChatModels.RunLease run : runs) {
            try {
                coordinator.fail(run.getRunId(), errorCode, errorMessage, null);
            } finally {
                // compare-and-delete 会校验 requestId，不会误删后来新请求取得的锁。
                sessionLock.release(run.getSessionId(), run.getRequestId());
            }
        }
    }
}
