package com.lzh.models.aichat;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** 为 AI HTTP 调用提供线程数和排队数量都受控的执行器。 */
@Configuration
public class AiChatExecutorConfig {

    @Bean(name = "aiChatExecutor", destroyMethod = "shutdown")
    public ThreadPoolExecutor aiChatExecutor(AiChatEnterpriseProperties properties) {
        AtomicInteger sequence = new AtomicInteger();
        ThreadFactory factory = task -> {
            Thread thread = new Thread(task, "ai-chat-" + sequence.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
        return new ThreadPoolExecutor(
                properties.getExecutorCoreSize(),
                properties.getExecutorMaxSize(),
                60L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(properties.getExecutorQueueCapacity()),
                factory,
                new ThreadPoolExecutor.AbortPolicy());
    }
}
