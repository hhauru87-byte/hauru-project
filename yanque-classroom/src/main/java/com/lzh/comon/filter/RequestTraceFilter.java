package com.lzh.comon.filter;

import com.lzh.comon.constants.LogConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 请求日志链路追踪过滤器。
 *
 * <p>该过滤器负责为一次 HTTP 请求确定唯一的 guid，并在整个请求处理期间将 guid
 * 保存到 SLF4J MDC 中。Logback 可以通过 {@code %X{guid}} 读取该值，因此过滤器、
 * 拦截器、Controller、Service 等组件输出的日志都能使用同一个 guid 进行关联。</p>
 *
 * <p>继承 {@link OncePerRequestFilter} 可以避免同一个请求发生 forward 等内部转发时，
 * 过滤器被重复执行并生成多个 guid。</p>
 */
@Component
// 必须最先进入过滤器链，使后续验签、Token 校验和业务日志都能获得 guid。
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestTraceFilter extends OncePerRequestFilter {

    /**
     * 客户端传入 guid 的合法格式。
     *
     * <p>限制字符和长度可以防止换行符等非法内容进入响应头或日志，避免日志注入。</p>
     */
    private static final Pattern VALID_GUID =
            Pattern.compile("[A-Za-z0-9_-]{8,64}");

    /**
     * 为当前请求设置链路 guid，并在请求结束后恢复线程原有的 MDC 状态。
     *
     * @param request 当前 HTTP 请求
     * @param response 当前 HTTP 响应
     * @param filterChain Servlet 过滤器链
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        // 优先沿用合法的客户端 guid，便于前端使用指定编号追踪一次请求。
        String guid = getOrCreateGuid(request);

        // 保存旧值，兼容当前线程在进入过滤器前已经设置 MDC 的特殊场景。
        String previousGuid = MDC.get(LogConstants.MDC_GUID_KEY);

        // 写入 MDC 后，当前请求后续产生的日志会自动带上该 guid。
        MDC.put(LogConstants.MDC_GUID_KEY, guid);

        // 同时写入响应头，前端可以用响应中的 guid 反查服务端日志。
        response.setHeader(LogConstants.REQUEST_GUID_HEADER, guid);

        try {
            // 继续执行验签拦截器、Token 拦截器、Controller 等后续处理。
            filterChain.doFilter(request, response);
        } finally {
            // Tomcat 会复用工作线程，必须清理 MDC，防止下一个请求错误继承当前 guid。
            if (previousGuid == null) {
                MDC.remove(LogConstants.MDC_GUID_KEY);
            } else {
                MDC.put(LogConstants.MDC_GUID_KEY, previousGuid);
            }
        }
    }

    /**
     * 获取客户端传入的合法 guid；没有传入或格式不合法时生成新的 guid。
     *
     * @param request 当前 HTTP 请求
     * @return 可安全写入日志和响应头的请求 guid
     */
    private String getOrCreateGuid(HttpServletRequest request) {
        String requestGuid = request.getHeader(LogConstants.REQUEST_GUID_HEADER);
        if (requestGuid != null && VALID_GUID.matcher(requestGuid.trim()).matches()) {
            return requestGuid.trim();
        }

        // 删除 UUID 中的连字符，统一生成 32 位 guid。
        return UUID.randomUUID().toString().replace("-", "");
    }
}
