package com.lzh.mcp.models.mcp.filter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lzh.mcp.common.threadlocal.McpAuthContext;
import com.lzh.mcp.common.threadlocal.McpAuthThreadLocal;
import com.lzh.mcp.models.audit.service.McpAuditLogService;
import com.lzh.mcp.models.mcp.mapper.McpPromptTemplateMapper;
import com.lzh.mcp.models.mcp.pojo.entity.McpPromptTemplateEntity;
import com.lzh.mcp.models.mcp.service.StudioPromptService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MCP prompts/list 和 prompts/get 运行时过滤器。
 *
 * @author lzh
 */
@Component
@Order(22)
public class McpPromptsFilter extends OncePerRequestFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(McpPromptsFilter.class);

    private static final String MCP_PATH = "/mcp";
    private static final String PROMPTS_LIST_METHOD = "prompts/list";
    private static final String PROMPTS_GET_METHOD = "prompts/get";

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private McpPromptTemplateMapper promptTemplateMapper;

    @Autowired
    private StudioPromptService studioPromptService;

    @Autowired
    private McpAuditLogService auditLogService;

    /**
     * 拦截 MCP Prompt 标准方法。
     *
     * @param request 当前请求
     * @param response 当前响应
     * @param filterChain 过滤器链
     * @throws ServletException Servlet 异常
     * @throws IOException IO 异常
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        // 判断请求路径是否是 /mcp 是否是POST请求
        if (!isMcpPost(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        // 因为我们要读取请求中的参数信息 所以要使用 CachedRequest 对原始的Request进行包装
        CachedRequest cachedRequest = new CachedRequest(request);
        // 获取请求体
        /*{
            "jsonrpc": "2.0",
            "id": 1,
            "method": "prompts/list",
            "params": {}
        }*/
        String requestBody = cachedRequest.body();
        // prompts/list
        String method = methodOf(requestBody);
        if (!PROMPTS_LIST_METHOD.equals(method) && !PROMPTS_GET_METHOD.equals(method)) {
            filterChain.doFilter(cachedRequest, response);
            return;
        }

        long startTime = System.currentTimeMillis();
        // 获取当前登录用户的信息
        // context 包含了当前用户能够访问的 Prompt 列表
        McpAuthContext context = McpAuthThreadLocal.get();
        // 响应的数据格式
        response.setContentType("application/json;charset=UTF-8");
        try {
            String responseBody;
            if (PROMPTS_LIST_METHOD.equals(method)) {
                LOGGER.warn("[MCP-PROMPT] prompts/list 被调用，tokenId={}，userId={}，可见Prompt={}",
                        tokenId(context), userId(context), context == null ? null : context.getAllowedPromptList());
                responseBody = buildPromptsListResponse(requestIdOf(requestBody), context);
                // 把响应体直接写出去
                response.getWriter().write(responseBody);
                // 记录日志到MySQL
                recordAudit(context, null, "LIST", "SUCCESS", startTime, new LinkedHashMap<String, Object>(), responseBody, null);
            } else {
                // GET
                /*{
                        "jsonrpc": "2.0",
                        "id": 2,
                        "method": "prompts/get",
                        "params": {
                            "name": "course_analysis_prompt",
                            "arguments": {
                                "dateRange": "2026-08-01 到 2026-08-07"
                            }
                        }
                }*/
                // course_analysis_prompt
                String promptName = promptNameOf(requestBody);
                // "dateRange": "2026-08-01 到 2026-08-07"
                Map<String, Object> arguments = argumentsOf(requestBody);
                LOGGER.warn("[MCP-PROMPT] prompts/get 开始，promptName={}，argumentNames={}，tokenId={}，userId={}",
                        promptName, arguments.keySet(), tokenId(context), userId(context));
                if (!contains(context == null ? null : context.getAllowedPromptList(), promptName)) {
                    String message = "当前 Token 未获授权读取 Prompt: " + promptName;
                    LOGGER.error("[MCP-PROMPT] prompts/get 被拒绝，promptName={}，tokenId={}，原因={}",
                            promptName, tokenId(context), message);
                    responseBody = buildJsonRpcErrorResponse(requestIdOf(requestBody), message);
                    response.getWriter().write(responseBody);
                    // 记录日志
                    recordAudit(context, promptName, "GET", "ERROR", startTime, arguments, null, message);
                    return;
                }
                // 根据参数 进行渲染 把参数替换掉占位符
                String renderedContent = studioPromptService.renderSavedPrompt(promptName, arguments);
                responseBody = buildPromptGetResponse(requestIdOf(requestBody), renderedContent);
                response.getWriter().write(responseBody);
                // 记录日志
                recordAudit(context, promptName, "GET", "SUCCESS", startTime, arguments, responseBody, null);
                LOGGER.warn("[MCP-PROMPT] prompts/get 成功，promptName={}，argumentNames={}，耗时={}ms",
                        promptName, arguments.keySet(), System.currentTimeMillis() - startTime);
            }
        } catch (Exception exception) {
            LOGGER.error("[MCP-PROMPT] MCP Prompt 调用失败，method={}，promptName={}，tokenId={}，原因={}",
                    method, promptNameOf(requestBody), tokenId(context), exception.getMessage(), exception);
            String responseBody = buildJsonRpcErrorResponse(requestIdOf(requestBody), exception.getMessage());
            response.getWriter().write(responseBody);
            recordAudit(context, promptNameOf(requestBody), "GET", "ERROR", startTime, argumentsOf(requestBody), null, exception.getMessage());
        }
    }

    /**
     * 构建 prompts/list 响应。
     *
     * @param requestId 请求 ID
     * @param context MCP 上下文
     * @return JSON-RPC 响应
     * @throws IOException JSON 序列化异常
     */
    private String buildPromptsListResponse(JsonNode requestId, McpAuthContext context) throws IOException {
        // baseResponse 是固定的JSON-RPC的头信息
        ObjectNode response = baseResponse(requestId);
        // ObjectNode 操作JSON的对象
        ObjectNode result = objectMapper.createObjectNode();
        ArrayNode prompts = objectMapper.createArrayNode();
        List<String> allowedPromptList = context == null ? null : context.getAllowedPromptList();
        if (allowedPromptList != null) {
            for (String promptName : allowedPromptList) {
                // 做个校验 校验当前的这个Prompt是否是数据库中存在的 同时帮我们把详情获取出来
                McpPromptTemplateEntity entity = promptTemplateMapper.selectEnabledByPromptName(promptName);
                if (entity != null) {
                    ObjectNode item = objectMapper.createObjectNode();
                    item.put("name", entity.getPromptName());
                    item.put("description", entity.getDescription() == null ? entity.getTitle() : entity.getDescription());
                    item.set("arguments", argumentsNode(entity.getArgumentsSchema()));
                    prompts.add(item);
                }
            }
        }
        result.set("prompts", prompts);
        response.set("result", result);
        return objectMapper.writeValueAsString(response);
    }

    /**
     * 构建 prompts/get 响应。
     *
     * @param requestId 请求 ID
     * @param renderedContent 渲染后的内容
     * @return JSON-RPC 响应
     * @throws IOException JSON 序列化异常
     */
    private String buildPromptGetResponse(JsonNode requestId, String renderedContent) throws IOException {
        ObjectNode response = baseResponse(requestId);
        ObjectNode result = objectMapper.createObjectNode();
        ArrayNode messages = objectMapper.createArrayNode();
        ObjectNode message = objectMapper.createObjectNode();
        ObjectNode content = objectMapper.createObjectNode();
        message.put("role", "user");
        content.put("type", "text");
        content.put("text", renderedContent);
        message.set("content", content);
        messages.add(message);
        result.set("messages", messages);
        response.set("result", result);
        return objectMapper.writeValueAsString(response);
    }

    /**
     * 解析 Prompt 参数定义。
     *
     * @param argumentsSchema 参数定义 JSON
     * @return 参数节点
     */
    private JsonNode argumentsNode(String argumentsSchema) {
        try {
            return objectMapper.readTree(argumentsSchema == null || argumentsSchema.trim().isEmpty() ? "[]" : argumentsSchema);
        } catch (Exception exception) {
            return objectMapper.createArrayNode();
        }
    }

    /**
     * 记录 Prompt 审计。
     *
     * @param context MCP 上下文
     * @param promptName Prompt 名称
     * @param action 操作动作
     * @param status 状态
     * @param startTime 开始时间
     * @param arguments 请求参数
     * @param responseSummary 响应摘要
     * @param errorMessage 错误信息
     */
    private void recordAudit(McpAuthContext context, String promptName, String action, String status, long startTime,
                             Map<String, Object> arguments, String responseSummary, String errorMessage) {
        Long userId = context == null ? null : context.getUserId();
        String username = context == null ? null : context.getUsername();
        auditLogService.recordCapabilityCall(userId, username, "PROMPT", promptName, action, status,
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
     * 构建 JSON-RPC 基础响应。
     *
     * @param requestId 请求 ID
     * @return 响应节点
     */
    private ObjectNode baseResponse(JsonNode requestId) {
        ObjectNode response = objectMapper.createObjectNode();
        response.put("jsonrpc", "2.0");
        if (requestId != null && !requestId.isMissingNode() && !requestId.isNull()) {
            response.set("id", requestId);
        }
        return response;
    }

    /**
     * 构建 JSON-RPC 错误响应。
     *
     * @param requestId 请求 ID
     * @param errorMessage 错误信息
     * @return 错误响应
     * @throws IOException JSON 序列化异常
     */
    private String buildJsonRpcErrorResponse(JsonNode requestId, String errorMessage) throws IOException {
        ObjectNode response = baseResponse(requestId);
        ObjectNode error = objectMapper.createObjectNode();
        error.put("code", -32000);
        error.put("message", errorMessage);
        response.set("error", error);
        return objectMapper.writeValueAsString(response);
    }

    private String methodOf(String requestBody) {
        try {
            return objectMapper.readTree(requestBody).path("method").asText(null);
        } catch (Exception exception) {
            return null;
        }
    }

    private String promptNameOf(String requestBody) {
        try {
            return objectMapper.readTree(requestBody).path("params").path("name").asText(null);
        } catch (Exception exception) {
            return null;
        }
    }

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

    private JsonNode requestIdOf(String requestBody) {
        try {
            return objectMapper.readTree(requestBody).path("id");
        } catch (Exception exception) {
            return null;
        }
    }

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

        CachedRequest(HttpServletRequest request) throws IOException {
            super(request);
            this.body = request.getInputStream().readAllBytes();
        }

        String body() {
            return new String(body, StandardCharsets.UTF_8);
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream inputStream = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public boolean isFinished() {
                    return inputStream.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                }

                @Override
                public int read() {
                    return inputStream.read();
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }
}
