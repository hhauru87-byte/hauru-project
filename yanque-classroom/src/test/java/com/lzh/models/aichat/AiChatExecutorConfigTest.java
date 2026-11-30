package com.lzh.models.aichat;

import org.junit.jupiter.api.Test;

import java.util.concurrent.ThreadPoolExecutor;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 验证 AI HTTP 异步任务使用容量明确的线程池和有界队列。 */
class AiChatExecutorConfigTest {

    @Test
    void createsBoundedExecutorFromConfiguration() {
        AiChatEnterpriseProperties properties = new AiChatEnterpriseProperties();
        properties.setExecutorCoreSize(2);
        properties.setExecutorMaxSize(4);
        properties.setExecutorQueueCapacity(16);
        ThreadPoolExecutor executor =
                new AiChatExecutorConfig().aiChatExecutor(properties);
        try {
            assertEquals(2, executor.getCorePoolSize());
            assertEquals(4, executor.getMaximumPoolSize());
            assertEquals(16, executor.getQueue().remainingCapacity());
        } finally {
            executor.shutdownNow();
        }
    }
}
