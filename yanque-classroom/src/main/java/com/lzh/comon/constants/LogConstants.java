package com.lzh.comon.constants;

/**
 * 请求日志和链路追踪相关常量。
 *
 * <p>将请求头名称和 MDC 键集中管理，避免过滤器、日志配置等位置重复使用字符串，
 * 后续调整命名时只需要修改一处。</p>
 */
public final class LogConstants {

    /**
     * 前后端传递请求追踪编号的请求头/响应头名称。
     *
     * <p>客户端可以主动传入该请求头；后端最终使用的 guid 也会通过同名响应头返回。</p>
     */
    public static final String REQUEST_GUID_HEADER = "X-Request-Guid";

    /**
     * 保存请求 guid 的 MDC 键，必须与 logback-spring.xml 中的 {@code %X{guid}} 一致。
     */
    public static final String MDC_GUID_KEY = "guid";

    /**
     * 常量类不允许实例化。
     */
    private LogConstants() {
    }
}
