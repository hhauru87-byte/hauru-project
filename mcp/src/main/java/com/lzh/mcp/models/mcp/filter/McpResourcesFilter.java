package com.lzh.mcp.models.mcp.filter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lzh.mcp.common.threadlocal.McpAuthContext;
import com.lzh.mcp.common.threadlocal.McpAuthThreadLocal;
import com.lzh.mcp.models.audit.service.McpAuditLogService;
import com.lzh.mcp.models.mcp.mapper.McpResourceMapper;
import com.lzh.mcp.models.mcp.pojo.entity.McpResourceEntity;
import com.lzh.mcp.models.mcp.service.StudioResourceService;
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

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MCP resources/list 和 resources/read 运行时过滤器。
 *
 * @author lzh
 */
@Component
@Order(23)
public class McpResourcesFilter extends OncePerRequestFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(McpResourcesFilter.class);

    private static final String MCP_PATH = "/mcp";
    private static final String RESOURCES_LIST_METHOD = "resources/list";
    private static final String RESOURCES_READ_METHOD = "resources/read";

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private McpResourceMapper resourceMapper;

    @Autowired
    private StudioResourceService studioResourceService;

    @Autowired
    private McpAuditLogService auditLogService;

    /**
     * 拦截 MCP Resource 标准方法。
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
        if (!isMcpPost(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        CachedRequest cachedRequest = new CachedRequest(request);
        String requestBody = cachedRequest.body();
        String method = methodOf(requestBody);
        if (!RESOURCES_LIST_METHOD.equals(method) && !RESOURCES_READ_METHOD.equals(method)) {
            filterChain.doFilter(cachedRequest, response);
            return;
        }

        long startTime = System.currentTimeMillis();
        McpAuthContext context = McpAuthThreadLocal.get();
        response.setContentType("application/json;charset=UTF-8");
        try {
            String responseBody;
            if (RESOURCES_LIST_METHOD.equals(method)) {
                LOGGER.warn("[MCP-RESOURCE] resources/list 被调用，tokenId={}，userId={}，可见Resource={}",
                        tokenId(context), userId(context), context == null ? null : context.getAllowedResourceList());
                // LIST请求 获取当前Token中所有的资源列表
                // 构建响应 Resource 列表的时候 是从数据库中查询的
                // 需要根据你的TOKEN的权限吗 还是直接查询所有 ??
                responseBody = buildResourcesListResponse(requestIdOf(requestBody), context);
                response.getWriter().write(responseBody);
                recordAudit(context, null, "LIST", "SUCCESS", startTime, new LinkedHashMap<String, Object>(), responseBody, null);
            } else {
                // Read 请求 也就是获取某个资源的详情
                String resourceUri = resourceUriOf(requestBody);
                Map<String, Object> arguments = new LinkedHashMap<String, Object>();
                arguments.put("uri", resourceUri);
                LOGGER.warn("[MCP-RESOURCE] resources/read 开始，resourceUri={}，argumentNames={}，tokenId={}，userId={}",
                        resourceUri, arguments.keySet(), tokenId(context), userId(context));
                if (!contains(context == null ? null : context.getAllowedResourceList(), resourceUri)) {
                    String message = "当前 Token 未获授权读取 Resource: " + resourceUri;
                    LOGGER.error("[MCP-RESOURCE] resources/read 被拒绝，resourceUri={}，tokenId={}，原因={}",
                            resourceUri, tokenId(context), message);
                    responseBody = buildJsonRpcErrorResponse(requestIdOf(requestBody), message);
                    response.getWriter().write(responseBody);
                    recordAudit(context, resourceUri, "READ", "ERROR", startTime, arguments, null, message);
                    return;
                }
                // 根据传递过来的 resourceUri 从数据库中进行查询详情 并且拼凑数据返回
                String content = studioResourceService.readResourceText(resourceUri);
                responseBody = buildResourceReadResponse(requestIdOf(requestBody), resourceUri, content);
                response.getWriter().write(responseBody);
                // 记录日志
                recordAudit(context, resourceUri, "READ", "SUCCESS", startTime, arguments, responseBody, null);
                LOGGER.warn("[MCP-RESOURCE] resources/read 成功，resourceUri={}，耗时={}ms",
                        resourceUri, System.currentTimeMillis() - startTime);
            }
        } catch (Exception exception) {
            LOGGER.error("[MCP-RESOURCE] MCP Resource 调用失败，method={}，resourceUri={}，tokenId={}，原因={}",
                    method, resourceUriOf(requestBody), tokenId(context), exception.getMessage(), exception);
            String responseBody = buildJsonRpcErrorResponse(requestIdOf(requestBody), exception.getMessage());
            response.getWriter().write(responseBody);
            recordAudit(context, resourceUriOf(requestBody), "READ", "ERROR", startTime,
                    new LinkedHashMap<String, Object>(), null, exception.getMessage());
        }
    }

    /**
     * 构建 resources/list 响应。
     *
     * @param requestId 请求 ID
     * @param context MCP 上下文
     * @return JSON-RPC 响应
     * @throws IOException JSON 序列化异常
     */
    private String buildResourcesListResponse(JsonNode requestId, McpAuthContext context) throws IOException {
        ObjectNode response = baseResponse(requestId);
        ObjectNode result = objectMapper.createObjectNode();
        ArrayNode resources = objectMapper.createArrayNode();

        // getAllowedResourceList 就是根据Token来获取的对应的Resource信息
        List<String> allowedResourceList = context == null ? null : context.getAllowedResourceList();
        if (allowedResourceList != null) {
            for (String resourceUri : allowedResourceList) {
                McpResourceEntity entity = resourceMapper.selectEnabledByResourceUri(resourceUri);
                if (entity != null) {
                    ObjectNode item = objectMapper.createObjectNode();
                    item.put("uri", entity.getResourceUri());
                    item.put("name", entity.getName());
                    item.put("description", entity.getDescription() == null ? "" : entity.getDescription());
                    item.put("mimeType", entity.getMimeType() == null ? "text/markdown" : entity.getMimeType());
                    resources.add(item);
                }
            }
        }
        result.set("resources", resources);
        response.set("result", result);
        return objectMapper.writeValueAsString(response);
    }

    /**
     * 构建 resources/read 响应。
     *
     * @param requestId 请求 ID
     * @param resourceUri Resource URI
     * @param text Resource 正文
     * @return JSON-RPC 响应
     * @throws IOException JSON 序列化异常
     */
    private String buildResourceReadResponse(JsonNode requestId, String resourceUri, String text) throws IOException {
        ObjectNode response = baseResponse(requestId);
        ObjectNode result = objectMapper.createObjectNode();
        ArrayNode contents = objectMapper.createArrayNode();
        ObjectNode content = objectMapper.createObjectNode();
        content.put("uri", resourceUri);
        content.put("mimeType", "text/markdown");
        content.put("text", text);
        contents.add(content);
        result.set("contents", contents);
        response.set("result", result);
        return objectMapper.writeValueAsString(response);
    }

    /**
     * 记录 Resource 审计。
     *
     * @param context MCP 上下文
     * @param resourceUri Resource URI
     * @param action 动作
     * @param status 状态
     * @param startTime 开始时间
     * @param arguments 请求参数
     * @param responseSummary 响应摘要
     * @param errorMessage 错误信息
     */
    private void recordAudit(McpAuthContext context, String resourceUri, String action, String status, long startTime,
                             Map<String, Object> arguments, String responseSummary, String errorMessage) {
        Long userId = context == null ? null : context.getUserId();
        String username = context == null ? null : context.getUsername();
        auditLogService.recordCapabilityCall(userId, username, "RESOURCE", resourceUri, action, status,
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

    private String resourceUriOf(String requestBody) {
        try {
            return objectMapper.readTree(requestBody).path("params").path("uri").asText(null);
        } catch (Exception exception) {
            return null;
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
