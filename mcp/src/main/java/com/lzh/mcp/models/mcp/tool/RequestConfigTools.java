package com.lzh.mcp.models.mcp.tool;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.mcp.common.threadlocal.McpAuthThreadLocal;
import com.lzh.mcp.models.mcp.mapper.McpRequestConfigMapper;
import com.lzh.mcp.models.mcp.pojo.entity.McpRequestConfigEntity;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MCP API 请求配置创作工具。
 *
 * @author lzh
 */
@Component
public class RequestConfigTools {

    @Autowired
    private McpRequestConfigMapper requestConfigMapper;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 创建 API 请求配置。
     *
     * @param configKey          API 配置 Key
     * @param name               API 名称
     * @param method             HTTP 请求方式
     * @param url                HTTP 请求地址
     * @param headers            请求头 JSON
     * @param bodyTemplate       请求体模板
     * @param paramsDefault      默认参数 JSON
     * @param description        API 描述
     * @param category           API 分类
     * @param connectTimeoutMs   连接超时时间
     * @param readTimeoutMs      读取超时时间
     * @param rateLimitPerMinute 每分钟限流次数
     * @return 创建结果
     */
    @Tool(name = "create_request_config", description = "创建可复用的 HTTP API 请求配置，后续动态 Tool 可以通过 runRequest 调用。")
    public Map<String, Object> createRequestConfig(
            @ToolParam(description = "API 配置 Key，例如 query_course_list") String configKey,
            @ToolParam(description = "API 名称") String name,
            @ToolParam(description = "HTTP 请求方式，例如 GET、POST") String method,
            @ToolParam(description = "HTTP 请求地址，支持 {{参数名}} 占位符") String url,
            @ToolParam(description = "请求头 JSON 对象", required = false) String headers,
            @ToolParam(description = "请求体模板", required = false) String bodyTemplate,
            @ToolParam(description = "默认参数 JSON 对象", required = false) String paramsDefault,
            @ToolParam(description = "API 描述", required = false) String description,
            @ToolParam(description = "API 分类", required = false) String category,
            @ToolParam(description = "连接超时时间毫秒，默认 5000", required = false) Integer connectTimeoutMs,
            @ToolParam(description = "读取超时时间毫秒，默认 15000", required = false) Integer readTimeoutMs,
            @ToolParam(description = "每分钟限流次数，0 表示不限流", required = false) Integer rateLimitPerMinute) {
        try {
            // 1、校验当前 MCP 调用用户。
            Long userId = McpAuthThreadLocal.get() == null ? null : McpAuthThreadLocal.get().getUserId();
            if (userId == null) {
                return failure("请先使用 MCP Token 调用");
            }

            // 2、校验必填字段和唯一 Key。
            if (configKey == null || configKey.trim().isEmpty()) {
                return failure("configKey 不能为空");
            }
            if (name == null || name.trim().isEmpty()) {
                return failure("name 不能为空");
            }
            if (url == null || url.trim().isEmpty()) {
                return failure("url 不能为空");
            }
            if (requestConfigMapper.selectByConfigKey(configKey.trim()) != null) {
                return failure("配置 Key 已存在: " + configKey);
            }

            // 3、组装并保存 API 配置，MCP 创作工具默认创建为不公开上线状态。
            McpRequestConfigEntity entity = new McpRequestConfigEntity();
            entity.setRequestId(nextRequestId());
            entity.setConfigKey(configKey.trim());
            entity.setName(name.trim());
            entity.setType("HTTP");
            entity.setMethod(method == null || method.trim().isEmpty() ? "GET" : method.trim().toUpperCase());
            entity.setUrl(url.trim());
            entity.setHeaders(normalizeJsonObject(headers));
            entity.setBodyTemplate(bodyTemplate == null ? "" : bodyTemplate);
            entity.setParamsDefault(normalizeJsonObject(paramsDefault));
            entity.setConnectTimeoutMs(connectTimeoutMs == null ? 5000 : connectTimeoutMs);
            entity.setReadTimeoutMs(readTimeoutMs == null ? 15000 : readTimeoutMs);
            entity.setArgsSchema("{}");
            entity.setCreatorId(userId);
            entity.setIsEnabled(1);
            entity.setRateLimitPerMinute(rateLimitPerMinute == null ? 0 : rateLimitPerMinute);
            entity.setPublishStatus(1);
            entity.setDescription(description);
            entity.setCategory(category);
            requestConfigMapper.insert(entity);

            Map<String, Object> result = success("API 请求配置创建成功");
            result.put("id", entity.getId());
            result.put("configKey", entity.getConfigKey());
            result.put("publishStatus", entity.getPublishStatus());
            return result;
        } catch (Exception exception) {
            return failure(exception.getMessage());
        }
    }

    /**
     * 查询 API 请求配置。
     *
     * @param keyword 关键词
     * @return 查询结果
     */
    @Tool(name = "list_request_configs", description = "查询已创建的 API 请求配置，用于确认动态 Tool 可以绑定哪些 configKey。")
    public Map<String, Object> listRequestConfigs(
            @ToolParam(description = "查询关键词，可为空", required = false) String keyword) {
        List<McpRequestConfigEntity> entityList = requestConfigMapper.selectAll();
        List<Map<String, Object>> recordList = new ArrayList<Map<String, Object>>();
        String keywordText = keyword == null ? "" : keyword.trim().toLowerCase();
        for (McpRequestConfigEntity entity : entityList) {
            if (matches(entity, keywordText)) {
                Map<String, Object> item = new LinkedHashMap<String, Object>();
                item.put("id", entity.getId());
                item.put("configKey", entity.getConfigKey());
                item.put("name", entity.getName());
                item.put("method", entity.getMethod());
                item.put("url", entity.getUrl());
                item.put("publishStatus", entity.getPublishStatus());
                recordList.add(item);
            }
        }

        Map<String, Object> result = success("查询成功");
        result.put("total", recordList.size());
        result.put("records", recordList);
        return result;
    }

    /**
     * 判断 API 配置是否匹配关键词。
     *
     * @param entity  API 配置实体
     * @param keyword 关键词
     * @return 是否匹配
     */
    private boolean matches(McpRequestConfigEntity entity, String keyword) {
        if (keyword == null || keyword.isEmpty()) {
            return true;
        }
        return contains(entity.getConfigKey(), keyword)
                || contains(entity.getName(), keyword)
                || contains(entity.getUrl(), keyword)
                || contains(entity.getDescription(), keyword);
    }

    /**
     * 判断文本是否包含关键词。
     *
     * @param value   原始文本
     * @param keyword 关键词
     * @return 是否包含
     */
    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase().contains(keyword);
    }

    /**
     * 规范化 JSON 对象。
     *
     * @param json JSON 文本
     * @return JSON 对象文本
     * @throws Exception JSON 解析异常
     */
    private String normalizeJsonObject(String json) throws Exception {
        if (json == null || json.trim().isEmpty()) {
            return "{}";
        }
        objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
        });
        return json;
    }

    /**
     * 生成接口 ID。
     *
     * @return 接口 ID
     */
    private String nextRequestId() {
        long seed = System.currentTimeMillis() % 10000000000L;
        String requestId = String.format("API%010d", seed);
        while (requestConfigMapper.selectByRequestId(requestId) != null) {
            seed++;
            requestId = String.format("API%010d", seed);
        }
        return requestId;
    }

    /**
     * 构建成功结果。
     *
     * @param message 提示信息
     * @return 结果 Map
     */
    private Map<String, Object> success(String message) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("success", true);
        result.put("message", message);
        return result;
    }

    /**
     * 构建失败结果。
     *
     * @param message 提示信息
     * @return 结果 Map
     */
    private Map<String, Object> failure(String message) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("success", false);
        result.put("message", message);
        return result;
    }
}
