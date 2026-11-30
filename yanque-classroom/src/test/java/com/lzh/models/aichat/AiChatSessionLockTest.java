package com.lzh.models.aichat;

import com.lzh.comon.util.RedisUtil;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 验证会话锁能够区分首次占用、相同请求重试和另一请求并发。 */
class AiChatSessionLockTest {

    @Test
    void claimDistinguishesOwnerAndConcurrentRequest() {
        RedisUtil redis = mock(RedisUtil.class);
        AiChatSessionLock lock = new AiChatSessionLock(redis);
        String key = "ai:chat:session-lock:8";
        when(redis.setIfAbsent(key, "request-1", Duration.ofMinutes(4))).thenReturn(true);

        assertEquals(AiChatSessionLock.Claim.ACQUIRED, lock.claim(8L, "request-1"));

        when(redis.setIfAbsent(key, "request-1", Duration.ofMinutes(4))).thenReturn(false);
        when(redis.get(key)).thenReturn("request-1");
        assertEquals(AiChatSessionLock.Claim.SAME_REQUEST, lock.claim(8L, "request-1"));

        when(redis.setIfAbsent(key, "request-2", Duration.ofMinutes(4))).thenReturn(false);
        assertEquals(AiChatSessionLock.Claim.BUSY, lock.claim(8L, "request-2"));
    }

    @Test
    void releaseDeletesOnlyTheOwnedLock() {
        RedisUtil redis = mock(RedisUtil.class);
        AiChatSessionLock lock = new AiChatSessionLock(redis);
        when(redis.compareAndDelete("ai:chat:session-lock:8", "request-1")).thenReturn(true);

        assertTrue(lock.release(8L, "request-1"));
        assertFalse(lock.release(8L, ""));
        verify(redis).compareAndDelete("ai:chat:session-lock:8", "request-1");
    }
}
