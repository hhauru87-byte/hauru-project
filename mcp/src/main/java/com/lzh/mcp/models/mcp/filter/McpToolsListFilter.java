package com.lzh.mcp.models.mcp.filter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lzh.mcp.common.threadlocal.McpAuthContext;
import com.lzh.mcp.common.threadlocal.McpAuthThreadLocal;
import com.lzh.mcp.models.mcp.pojo.vo.DynamicToolInfo;
import com.lzh.mcp.models.mcp.service.DynamicToolRuntimeService;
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
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * MCP tools/list 工具列表过滤器。
 *
 * @author lzh
 */
@Component
@Order(20)
public class McpToolsListFilter extends OncePerRequestFilter {

    // 定义当前的过滤器要拦截的路径
    private static final String MCP_PATH = "/mcp";
    private static final String TOOLS_LIST_METHOD = "tools/list";

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DynamicToolRuntimeService dynamicToolRuntimeService;

    /**
     * 拦截 tools/list 响应并按当前 Token 权限过滤工具。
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

        // 2、缓存请求体，因为判断 JSON-RPC method 会提前读取 body。
        // cachedRequest 对我们当前的Request对象进行包装 增强
        // 为什么要进行包装 而不是使用原始的Request ?? 因为原始的Request对象中的流数据只能读取一次
        // 在当前的过滤器中读取了 在请求到达SPRINGAI的时候 就不能再次读取这个请求中的流数据了
        // 使用CachedRequest可以帮我们做一个流式的缓存 包装到SpringAI框架中也可以读取到流
        CachedRequest cachedRequest = new CachedRequest(request);
        // 获取请求体的内容
        /*{
            "jsonrpc": "2.0",
            "id": 1,
            "method": "tools/list",
            "params": {}
        }*/
        String requestBody = cachedRequest.body();
        if (!TOOLS_LIST_METHOD.equals(methodOf(requestBody))) {
            // 如果请求的不是 "tools/list" 就直接放行 因为当前的这个过滤器 就是为了处理 "tools/list" 方法的
            filterChain.doFilter(cachedRequest, response);
            return;
        }

        // 3、缓存响应体，先让 Spring AI 生成完整工具列表。
        // XXWrapper 一般使用的都是装饰者模式的设计模式 然后对原有的对象进行增强
        ContentCachingResponseWrapper responseWrapper = new ContentCachingResponseWrapper(response);
        // 放行 --> 请求就会直接到达 SpringAI对应的接口 /tools/list
        // 然后返回值是就会封装到 我们指定的 responseWrapper 对象中
        // responseWrapper --> 装的是啥 --> 所有的@Tool注解标记的方法(方法的名称 方法的描述 方法的参数)
        // 我们的代码如果写在 doFilter 之前 就是请求到达目标资源之前执行
        // 我们的代码如果写在 doFilter 之后 就是请求从目标资源回来的时候执行
        filterChain.doFilter(cachedRequest, responseWrapper);

        // 4、根据当前 Token 的最终工具权限改写响应。
        // McpAuthThreadLocal 在前一个过滤器中放置了 当前Token的信息
        McpAuthContext context = McpAuthThreadLocal.get();
        if (context != null) {
            // 根据SpringAI返回来的所有的工具列表进行提取内容
            String originalResponse = new String(responseWrapper.getContentAsByteArray(), StandardCharsets.UTF_8);
            // Token --> 我们要从原始的响应数据中 提取 Token中有的那些 Tool 的方法声明
            // context.getAllowedToolList() 从ThreadLocal中获取当前的Token对应的Tool的列表(内置+动态)
            // 返回的 newResponse 就是TOKEN中允许的方法列表
            String newResponse = filterToolsList(originalResponse, context.getAllowedToolList());
            responseWrapper.resetBuffer();
            responseWrapper.getOutputStream().write(newResponse.getBytes(StandardCharsets.UTF_8));
        }

        // 5、把缓存响应写回客户端。
        responseWrapper.copyBodyToResponse();
    }

    /**
     * 过滤工具列表响应。
     *
     * @param originalResponse Spring AI 原始响应
     * @param allowedToolList  当前 Token 允许看到的工具名列表
     * @return 过滤后的响应
     */
    private String filterToolsList(String originalResponse, List<String> allowedToolList) {
        try {
            String json = extractJson(originalResponse);
            if (json == null || json.trim().isEmpty()) {
                return originalResponse;
            }

            JsonNode responseNode = objectMapper.readTree(json);
            JsonNode toolsNode = responseNode.path("result").path("tools");
            if (!toolsNode.isArray()) {
                return originalResponse;
            }


            // 我们最终解析到最后 拿到是 全部的方法列表 存储到 newTools 这个数组中
            ArrayNode newTools = objectMapper.createArrayNode();
            for (JsonNode toolNode : toolsNode) {
                // 获取方法的名称
                String toolName = toolNode.path("name").asText();
                // 判断当前遍历到 tool 的方法名称 是否在TOKEN对应的方法列表中 如果在 就添加到 数组中
                if (contains(allowedToolList, toolName)) {
                    newTools.add(toolNode);
                }
            }

            // 追加数据库中已上线并且当前 Token 已选择的动态 Tool。
            // dynamicToolList 当前Token绑定的动态的Tool的集合
            List<DynamicToolInfo> dynamicToolList = dynamicToolRuntimeService.listAllowedDynamicTools(allowedToolList);
            for (DynamicToolInfo dynamicToolInfo : dynamicToolList) {
                if (!containsToolNode(newTools, dynamicToolInfo.getName())) {
                    ObjectNode dynamicToolNode = objectMapper.createObjectNode();
                    dynamicToolNode.put("name", dynamicToolInfo.getName());
                    dynamicToolNode.put("description", dynamicToolInfo.getDescription());
                    try {
                        dynamicToolNode.set("inputSchema", objectMapper.readTree(dynamicToolInfo.getInputSchema()));
                    } catch (Exception exception) {
                        ObjectNode schemaNode = objectMapper.createObjectNode();
                        schemaNode.put("type", "object");
                        dynamicToolNode.set("inputSchema", schemaNode);
                    }
                    newTools.add(dynamicToolNode);
                }
            }
            ((ObjectNode) responseNode.path("result")).set("tools", newTools);
            return wrapLikeOriginal(originalResponse, objectMapper.writeValueAsString(responseNode));
        } catch (Exception exception) {
            return originalResponse;
        }
    }

    /**
     * 判断列表中是否包含指定字符串。
     *
     * @param list  字符串列表
     * @param value 字符串值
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
     * 判断工具节点数组中是否已经存在指定工具。
     *
     * @param tools    工具节点数组
     * @param toolName 工具名
     * @return 是否已经存在
     */
    private boolean containsToolNode(ArrayNode tools, String toolName) {
        if (tools == null || toolName == null) {
            return false;
        }
        for (JsonNode toolNode : tools) {
            if (toolName.equals(toolNode.path("name").asText())) {
                return true;
            }
        }
        return false;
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
