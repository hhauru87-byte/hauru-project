package com.lzh.mcp.models.mcp.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.mcp.common.threadlocal.McpAuthContext;
import com.lzh.mcp.common.threadlocal.McpAuthThreadLocal;
import com.lzh.mcp.models.mcp.mapper.McpDynamicToolMapper;
import com.lzh.mcp.models.mcp.pojo.dto.GroovyScriptContext;
import com.lzh.mcp.models.mcp.pojo.entity.McpDynamicToolEntity;
import com.lzh.mcp.models.mcp.pojo.vo.DynamicToolInfo;
import com.lzh.mcp.models.mcp.pojo.vo.GroovyScriptResult;
import com.lzh.mcp.models.mcp.service.DynamicToolRuntimeService;
import com.lzh.mcp.models.mcp.service.GroovyScriptExecuteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * MCP 动态工具运行时业务实现类。
 *
 * @author lzh
 */
@Service
public class DynamicToolRuntimeServiceImpl implements DynamicToolRuntimeService {

    private static final Logger LOGGER = LoggerFactory.getLogger(DynamicToolRuntimeServiceImpl.class);

    private static final int STUDIO_COLUMN_COUNT = 4;

    @Autowired
    private McpDynamicToolMapper dynamicToolMapper;

    @Autowired
    private GroovyScriptExecuteService groovyScriptExecuteService;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 查询当前 Token 允许看到的动态工具信息。
     *
     * @param allowedToolList 当前 Token 允许的工具名列表
     * @return 动态工具信息列表
     */
    @Override
    public List<DynamicToolInfo> listAllowedDynamicTools(List<String> allowedToolList) {
        if (!hasStudioSchema()) {
            return new ArrayList<DynamicToolInfo>();
        }

        // 1、查询所有已上线动态工具。
        // 查询当前所有的动态的Tool列表
        List<McpDynamicToolEntity> entityList = dynamicToolMapper.selectEnabledList();

        // 2、只保留当前 Token 已选择的动态工具。
        List<DynamicToolInfo> resultList = new ArrayList<DynamicToolInfo>();
        for (McpDynamicToolEntity entity : entityList) {
            if (contains(allowedToolList, entity.getToolName())) {
                DynamicToolInfo info = new DynamicToolInfo();
                info.setName(entity.getToolName());
                info.setDescription(entity.getToolDescription());
                info.setInputSchema(entity.getInputSchema());
                resultList.add(info);
            }
        }
        return resultList;
    }

    /**
     * 判断工具是否为已发布动态工具。
     *
     * @param toolName 工具名
     * @return 是否为已发布动态工具
     */
    @Override
    public boolean isEnabledDynamicTool(String toolName) {
        if (toolName == null || toolName.trim().isEmpty()) {
            return false;
        }
        if (!hasStudioSchema()) {
            return false;
        }
        return dynamicToolMapper.selectEnabledByToolName(toolName.trim()) != null;
    }

    /**
     * 执行动态工具。
     *
     * @param toolName  工具名
     * @param arguments 工具参数
     * @return 脚本执行结果
     */
    @Override
    public GroovyScriptResult executeDynamicTool(String toolName, Map<String, Object> arguments) {

        // 1、读取已上线动态工具配置。
        McpDynamicToolEntity entity = dynamicToolMapper.selectEnabledByToolName(toolName);
        if (entity == null) {
            return GroovyScriptResult.failure("动态 Tool 不存在或未上线: " + toolName, 0L);
        }

        // 2、读取当前 MCP 调用用户上下文。
        McpAuthContext authContext = McpAuthThreadLocal.get();

        // 3、构造 Groovy 脚本上下文。
        GroovyScriptContext scriptContext = new GroovyScriptContext();
        scriptContext.setParams(arguments);
        scriptContext.setUserId(authContext == null ? null : authContext.getUserId());
        scriptContext.setUserName(authContext == null ? null : authContext.getUsername());
        scriptContext.setToolName(entity.getToolName());
        scriptContext.setLinkedRequestKeyList(parseStringList(entity.getLinkedRequestKeys()));
        scriptContext.setLinkedDataSourceIdList(parseLongList(entity.getLinkedDataSourceIds()));
        scriptContext.setTimeoutMs(30000L);

        // 4、执行 Groovy 脚本。
        LOGGER.warn("[MCP-DYNAMIC-TOOL] 开始执行 Groovy，toolName={}，argumentNames={}，API白名单={}，数据源白名单={}",
                entity.getToolName(), arguments == null ? null : arguments.keySet(),
                scriptContext.getLinkedRequestKeyList(), scriptContext.getLinkedDataSourceIdList());
        return groovyScriptExecuteService.execute(entity.getGroovyScript(), scriptContext);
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
     * 解析字符串数组 JSON。
     *
     * @param json JSON 文本
     * @return 字符串列表
     */
    private List<String> parseStringList(String json) {
        try {
            if (json == null || json.trim().isEmpty()) {
                return new ArrayList<String>();
            }
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception exception) {
            return new ArrayList<String>();
        }
    }

    /**
     * 解析数据源 ID 数组 JSON。
     *
     * @param json JSON 文本
     * @return 数据源 ID 列表
     */
    private List<Long> parseLongList(String json) {
        try {
            if (json == null || json.trim().isEmpty()) {
                return new ArrayList<Long>();
            }
            return objectMapper.readValue(json, new TypeReference<List<Long>>() {
            });
        } catch (Exception exception) {
            return new ArrayList<Long>();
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
}
