package com.lzh.mcp.models.mcp.filter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * MCP initialize 能力声明增强过滤器。
 *
 * @author lzh
 */
@Component
@Order(21)
public class McpInitializeCapabilitiesFilter extends OncePerRequestFilter {

    private static final String MCP_PATH = "/mcp";
    private static final String INITIALIZE_METHOD = "initialize";

//    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 拦截 initialize 响应，补充 prompts 和 resources 能力声明。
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
        if (!isMcpPost(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        CachedRequest cachedRequest = new CachedRequest(request);
        String requestBody = cachedRequest.body();
        if (!INITIALIZE_METHOD.equals(methodOf(requestBody))) {
            filterChain.doFilter(cachedRequest, response);
            return;
        }
        // 先把 Response 对象进行包装 然后直接放行
        ContentCachingResponseWrapper responseWrapper = new ContentCachingResponseWrapper(response);
        // 放行 --> MCP的框架中 去处理 initialize 这个方法
        filterChain.doFilter(cachedRequest, responseWrapper);
        // 获取MCP框架返回的数据 originalResponse 这个原始的返回中应该只有 tools 没有 Prompt 和 Resource
        String originalResponse = new String(responseWrapper.getContentAsByteArray(), StandardCharsets.UTF_8);
        // 我们要在原始的返回的基础上添加 Prompt 和 Resource
        /*{
            "capabilities": {
                "tools": {},
                "prompts": {},
                "resources": {}
            }
        }*/
        // 拼接后的响应字符串
        String newResponse = addCapabilities(originalResponse);
        responseWrapper.resetBuffer();
        // 把拼接后的字符串给MCP的客户端进行返回
        responseWrapper.getOutputStream().write(newResponse.getBytes(StandardCharsets.UTF_8));
        responseWrapper.copyBodyToResponse();
    }

    /**
     * 给 initialize 响应追加能力声明。
     *
     * @param originalResponse 原始响应
     * @return 新响应
     */
    private String addCapabilities(String originalResponse) {
        try {
            String json = extractJson(originalResponse);
            if (json == null || json.trim().isEmpty()) {
                return originalResponse;
            }
            JsonNode responseNode = objectMapper.readTree(json);
            JsonNode resultNode = responseNode.path("result");
            if (!resultNode.isObject()) {
                return originalResponse;
            }
            ObjectNode result = (ObjectNode) resultNode;
            ObjectNode capabilities;
            if (result.path("capabilities").isObject()) {
                capabilities = (ObjectNode) result.path("capabilities");
            } else {
                capabilities = objectMapper.createObjectNode();
                result.set("capabilities", capabilities);
            }
            if (!capabilities.path("prompts").isObject()) {
                capabilities.set("prompts", objectMapper.createObjectNode());
            }
            if (!capabilities.path("resources").isObject()) {
                capabilities.set("resources", objectMapper.createObjectNode());
            }
            return wrapLikeOriginal(originalResponse, objectMapper.writeValueAsString(responseNode));
        } catch (Exception exception) {
            return originalResponse;
        }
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
     * 判断是否为 MCP POST 请求。
     *
     * @param request 当前请求
     * @return 是否为 MCP POST 请求
     */
    private boolean isMcpPost(HttpServletRequest request) {
        return "POST".equalsIgnoreCase(request.getMethod()) && MCP_PATH.equals(request.getRequestURI());
    }

    /**
     * 从普通 JSON 或 SSE 响应中提取 JSON。
     *
     * @param response 响应文本
     * @return JSON 字符串
     */
    private String extractJson(String response) {
        if (response == null) {
            return null;
        }
        String value = response.trim();
        if (!value.startsWith("data:") && !value.startsWith("event:") && !value.startsWith("id:")) {
            return response;
        }
        String[] lines = response.split("\n");
        for (String line : lines) {
            if (line.startsWith("data:")) {
                return line.substring(5).trim();
            }
        }
        return null;
    }

    /**
     * 保持原响应格式。
     *
     * @param originalResponse 原始响应
     * @param json             新 JSON
     * @return 格式保持后的响应
     */
    private String wrapLikeOriginal(String originalResponse, String json) {
        String value = originalResponse == null ? "" : originalResponse.trim();
        if (value.startsWith("data:") || value.startsWith("event:") || value.startsWith("id:")) {
            return "data: " + json + "\n\n";
        }
        return json;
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
         * 读取缓存请求体。
         *
         * @return 请求体文本
         */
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
