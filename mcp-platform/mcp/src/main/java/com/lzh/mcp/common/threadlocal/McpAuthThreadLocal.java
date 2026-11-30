package com.lzh.mcp.common.threadlocal;

/**
 * MCP 当前请求上下文工具类。
 *
 * @author lzh
 */
public class McpAuthThreadLocal {

    private static final ThreadLocal<McpAuthContext> THREAD_LOCAL = new ThreadLocal<McpAuthContext>();

    /**
     * 保存当前 MCP 请求上下文。
     *
     * @param context MCP 请求上下文
     */
    public static void set(McpAuthContext context) {
        THREAD_LOCAL.set(context);
    }

    /**
     * 获取当前 MCP 请求上下文。
     *
     * @return MCP 请求上下文
     */
    public static McpAuthContext get() {
        return THREAD_LOCAL.get();
    }

    /**
     * 清理当前 MCP 请求上下文。
     */
    public static void clear() {
        THREAD_LOCAL.remove();
    }
}
