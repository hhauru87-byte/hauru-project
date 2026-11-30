package com.lzh.mcp.common.threadlocal;

/**
 * 管理后台当前登录用户上下文工具类。
 *
 * @author lzh
 */
public class AdminAuthThreadLocal {
    // ThreadLocal中可以存储任意对象 不只是Long
    private static final ThreadLocal<AdminAuthContext> THREAD_LOCAL = new ThreadLocal<AdminAuthContext>();

    /**
     * 保存当前登录用户上下文。
     *
     * @param context 当前登录用户上下文
     */
    public static void set(AdminAuthContext context) {
        THREAD_LOCAL.set(context);
    }

    /**
     * 获取当前登录用户上下文。
     *
     * @return 当前登录用户上下文
     */
    public static AdminAuthContext get() {
        return THREAD_LOCAL.get();
    }

    /**
     * 获取当前登录用户ID。
     *
     * @return 当前登录用户ID
     */
    public static Long getCurrentUserId() {
        AdminAuthContext context = get();
        if (context == null) {
            return null;
        }
        return context.getUserId();
    }

    /**
     * 清理当前登录用户上下文。
     */
    public static void clear() {
        THREAD_LOCAL.remove();
    }
}
