package com.lzh.models.student;

import java.time.Duration;

/**
 * 学生端认证常量。
 *
 * <p>学生和管理员使用不同的 Redis 前缀，防止同一个数字 ID 的登录状态互相覆盖。</p>
 */
public final class StudentAuthConstants {

    public static final String LOGIN_PATH = "/student/login";
    public static final String TOKEN_KEY_PREFIX = "yanque:student:jwt:token:";
    public static final String SIGN_SECRET_KEY_PREFIX = "yanque:student:sign:secret:";
    public static final String NONCE_KEY_PREFIX = "yanque:student:sign:nonce:";
    public static final String ACTOR_CLAIM = "actor";
    public static final String ACTOR_STUDENT = "student";
    public static final Duration TOKEN_TTL = Duration.ofDays(7);

    private StudentAuthConstants() {
    }
}
