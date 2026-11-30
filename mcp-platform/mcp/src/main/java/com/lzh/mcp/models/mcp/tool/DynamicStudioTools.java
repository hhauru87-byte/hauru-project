package com.lzh.mcp.models.mcp.tool;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.mcp.common.threadlocal.McpAuthThreadLocal;
import com.lzh.mcp.models.mcp.mapper.McpDynamicToolMapper;
import com.lzh.mcp.models.mcp.mapper.McpRequestConfigMapper;
import com.lzh.mcp.models.mcp.mapper.McpUserToolSelectionMapper;
import com.lzh.mcp.models.mcp.pojo.entity.McpDynamicToolEntity;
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
 * MCP 动态工具创作工具。
 *
 * @author lzh
 */
@Component
public class DynamicStudioTools {

    private static final int STUDIO_COLUMN_COUNT = 5;

    @Autowired
    private McpDynamicToolMapper dynamicToolMapper;

    @Autowired
    private McpRequestConfigMapper requestConfigMapper;

    @Autowired
    private McpUserToolSelectionMapper toolSelectionMapper;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 创建动态 Tool 草稿。
     *
     * @param toolName          工具名
     * @param toolDescription   工具描述
     * @param inputSchema       入参 Schema
     * @param groovyScript      Groovy 脚本
     * @param linkedRequestKeys API 白名单
     * @param apiConfigKey      API 配置 Key
     * @param publishNow        是否立即上线
     * @param selectForToken    是否加入当前 Token 工具选择
     * @return 创建结果
     */
    @Tool(name = "create_dynamic_tool", description = "创建动态 MCP Tool。只传 apiConfigKey 时会自动生成 inputSchema 和 Groovy 脚本，并默认上线后加入当前 Token。")
    public Map<String, Object> createDynamicTool(
            @ToolParam(description = "MCP Tool 名称") String toolName,
            @ToolParam(description = "工具描述", required = false) String toolDescription,
            @ToolParam(description = "MCP inputSchema JSON 对象", required = false) String inputSchema,
            @ToolParam(description = "Groovy 脚本", required = false) String groovyScript,
            @ToolParam(description = "API 白名单 JSON 数组，如 [\"query_course_list\"]", required = false) String linkedRequestKeys,
            @ToolParam(description = "要调用的单个 API 配置 Key。传了这个参数后可以不传 linkedRequestKeys", required = false) String apiConfigKey,
            @ToolParam(description = "是否创建后立即上线，默认 true", required = false) Boolean publishNow,
            @ToolParam(description = "是否加入当前 MCP Token 的工具选择，默认 true", required = false) Boolean selectForToken) {
        try {
            if (!hasStudioSchema()) {
                return failure("动态 Tool 表结构尚未升级，请先执行 day03-dynamic-tool-upgrade.sql");
            }

            // 1、校验当前 MCP 调用用户。
            Long currentTokenId = McpAuthThreadLocal.get() == null ? null : McpAuthThreadLocal.get().getTokenId();
            if (McpAuthThreadLocal.get() == null || McpAuthThreadLocal.get().getUserId() == null) {
                return failure("请先使用 MCP Token 调用");
            }

            // 2、校验工具名。
            if (toolName == null || toolName.trim().isEmpty()) {
                return failure("toolName 不能为空");
            }
            if (dynamicToolMapper.selectByToolName(toolName.trim()) != null) {
                return failure("工具名已存在: " + toolName);
            }

            // 3、校验 API 白名单。
            List<String> requestKeyList = parseRequestKeys(linkedRequestKeys, apiConfigKey);
            validateRequestKeys(requestKeyList);

            // 4、保存动态工具草稿。
            McpDynamicToolEntity entity = new McpDynamicToolEntity();
            entity.setToolName(toolName.trim());
            McpRequestConfigEntity firstConfig = firstRequestConfig(requestKeyList);
            entity.setToolDescription(defaultDescription(toolDescription, firstConfig));
            entity.setInputSchema(inputSchema == null || inputSchema.trim().isEmpty()
                    ? defaultInputSchema(firstConfig) : inputSchema);
            validateJsonObject(entity.getInputSchema());
            entity.setGroovyScript(groovyScript == null || groovyScript.trim().isEmpty()
                    ? defaultScript(requestKeyList, firstConfig) : groovyScript);
            entity.setLinkedRequestKeys(toJson(requestKeyList));
            entity.setLinkedDataSourceIds("[]");
            entity.setCreatorId(McpAuthThreadLocal.get().getUserId());
            boolean shouldPublish = publishNow == null || Boolean.TRUE.equals(publishNow);
            entity.setIsEnabled(shouldPublish ? 1 : 0);
            entity.setPublishStatus(shouldPublish ? 1 : 0);
            dynamicToolMapper.insert(entity);

            // 5、默认把新工具加入当前 Token，下一次 tools/list 和 tools/call 就可以看到和调用。
            boolean shouldSelectForToken = selectForToken == null || Boolean.TRUE.equals(selectForToken);
            if (shouldPublish && shouldSelectForToken && currentTokenId != null) {
                toolSelectionMapper.insert(currentTokenId, entity.getToolName(), "DYNAMIC", 1);
            }

            Map<String, Object> result = success(shouldPublish ? "动态 Tool 已创建并上线" : "动态 Tool 草稿创建成功");
            result.put("id", entity.getId());
            result.put("toolName", entity.getToolName());
            result.put("linkedRequestKeys", entity.getLinkedRequestKeys());
            result.put("publishStatus", entity.getPublishStatus());
            result.put("enabled", entity.getIsEnabled());
            result.put("selectedForCurrentToken", shouldPublish && shouldSelectForToken);
            result.put("nextStep", shouldPublish ? "请重新执行 tools/list，确认新工具已经出现在当前 Token 可调用列表中。" : "请在页面或 MCP 工具中发布后再调用。");
            return result;
        } catch (Exception exception) {
            return failure(exception.getMessage());
        }
    }

    /**
     * 查询动态 Tool。
     *
     * @param keyword 查询关键词
     * @return 查询结果
     */
    @Tool(name = "list_dynamic_tools", description = "查询动态 MCP Tool 草稿和已发布工具。")
    public Map<String, Object> listDynamicTools(
            @ToolParam(description = "查询关键词，可为空", required = false) String keyword) {
        if (!hasStudioSchema()) {
            Map<String, Object> result = success("动态 Tool 表结构尚未升级，当前只返回空列表");
            result.put("total", 0);
            result.put("records", new ArrayList<Map<String, Object>>());
            return result;
        }

        List<McpDynamicToolEntity> entityList = dynamicToolMapper.selectAll();
        List<Map<String, Object>> recordList = new ArrayList<Map<String, Object>>();
        String keywordText = keyword == null ? "" : keyword.trim().toLowerCase();
        for (McpDynamicToolEntity entity : entityList) {
            if (matches(entity, keywordText)) {
                Map<String, Object> item = new LinkedHashMap<String, Object>();
                item.put("id", entity.getId());
                item.put("toolName", entity.getToolName());
                item.put("toolDescription", entity.getToolDescription());
                item.put("linkedRequestKeys", entity.getLinkedRequestKeys());
                item.put("publishStatus", entity.getPublishStatus());
                item.put("enabled", entity.getIsEnabled());
                recordList.add(item);
            }
        }
        Map<String, Object> result = success("查询成功");
        result.put("total", recordList.size());
        result.put("records", recordList);
        return result;
    }

    /**
     * 更新动态 Tool 脚本。
     *
     * @param id                动态工具 ID
     * @param toolName          动态工具名
     * @param groovyScript      Groovy 脚本
     * @param inputSchema       入参 Schema
     * @param linkedRequestKeys API 白名单
     * @return 更新结果
     */
    @Tool(name = "update_dynamic_tool_script", description = "更新动态 MCP Tool 的 Groovy 脚本和 API 白名单。")
    public Map<String, Object> updateDynamicToolScript(
            @ToolParam(description = "动态 Tool ID，与 toolName 二选一", required = false) Long id,
            @ToolParam(description = "动态 Tool 名称，与 id 二选一", required = false) String toolName,
            @ToolParam(description = "新的 Groovy 脚本") String groovyScript,
            @ToolParam(description = "新的 inputSchema JSON 对象", required = false) String inputSchema,
            @ToolParam(description = "新的 API 白名单 JSON 数组", required = false) String linkedRequestKeys) {
        try {
            if (!hasStudioSchema()) {
                return failure("动态 Tool 表结构尚未升级，请先执行 day03-dynamic-tool-upgrade.sql");
            }

            // 1、查询要更新的动态 Tool。
            McpDynamicToolEntity entity = findTool(id, toolName);
            if (entity == null) {
                return failure("动态 Tool 不存在");
            }
            if (groovyScript == null || groovyScript.trim().isEmpty()) {
                return failure("groovyScript 不能为空");
            }

            // 2、更新脚本、Schema 和白名单。
            entity.setGroovyScript(groovyScript);
            if (inputSchema != null && !inputSchema.trim().isEmpty()) {
                validateJsonObject(inputSchema);
                entity.setInputSchema(inputSchema);
            }
            if (linkedRequestKeys != null && !linkedRequestKeys.trim().isEmpty()) {
                List<String> requestKeyList = parseRequestKeys(linkedRequestKeys, null);
                validateRequestKeys(requestKeyList);
                entity.setLinkedRequestKeys(toJson(requestKeyList));
            }

            // 3、保存修改。
            dynamicToolMapper.update(entity);
            Map<String, Object> result = success("动态 Tool 脚本已更新");
            result.put("id", entity.getId());
            result.put("toolName", entity.getToolName());
            return result;
        } catch (Exception exception) {
            return failure(exception.getMessage());
        }
    }

    /**
     * 查询动态工具。
     *
     * @param id       动态工具 ID
     * @param toolName 工具名
     * @return 动态工具实体
     */
    private McpDynamicToolEntity findTool(Long id, String toolName) {
        if (id != null) {
            return dynamicToolMapper.selectById(id);
        }
        if (toolName != null && !toolName.trim().isEmpty()) {
            return dynamicToolMapper.selectByToolName(toolName.trim());
        }
        return null;
    }

    /**
     * 判断动态工具创作字段是否已经完成升级。
     *
     * @return 是否已经包含 Day03 所需字段
     */
    private boolean hasStudioSchema() {
        Integer columnCount = dynamicToolMapper.countStudioColumns();
        return columnCount != null && columnCount >= STUDIO_COLUMN_COUNT;
    }

    /**
     * 校验 API 白名单。
     *
     * @param requestKeyList API Key 列表
     */
    private void validateRequestKeys(List<String> requestKeyList) {
        for (String key : requestKeyList) {
            McpRequestConfigEntity config = requestConfigMapper.selectByConfigKey(key);
            if (config == null) {
                throw new IllegalArgumentException("API 配置不存在: " + key);
            }
            if (config.getPublishStatus() == null || config.getPublishStatus() == 0) {
                throw new IllegalArgumentException("API 配置尚未上线: " + key);
            }
        }
    }

    /**
     * 解析 API 白名单。
     *
     * @param json JSON 文本
     * @param apiConfigKey 单个 API 配置 Key
     * @return API Key 列表
     * @throws Exception JSON 解析异常
     */
    private List<String> parseRequestKeys(String json, String apiConfigKey) throws Exception {
        List<String> result = new ArrayList<String>();
        if (apiConfigKey != null && !apiConfigKey.trim().isEmpty()) {
            result.add(apiConfigKey.trim());
        }
        if (json == null || json.trim().isEmpty()) {
            return result;
        }
        List<String> jsonList = objectMapper.readValue(json, new TypeReference<List<String>>() {
        });
        for (String item : jsonList) {
            if (item != null && !item.trim().isEmpty() && !containsString(result, item.trim())) {
                result.add(item.trim());
            }
        }
        return result;
    }

    /**
     * 校验 inputSchema JSON。
     *
     * @param json JSON 文本
     * @throws Exception JSON 解析异常
     */
    private void validateJsonObject(String json) throws Exception {
        objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
        });
    }

    /**
     * 默认脚本。
     *
     * @param requestKeyList API Key 列表
     * @return 默认 Groovy 脚本
     */
    private String defaultScript(List<String> requestKeyList, McpRequestConfigEntity firstConfig) {
        if (requestKeyList != null && !requestKeyList.isEmpty()) {
            String apiName = firstConfig == null || firstConfig.getName() == null ? "API" : firstConfig.getName();
            return "def result = runRequest.runRequest(\"" + requestKeyList.get(0) + "\", params)\n\n"
                    + "return [\n"
                    + "    message: \"" + apiName + "调用完成\",\n"
                    + "    requestParams: params,\n"
                    + "    result: result\n"
                    + "]";
        }
        return "return [message: \"动态工具已创建，请补充 API 白名单和 Groovy 脚本\", params: params]";
    }

    /**
     * 获取第一个 API 配置。
     *
     * @param requestKeyList API Key 列表
     * @return 第一个 API 配置
     */
    private McpRequestConfigEntity firstRequestConfig(List<String> requestKeyList) {
        if (requestKeyList == null || requestKeyList.isEmpty()) {
            return null;
        }
        return requestConfigMapper.selectByConfigKey(requestKeyList.get(0));
    }

    /**
     * 生成默认工具描述。
     *
     * @param toolDescription 用户传入的工具描述
     * @param firstConfig     第一个 API 配置
     * @return 工具描述
     */
    private String defaultDescription(String toolDescription, McpRequestConfigEntity firstConfig) {
        if (toolDescription != null && !toolDescription.trim().isEmpty()) {
            return toolDescription.trim();
        }
        if (firstConfig != null && firstConfig.getName() != null && !firstConfig.getName().trim().isEmpty()) {
            return "调用 API 配置「" + firstConfig.getName().trim() + "」，并把接口结果返回给 Agent。";
        }
        return "通过 Groovy 脚本编排 API 请求配置。";
    }

    /**
     * 根据 API 默认参数生成 inputSchema。
     *
     * @param firstConfig 第一个 API 配置
     * @return inputSchema JSON
     * @throws Exception JSON 解析异常
     */
    private String defaultInputSchema(McpRequestConfigEntity firstConfig) throws Exception {
        Map<String, Object> schema = new LinkedHashMap<String, Object>();
        Map<String, Object> properties = new LinkedHashMap<String, Object>();
        schema.put("type", "object");
        schema.put("properties", properties);
        if (firstConfig == null || firstConfig.getParamsDefault() == null || firstConfig.getParamsDefault().trim().isEmpty()) {
            return objectMapper.writeValueAsString(schema);
        }

        Map<String, Object> params = objectMapper.readValue(firstConfig.getParamsDefault(), new TypeReference<Map<String, Object>>() {
        });
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            Map<String, Object> field = new LinkedHashMap<String, Object>();
            field.put("type", jsonSchemaType(entry.getValue()));
            field.put("description", "参数 " + entry.getKey());
            properties.put(entry.getKey(), field);
        }
        return objectMapper.writeValueAsString(schema);
    }

    /**
     * 根据 Java 值推断 JSON Schema 类型。
     *
     * @param value Java 值
     * @return JSON Schema 类型
     */
    private String jsonSchemaType(Object value) {
        if (value instanceof Integer || value instanceof Long || value instanceof Short || value instanceof Byte) {
            return "integer";
        }
        if (value instanceof Number) {
            return "number";
        }
        if (value instanceof Boolean) {
            return "boolean";
        }
        return "string";
    }

    /**
     * 判断字符串列表中是否包含指定值。
     *
     * @param list  字符串列表
     * @param value 指定值
     * @return 是否包含
     */
    private boolean containsString(List<String> list, String value) {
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
     * 判断工具是否匹配关键词。
     *
     * @param entity  动态工具实体
     * @param keyword 关键词
     * @return 是否匹配
     */
    private boolean matches(McpDynamicToolEntity entity, String keyword) {
        if (keyword == null || keyword.isEmpty()) {
            return true;
        }
        return contains(entity.getToolName(), keyword)
                || contains(entity.getToolDescription(), keyword)
                || contains(entity.getLinkedRequestKeys(), keyword);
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
     * 把对象转换成 JSON。
     *
     * @param value 原始对象
     * @return JSON 字符串
     * @throws Exception JSON 序列化异常
     */
    private String toJson(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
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
