package com.lzh.models.aichat;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.util.RedisUtil;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 使用 Redis 实施学生级问答频率限制和每日 token 额度。 */
@Component
public class AiChatUsageGuard {

    private static final Duration RATE_TTL = Duration.ofMinutes(2);
    private static final Duration QUOTA_TTL = Duration.ofDays(2);
    private static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    private final RedisUtil redis;
    private final AiChatEnterpriseProperties properties;

    public AiChatUsageGuard(RedisUtil redis, AiChatEnterpriseProperties properties) {
        this.redis = redis;
        this.properties = properties;
    }

    /** 新运行调用模型前执行；幂等重放不会消耗次数。 */
    public void admit(Long studentId) {
        String minuteKey = "ai:chat:rate:" + studentId + ":"
                + LocalDateTime.now().format(MINUTE);
        long currentMinute = redis.incrementAndExpire(minuteKey, RATE_TTL);
        if (currentMinute > properties.getRateLimitPerMinute()) {
            throw new BusinessException(CommonCode.AI_CHAT_RATE_LIMITED);
        }

        String used = redis.get(quotaKey(studentId));
        long usedTokens = used == null ? 0L : Long.parseLong(used);
        if (usedTokens >= properties.getDailyTokenQuota()) {
            throw new BusinessException(CommonCode.AI_CHAT_QUOTA_EXCEEDED);
        }
    }

    /** 只在完整回答成功后累计实际返回的 token；失败和停止不记成功用量。 */
    public void recordSuccess(Long studentId, Integer tokens) {
        if (tokens == null || tokens <= 0) {
            return;
        }
        redis.incrementByAndExpire(quotaKey(studentId), tokens.longValue(), QUOTA_TTL);
    }

    private String quotaKey(Long studentId) {
        return "ai:chat:quota:" + studentId + ":" + LocalDate.now();
    }
}
