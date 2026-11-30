package com.lzh.models.aichat;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.util.RedisUtil;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 验证默认频率、每日 token 额度和成功后用量累计。 */
class AiChatUsageGuardTest {

    @Test
    void tenthRequestIsAllowedButEleventhIsRateLimited() {
        RedisUtil redis = mock(RedisUtil.class);
        AiChatEnterpriseProperties properties = new AiChatEnterpriseProperties();
        AiChatUsageGuard guard = new AiChatUsageGuard(redis, properties);
        when(redis.incrementAndExpire(contains("ai:chat:rate:5:"), eq(Duration.ofMinutes(2))))
                .thenReturn(10L, 11L);
        when(redis.get(contains("ai:chat:quota:5:"))).thenReturn("0");

        assertDoesNotThrow(() -> guard.admit(5L));
        BusinessException exception =
                assertThrows(BusinessException.class, () -> guard.admit(5L));

        assertEquals(CommonCode.AI_CHAT_RATE_LIMITED.getCode(), exception.getCode());
    }

    @Test
    void exhaustedDailyQuotaRejectsNewRun() {
        RedisUtil redis = mock(RedisUtil.class);
        AiChatEnterpriseProperties properties = new AiChatEnterpriseProperties();
        AiChatUsageGuard guard = new AiChatUsageGuard(redis, properties);
        when(redis.incrementAndExpire(any(), any())).thenReturn(1L);
        when(redis.get(contains("ai:chat:quota:5:"))).thenReturn("100000");

        BusinessException exception =
                assertThrows(BusinessException.class, () -> guard.admit(5L));

        assertEquals(CommonCode.AI_CHAT_QUOTA_EXCEEDED.getCode(), exception.getCode());
    }

    @Test
    void successfulRunAddsReturnedTokensToDailyUsage() {
        RedisUtil redis = mock(RedisUtil.class);
        AiChatEnterpriseProperties properties = new AiChatEnterpriseProperties();
        AiChatUsageGuard guard = new AiChatUsageGuard(redis, properties);

        guard.recordSuccess(5L, 320);

        verify(redis).incrementByAndExpire(
                contains("ai:chat:quota:5:"), eq(320L), eq(Duration.ofDays(2)));
    }
}
