package com.lzh.models.aichat;

import com.lzh.comon.util.RedisUtil;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Duration;

/**
 * AI 问答会话锁。
 *
 * <p>锁放在 Redis 而不是 Java 内存中，使以后增加多个后端实例时仍能保证
 * 一个会话同一时间只有一个真正调用模型的请求。</p>
 */
@Component
public class AiChatSessionLock {

    private static final String KEY_PREFIX = "ai:chat:session-lock:";
    /** 大于当前 SSE 180 秒超时；异常退出时也会自动过期，避免死锁。 */
    private static final Duration LEASE = Duration.ofMinutes(4);
    private final RedisUtil redis;

    public AiChatSessionLock(RedisUtil redis) {
        this.redis = redis;
    }

    /** 尝试认领会话，并区分相同请求重试和另一请求并发。 */
    public Claim claim(Long sessionId, String requestId) {
        String key = key(sessionId);
        if (Boolean.TRUE.equals(redis.setIfAbsent(key, requestId, LEASE))) {
            return Claim.ACQUIRED;
        }
        return requestId.equals(redis.get(key)) ? Claim.SAME_REQUEST : Claim.BUSY;
    }

    /** 仅释放仍由当前 requestId 持有的锁。 */
    public boolean release(Long sessionId, String requestId) {
        if (sessionId == null || !StringUtils.hasText(requestId)) {
            return false;
        }
        return redis.compareAndDelete(key(sessionId), requestId);
    }

    private String key(Long sessionId) {
        return KEY_PREFIX + sessionId;
    }

    public enum Claim {
        ACQUIRED,
        SAME_REQUEST,
        BUSY
    }
}
