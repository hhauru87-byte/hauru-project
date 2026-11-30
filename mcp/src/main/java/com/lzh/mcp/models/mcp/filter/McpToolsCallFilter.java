package com.lzh.mcp.models.mcp.filter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lzh.mcp.common.threadlocal.McpAuthContext;
import com.lzh.mcp.common.threadlocal.McpAuthThreadLocal;
import com.lzh.mcp.models.audit.service.McpAuditLogService;
import com.lzh.mcp.models.mcp.pojo.vo.GroovyScriptResult;
import com.lzh.mcp.models.mcp.service.DynamicToolRuntimeService;
import com.lzh.mcp.models.mcp.service.McpTokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MCP tools/call 权限校验和审计过滤器。
 *
 * @author lzh
 */
@Component
@Order(30)
public class McpToolsCallFilter extends OncePerRequestFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(McpToolsCallFilter.class);

    private static final String MCP_PATH = "/mcp";
    private static final String TOOLS_CALL_METHOD = "tools/call";

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private McpTokenService tokenService;

    @Autowired
    private McpAuditLogService auditLogService;

    @Autowired
    private DynamicToolRuntimeService dynamicToolRuntimeService;

    /**
     * 拦截 tools/call，先校验权限，再记录审计。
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
        // 1、只处理 POST /mcp。
        if (!isMcpPost(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        // 2、缓存请求体，先判断 JSON-RPC method。
        /*
        {
          "jsonrpc": "2.0",
          "id": 2,
          "method": "tools/call",
          "params": {
            "name": "hello",
            "arguments": {
              "name": "张三"
            }
          }
        }
         */
        CachedRequest cachedRequest = new CachedRequest(request);
        String requestBody = cachedRequest.body();
        if (!TOOLS_CALL_METHOD.equals(methodOf(requestBody))) {
            // 拦截器的作用是 拦截指定的请求 做出处理
            filterChain.doFilter(cachedRequest, response);
            return;
        }

        // 3、读取工具名和当前 MCP 上下文。
        // 获取请求体中的 要执行的方法的名称
        String toolName = toolNameOf(requestBody);
        // 从ThreadLocal中获取当前 TOKEN 对应的 可以执行的方法列表
        McpAuthContext context = McpAuthThreadLocal.get();
        // 获取请求体中要执行的方法的参数
        Map<String, Object> arguments = argumentsOf(requestBody);
        LOGGER.warn("[MCP-TOOL] tools/call 开始，toolName={}，argumentNames={}，tokenId={}，userId={}",
                toolName, arguments.keySet(), tokenId(context), userId(context));

        // 4、权限不足时不进入 Spring AI，直接返回 JSON-RPC error。
        if (!canCall(context, toolName)) {
            // 记录日志到MySQL中
            long startTime = System.currentTimeMillis();
            String message = "当前 Token 未获授权调用工具: " + toolName;
            LOGGER.error("[MCP-TOOL] tools/call 被拒绝，toolName={}，argumentNames={}，tokenId={}，原因={}",
                    toolName, arguments.keySet(), tokenId(context), message);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(buildJsonRpcErrorResponse(requestIdOf(requestBody), message));
            recordAudit(context, toolName, "ERROR", startTime, arguments, null, message);
            return;
        }

        // 5、如果是动态工具，就直接执行 Groovy 脚本，不再交给 Spring AI。
        if (dynamicToolRuntimeService.isEnabledDynamicTool(toolName)) {
            long startTime = System.currentTimeMillis();
            // 调用我们自己的执行逻辑 而不是SpringAI的执行逻辑
            GroovyScriptResult result = dynamicToolRuntimeService.executeDynamicTool(toolName, arguments);
            response.setContentType("application/json;charset=UTF-8");
            // 判断是否执行成功
            if (Boolean.TRUE.equals(result.getSuccess())) {
                String responseBody = buildJsonRpcSuccessResponse(requestIdOf(requestBody), result.getResult());
                response.getWriter().write(responseBody);
                // 记录日志
                recordAudit(context, toolName, "SUCCESS", startTime, arguments, responseBody, null);
                LOGGER.warn("[MCP-TOOL] 动态 tools/call 成功，toolName={}，argumentNames={}，耗时={}ms",
                        toolName, arguments.keySet(), System.currentTimeMillis() - startTime);
            } else {
                String responseBody = buildJsonRpcErrorResponse(requestIdOf(requestBody), result.getErrorMessage());
                response.getWriter().write(responseBody);
                recordAudit(context, toolName, "ERROR", startTime, arguments, null, result.getErrorMessage());
                LOGGER.error("[MCP-TOOL] 动态 tools/call 失败，toolName={}，argumentNames={}，耗时={}ms，原因={}",
                        toolName, arguments.keySet(), System.currentTimeMillis() - startTime,
                        result.getErrorMessage());
            }
            return;
        }

        // 6、权限通过后放行给 Spring AI 执行内置工具，并缓存响应用于审计。
        long startTime = System.currentTimeMillis();
        ContentCachingResponseWrapper responseWrapper = new ContentCachingResponseWrapper(response);
        String status = "SUCCESS";
        String errorMessage = null;
        try {
            // 放行请求到 SpringAI的 tools/call 的接口
            filterChain.doFilter(cachedRequest, responseWrapper);
            // 已经执行完 tools/call 的接口 拿到了 tools/call 的接口的返回值
            if (responseWrapper.getStatus() >= 400) {
                status = "ERROR";
                errorMessage = "HTTP 状态码: " + responseWrapper.getStatus();
            }
            // 根据上面定义的 状态 和 信息 拼凑一个响应的数据
            // responseBody 仅仅只是用于我们的MySQL记录使用
            // 给MCPClient响应的数据 来源于 responseWrapper 而这个数据是 SpringAI已经返回好的 符合 MCP 标准的
            // 而且 responseWrapper 这个对象中可能是成功的 也可能是失败的
            String responseBody = new String(responseWrapper.getContentAsByteArray(), StandardCharsets.UTF_8);
            if ("SUCCESS".equals(status) && isToolErrorResponse(responseBody)) {
                status = "ERROR";
                errorMessage = "MCP Tool 返回错误结果";
            }
            // 记录信息到MySQL 有可能是成功 也有可能是失败
            recordAudit(context, toolName, status, startTime, arguments, responseBody, errorMessage);
            if ("SUCCESS".equals(status)) {
                LOGGER.warn("[MCP-TOOL] 内置 tools/call 成功，toolName={}，argumentNames={}，耗时={}ms",
                        toolName, arguments.keySet(), System.currentTimeMillis() - startTime);
            } else {
                LOGGER.error("[MCP-TOOL] 内置 tools/call 失败，toolName={}，argumentNames={}，耗时={}ms，原因={}",
                        toolName, arguments.keySet(), System.currentTimeMillis() - startTime, errorMessage);
            }
        } catch (Exception exception) {
            status = "ERROR";
            errorMessage = exception.getMessage();
            recordAudit(context, toolName, status, startTime, arguments, null, errorMessage);
            LOGGER.error("[MCP-TOOL] tools/call 执行异常，toolName={}，argumentNames={}，tokenId={}，原因={}",
                    toolName, arguments.keySet(), tokenId(context), errorMessage, exception);
            throw exception;
        } finally {
            // 不管是否发生了异常 我们最后都要把拼凑好的响应数据 给响应回去
            responseWrapper.copyBodyToResponse();
        }
    }

    /**
     * 判断当前 Token 是否可以调用工具。
     *
     * @param context  MCP 请求上下文
     * @param toolName 工具名
     * @return 是否可以调用
     */
    private boolean canCall(McpAuthContext context, String toolName) {
        if (context == null || toolName == null || toolName.trim().isEmpty()) {
            return false;
        }
        // 要执行的方法名称 不在 TOKEN 的Tools 列表中
        if (!contains(context.getAllowedToolList(), toolName)) {
            return false;
        }
        return tokenService.isToolSelected(context.getTokenId(), toolName);
    }

    /**
     * 记录工具调用审计。
     *
     * @param context         MCP 请求上下文
     * @param toolName        工具名
     * @param status          调用状态
     * @param startTime       开始时间
     * @param arguments       请求参数
     * @param responseSummary 响应摘要
     * @param errorMessage    错误信息
     */
    private void recordAudit(McpAuthContext context, String toolName, String status, long startTime,
                             Map<String, Object> arguments, String responseSummary, String errorMessage) {
        Long userId = context == null ? null : context.getUserId();
        String username = context == null ? null : context.getUsername();
        auditLogService.recordToolCall(userId, username, toolName, status,
                System.currentTimeMillis() - startTime, arguments, responseSummary, errorMessage);
    }

    /**
     * 从 MCP 上下文中安全读取 Token ID。
     *
     * @param context MCP 请求上下文
     * @return Token ID
     */
    private Long tokenId(McpAuthContext context) {
        return context == null ? null : context.getTokenId();
    }

    /**
     * 从 MCP 上下文中安全读取用户 ID。
     *
     * @param context MCP 请求上下文
     * @return 用户 ID
     */
    private Long userId(McpAuthContext context) {
        return context == null ? null : context.getUserId();
    }

    /**
     * 判断 Spring AI 返回的 JSON-RPC 响应是否表示工具执行失败。
     *
     * MCP 工具业务失败时仍可能返回 HTTP 200，因此还要检查 error 和 isError 字段。
     *
     * @param responseBody JSON-RPC 响应体
     * @return 是否为失败响应
     */
    private boolean isToolErrorResponse(String responseBody) {
        try {
            if (responseBody == null || responseBody.trim().isEmpty()) {
                return false;
            }
            JsonNode responseNode = objectMapper.readTree(responseBody);
            if (responseNode.has("error")) {
                return true;
            }
            return responseNode.path("result").path("isError").asBoolean(false);
        } catch (Exception exception) {
            return false;
        }
    }

    /**
     * 构建 JSON-RPC 错误响应。
     *
     * @param requestId    请求ID
     * @param errorMessage 错误信息
     * @return JSON-RPC 错误响应
     * @throws IOException JSON 序列化异常
     */
    private String buildJsonRpcErrorResponse(JsonNode requestId, String errorMessage) throws IOException {
        ObjectNode response = objectMapper.createObjectNode();
        response.put("jsonrpc", "2.0");
        if (requestId != null && !requestId.isMissingNode() && !requestId.isNull()) {
            response.set("id", requestId);
        }
        ObjectNode error = objectMapper.createObjectNode();
        error.put("code", -32000);
        error.put("message", errorMessage);
        response.set("error", error);
        return objectMapper.writeValueAsString(response);
    }

    /**
     * 构建 JSON-RPC 成功响应。
     *
     * @param requestId 请求 ID
     * @param result    动态工具执行结果
     * @return JSON-RPC 成功响应
     * @throws IOException JSON 序列化异常
     */
    private String buildJsonRpcSuccessResponse(JsonNode requestId, Object result) throws IOException {
        ObjectNode response = objectMapper.createObjectNode();
        response.put("jsonrpc", "2.0");
        if (requestId != null && !requestId.isMissingNode() && !requestId.isNull()) {
            response.set("id", requestId);
        }

        ObjectNode resultNode = objectMapper.createObjectNode();
        ArrayNode contentArray = objectMapper.createArrayNode();
        ObjectNode textNode = objectMapper.createObjectNode();
        textNode.put("type", "text");
        textNode.put("text", objectMapper.writeValueAsString(result));
        contentArray.add(textNode);
        resultNode.set("content", contentArray);
        resultNode.put("isError", false);
        response.set("result", resultNode);
        return objectMapper.writeValueAsString(response);
    }

    /**
     * 从请求体中读取 JSON-RPC method。
     *
     * @param requestBody 请求体
     * @return method 字段
     */
    private String methodOf(String requestBody) {
        try {
            return objectMapper.readTree(requestBody).path("method").asText(null);
        } catch (Exception exception) {
            return null;
        }
    }

    /**
     * 从 tools/call 请求中读取工具名。
     *
     * @param requestBody 请求体
     * @return 工具名
     */
    private String toolNameOf(String requestBody) {
        try {
            return objectMapper.readTree(requestBody).path("params").path("name").asText(null);
        } catch (Exception exception) {
            return null;
        }
    }

    /**
     * 从 tools/call 请求中读取参数。
     *
     * @param requestBody 请求体
     * @return 参数 Map
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> argumentsOf(String requestBody) {
        try {
            JsonNode node = objectMapper.readTree(requestBody).path("params").path("arguments");
            if (node.isMissingNode() || node.isNull()) {
                return new LinkedHashMap<String, Object>();
            }
            return objectMapper.convertValue(node, Map.class);
        } catch (Exception exception) {
            return new LinkedHashMap<String, Object>();
        }
    }

    /**
     * 从 JSON-RPC 请求中读取请求ID。
     *
     * @param requestBody 请求体
     * @return 请求ID
     */
    private JsonNode requestIdOf(String requestBody) {
        try {
            return objectMapper.readTree(requestBody).path("id");
        } catch (Exception exception) {
            return null;
        }
    }

    /**
     * 判断字符串列表是否包含目标值。
     *
     * @param list  字符串列表
     * @param value 目标值
     * @return 是否包含
     */
    private boolean contains(List<String> list, String value) {
        if (list == null || value == null) {
            return false;
        }
        for (String item : list) {
            if (value.equals(item)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断是否为 MCP POST 请求。
     *
     * @param request 当前请求
     * @return 是否为 MCP POST 请求
     */
    private boolean isMcpPost(HttpServletRequest request) {
        return "POST".equalsIgnoreCase(request.getMethod()) && MCP_PATH.equals(request.getRequestURI());
    }

    /**
     * 可重复读取请求体的包装类。
     *
     * @author lzh
     */
    private static class CachedRequest extends HttpServletRequestWrapper {

        private final byte[] body;

        /**
         * 创建请求体缓存包装类。
         *
         * @param request 原始请求
         * @throws IOException IO 异常
         */
        CachedRequest(HttpServletRequest request) throws IOException {
            super(request);
            this.body = request.getInputStream().readAllBytes();
        }

        /**
         * 读取缓存的请求体。
         *
         * @return 请求体字符串
         */
        String body() {
            return new String(body, StandardCharsets.UTF_8);
        }

        /**
         * 重新创建 ServletInputStream。
         *
         * @return ServletInputStream
         */
        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream inputStream = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                /**
                 * 判断请求体是否已经读取完成。
                 *
                 * @return 是否读取完成
                 */
                @Override
                public boolean isFinished() {
                    return inputStream.available() == 0;
                }

                /**
                 * 判断当前输入流是否可以读取。
                 *
                 * @return 是否可以读取
                 */
                @Override
                public boolean isReady() {
                    return true;
                }

                /**
                 * 设置异步读取监听器，当前课程示例不使用异步读取。
                 *
                 * @param listener 读取监听器
                 */
                @Override
                public void setReadListener(ReadListener listener) {
                }

                /**
                 * 从缓存的请求体中读取一个字节。
                 *
                 * @return 当前字节内容
                 */
                @Override
                public int read() {
                    return inputStream.read();
                }
            };
        }

        /**
         * 重新创建 BufferedReader。
         *
         * @return BufferedReader
         */
        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }
}
