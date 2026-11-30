package com.lzh.comon.util;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collections;

/**
 * Redis 字符串操作工具，对 StringRedisTemplate 的常用操作进行简单封装。
 */
@Component
public class RedisUtil {

    /** 只有锁值仍属于当前请求时才删除，避免旧请求误删新请求刚取得的锁。 */
    private static final DefaultRedisScript<Long> COMPARE_AND_DELETE = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then "
                    + "return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);
    /** 原子累加并仅在键首次创建时设置过期时间，避免 INCR 与 EXPIRE 之间进程退出。 */
    private static final DefaultRedisScript<Long> INCREMENT_AND_EXPIRE = new DefaultRedisScript<>(
            "local value = redis.call('incrby', KEYS[1], ARGV[1]); "
                    + "if value == tonumber(ARGV[1]) then redis.call('expire', KEYS[1], ARGV[2]); end; "
                    + "return value",
            Long.class);

    /** Spring 提供的字符串 Redis 客户端。 */
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    /** 保存一个永久有效的字符串键值。 */
    public void set(String key, String value) {
        stringRedisTemplate.opsForValue().set(key, value);
    }

    /** 保存字符串键值，并设置过期时间。 */
    public void set(String key, String value, Duration timeout) {
        stringRedisTemplate.opsForValue().set(key, value, timeout);
    }

    /** 根据 key 读取字符串；不存在时返回 null。 */
    public String get(String key) {
        return stringRedisTemplate.opsForValue().get(key);
    }

    /**
     * 仅当 key 不存在时写入，可用于实现简单的分布式锁。
     */
    public Boolean setIfAbsent(String key, String value, Duration timeout) {
        return stringRedisTemplate.opsForValue().setIfAbsent(key, value, timeout);
    }

    /** 删除指定 key。 */
    public Boolean delete(String key) {
        return stringRedisTemplate.delete(key);
    }

    /**
     * 原子比较并删除键。
     *
     * @param key 要删除的键
     * @param expectedValue 当前调用方持有的值
     * @return 仅当 Redis 中的值仍等于 expectedValue 时返回 true
     */
    public boolean compareAndDelete(String key, String expectedValue) {
        Long deleted = stringRedisTemplate.execute(
                COMPARE_AND_DELETE, Collections.singletonList(key), expectedValue);
        return deleted != null && deleted == 1L;
    }

    /** 原子加一，并在计数器首次创建时设置过期时间。 */
    public long incrementAndExpire(String key, Duration timeout) {
        return incrementByAndExpire(key, 1L, timeout);
    }

    /** 原子累加指定数值，并在计数器首次创建时设置过期时间。 */
    public long incrementByAndExpire(String key, long delta, Duration timeout) {
        Long value = stringRedisTemplate.execute(
                INCREMENT_AND_EXPIRE,
                Collections.singletonList(key),
                String.valueOf(delta),
                String.valueOf(Math.max(1L, timeout.toSeconds())));
        return value == null ? 0L : value;
    }
}
