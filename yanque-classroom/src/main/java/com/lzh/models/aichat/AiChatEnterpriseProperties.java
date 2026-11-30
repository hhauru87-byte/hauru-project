package com.lzh.models.aichat;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 企业级 AI 问答的可调整保护参数；不包含任何模型密钥。 */
@Data
@Component
@ConfigurationProperties(prefix = "ai-chat.enterprise")
public class AiChatEnterpriseProperties {
    /** 每名学生一分钟内允许真正发起的最大问答数。 */
    private int rateLimitPerMinute = 10;
    /** 每名学生每天允许累计的模型 token 数。 */
    private long dailyTokenQuota = 100_000L;
    /** AI HTTP 异步任务线程池的常驻线程数。 */
    private int executorCoreSize = 2;
    /** AI HTTP 异步任务线程池的最大线程数。 */
    private int executorMaxSize = 8;
    /** 等待执行的任务上限，超过后立即拒绝并返回友好提示。 */
    private int executorQueueCapacity = 100;
    /** 未压缩的较早成功问答达到该估算 token 数时生成摘要。 */
    private int summaryTriggerTokens = 4_000;
    /** 无论历史多长，都保留最近若干轮完整成功问答。 */
    private int recentSuccessfulRounds = 5;
    /** PROCESSING 超过该秒数仍未结束时，由后台恢复任务标记为超时失败。 */
    private int processingTimeoutSeconds = 240;
}
