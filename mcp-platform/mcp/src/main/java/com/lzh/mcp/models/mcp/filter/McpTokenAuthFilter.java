package com.lzh.mcp.models.mcp.filter;

import com.lzh.mcp.common.threadlocal.McpAuthContext;
import com.lzh.mcp.common.threadlocal.McpAuthThreadLocal;
import com.lzh.mcp.models.mcp.pojo.vo.McpTokenAuthInfo;
import com.lzh.mcp.models.mcp.service.McpTokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * MCP Token 鉴权过滤器。
 *
 * @author lzh
 */
@Component
@Order(10)
public class McpTokenAuthFilter extends OncePerRequestFilter {

    // 定义要拦截的路径
    private static final String MCP_PATH = "/mcp";

    @Autowired
    private McpTokenService tokenService;

    /**
     * 在 Spring AI 处理 /mcp 前完成 Token 鉴权。
     *
     * @param request     当前请求
     * @param response    当前响应
     * @param filterChain 过滤器链
     * @throws ServletException Servlet 异常
     * @throws IOException      IO 异常
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            // 1、只处理 /mcp，后台接口使用 AdminAuthInterceptor。
            if (!isMcpRequest(request)) {
                // 如果请求的不是 mcp 就直接放行
                filterChain.doFilter(request, response);
                return;
            }

            // 2、从 Authorization 请求头中读取 MCP Token。
            String rawToken = extractBearerToken(request);
            McpTokenAuthInfo authInfo = tokenService.validateMcpToken(rawToken, clientIp(request));
            if (authInfo == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"error\":\"Invalid MCP token\"}");
                return;
            }

            // 3、把鉴权结果放入 ThreadLocal，后续 tools/list、tools/call 和 @Tool 方法都可以读取。
            McpAuthContext context = new McpAuthContext();
            context.setUserId(authInfo.getUserId());
            context.setTokenId(authInfo.getTokenId());
            context.setUsername(authInfo.getUsername());
            context.setRoleCodeList(authInfo.getRoleCodeList());
            context.setAllowedToolList(authInfo.getAllowedToolList());
            context.setAllowedPromptList(authInfo.getAllowedPromptList());
            context.setAllowedResourceList(authInfo.getAllowedResourceList());
            // 当前请求的会话ID
            context.setSessionId(sessionId(request));
            // 当前请求的客户端IP
            context.setClientIp(clientIp(request));
            // 把上下文对象存储到 TL
            McpAuthThreadLocal.set(context);

            // 4、放行给后续 MCP 过滤器和 Spring AI MCP Handler。
            filterChain.doFilter(request, response);
        } finally {
            // 5、请求结束必须清理线程上下文，避免线程复用造成身份串号。
            McpAuthThreadLocal.clear();
        }
    }

    /**
     * 判断当前请求是不是 /mcp。
     *
     * @param request 当前请求
     * @return 是否为 MCP 请求
     */
    private boolean isMcpRequest(HttpServletRequest request) {
        return MCP_PATH.equals(request.getRequestURI());
    }

    /**
     * 提取 Bearer Token。
     *
     * @param request 当前请求
     * @return 明文 Token
     */
    private String extractBearerToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring("Bearer ".length()).trim();
        }
        return request.getParameter("mcp_token");
    }

    /**
     * 获取 MCP 会话ID。
     *
     * @param request 当前请求
     * @return MCP 会话ID
     */
    private String sessionId(HttpServletRequest request) {
        String sessionId = request.getHeader("Mcp-Session-Id");
        if (sessionId == null || sessionId.trim().isEmpty()) {
            return UUID.randomUUID().toString();
        }
        return sessionId;
    }

    /**
     * 获取客户端 IP。
     *
     * @param request 当前请求
     * @return 客户端 IP
     */
    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.trim().isEmpty()) {
            return realIp;
        }
        return request.getRemoteAddr();
    }
}
