package com.lzh.mcp.models.mcp.service;

import com.lzh.mcp.models.mcp.pojo.vo.DynamicToolRes;
import com.lzh.mcp.models.mcp.pojo.vo.PromptTemplateRes;
import com.lzh.mcp.models.mcp.pojo.vo.ResourceRes;
import com.lzh.mcp.models.mcp.pojo.vo.ToolOptionRes;

import java.util.List;

/**
 * MCP 工具、Prompt 和 Resource 目录业务接口。
 *
 * @author lzh
 */
public interface McpCatalogService {

    /**
     * 查询内置工具选项。
     *
     * @return 内置工具选项列表
     */
    List<ToolOptionRes> listBuiltinTools();

    /**
     * 查询动态工具列表。
     *
     * @return 动态工具列表
     */
    List<DynamicToolRes> listDynamicTools();

    /**
     * 查询 Prompt 模板列表。
     *
     * @return Prompt 模板列表
     */
    List<PromptTemplateRes> listPromptTemplates();

    /**
     * 查询 Resource 列表。
     *
     * @return Resource 列表
     */
    List<ResourceRes> listResources();

    /**
     * 修改 Resource 启用状态。
     *
     * @param id        Resource ID
     * @param isEnabled 是否启用
     */
    void updateResourceEnabled(Long id, Integer isEnabled);
}
