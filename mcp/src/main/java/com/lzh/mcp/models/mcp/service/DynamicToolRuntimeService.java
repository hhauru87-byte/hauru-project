package com.lzh.mcp.models.mcp.service;

import com.lzh.mcp.models.mcp.pojo.vo.DynamicToolInfo;
import com.lzh.mcp.models.mcp.pojo.vo.GroovyScriptResult;

import java.util.List;
import java.util.Map;

/**
 * MCP 动态工具运行时业务接口。
 *
 * @author lzh
 */
public interface DynamicToolRuntimeService {

    /**
     * 查询当前 Token 允许看到的动态工具信息。
     *
     * @param allowedToolList 当前 Token 允许的工具名列表
     * @return 动态工具信息列表
     */
    List<DynamicToolInfo> listAllowedDynamicTools(List<String> allowedToolList);

    /**
     * 判断工具是否为已发布动态工具。
     *
     * @param toolName 工具名
     * @return 是否为已发布动态工具
     */
    boolean isEnabledDynamicTool(String toolName);

    /**
     * 执行动态工具。
     *
     * @param toolName  工具名
     * @param arguments 工具参数
     * @return 脚本执行结果
     */
    GroovyScriptResult executeDynamicTool(String toolName, Map<String, Object> arguments);
}
