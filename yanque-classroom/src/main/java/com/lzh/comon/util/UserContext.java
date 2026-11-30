package com.lzh.comon.util;

/**
 * 保存当前请求的登录用户信息。
 */
public final class UserContext {

    private static final ThreadLocal<Long> USER_ID_HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    /** 将当前登录用户 ID 保存到本次请求线程。 */
    public static void setUserId(Long userId) {
        USER_ID_HOLDER.set(userId);
    }

    /** 获取当前请求的登录用户 ID。 */
    public static Long getUserId() {
        return USER_ID_HOLDER.get();
    }

    /** 请求结束后清理 ThreadLocal，避免线程复用导致数据泄漏。 */
    public static void clear() {
        USER_ID_HOLDER.remove();
    }
}
