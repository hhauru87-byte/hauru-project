package com.lzh.mcp.models.mcp.service.impl;

import com.lzh.mcp.common.security.AdminAccessService;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import com.lzh.mcp.models.mcp.constant.McpToolNameConstant;
import com.lzh.mcp.models.mcp.mapper.McpDynamicToolMapper;
import com.lzh.mcp.models.mcp.mapper.McpPromptTemplateMapper;
import com.lzh.mcp.models.mcp.mapper.McpResourceMapper;
import com.lzh.mcp.models.mcp.pojo.entity.McpDynamicToolEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpPromptTemplateEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpResourceEntity;
import com.lzh.mcp.models.mcp.pojo.vo.DynamicToolRes;
import com.lzh.mcp.models.mcp.pojo.vo.PromptTemplateRes;
import com.lzh.mcp.models.mcp.pojo.vo.ResourceRes;
import com.lzh.mcp.models.mcp.pojo.vo.ToolOptionRes;
import com.lzh.mcp.models.mcp.service.McpCatalogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * MCP 工具、Prompt 和 Resource 目录业务实现类。
 *
 * @author lzh
 */
@Service
public class McpCatalogServiceImpl implements McpCatalogService {

    @Autowired
    private McpDynamicToolMapper dynamicToolMapper;

    @Autowired
    private McpPromptTemplateMapper promptTemplateMapper;

    @Autowired
    private McpResourceMapper resourceMapper;

    @Autowired
    private AdminAccessService adminAccessService;

    /**
     * 查询内置工具选项。
     *
     * @return 内置工具选项列表
     */
    @Override
    public List<ToolOptionRes> listBuiltinTools() {
        // 1、内置工具由 Java 代码固定注册，第三天补充创作类工具。
        List<ToolOptionRes> list = new ArrayList<ToolOptionRes>();
        list.add(buildBuiltinTool("hello", "问候工具", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool("current_time", "当前时间", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool("system_info", "系统信息", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool("calculate", "数学计算", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool("create_request_config", "创建 API 请求配置", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool("list_request_configs", "查询 API 请求配置", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool("create_dynamic_tool", "创建动态 Tool 草稿", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool("list_dynamic_tools", "查询动态 Tool", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool("update_dynamic_tool_script", "更新动态 Tool 脚本", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool("create_prompt", "创建 MCP Prompt 模板", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool("render_prompt", "渲染 MCP Prompt", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool("create_resource", "创建 Markdown Resource", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool("create_skill", "创建 Bear Skill", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool("get_skill", "读取 Bear Skill", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool(McpToolNameConstant.LIST_DATA_SOURCES,
                "查询已发布数据源", "{\"type\":\"object\"}"));
        list.add(buildBuiltinTool(McpToolNameConstant.QUERY_DATA_SOURCE,
                "执行只读 SQL 查询", "{\"type\":\"object\"}"));
        return list;
    }

    /**
     * 查询动态工具列表。
     *
     * @return 动态工具列表
     */
    @Override
    public List<DynamicToolRes> listDynamicTools() {
        // 1、查询数据库中已有的动态工具配置。
        Long currentUserId = AdminAuthThreadLocal.getCurrentUserId();
        List<McpDynamicToolEntity> entityList = null;
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            entityList = dynamicToolMapper.selectAll();
        } else {
            entityList = dynamicToolMapper.selectStudioList(currentUserId);
        }

        // 2、转换成前端响应。
        List<DynamicToolRes> resList = new ArrayList<DynamicToolRes>();
        for (McpDynamicToolEntity entity : entityList) {
            DynamicToolRes res = new DynamicToolRes();
            res.setId(entity.getId());
            res.setToolName(entity.getToolName());
            res.setToolDescription(entity.getToolDescription());
            res.setInputSchema(entity.getInputSchema());
            res.setGroovyScript(entity.getGroovyScript() == null ? "" : entity.getGroovyScript());
            res.setLinkedRequestKeys(entity.getLinkedRequestKeys() == null ? "[]" : entity.getLinkedRequestKeys());
            res.setLinkedDataSourceIds(entity.getLinkedDataSourceIds() == null ? "[]" : entity.getLinkedDataSourceIds());
            res.setCreatorId(entity.getCreatorId());
            res.setEnabled(entity.getIsEnabled());
            res.setIsEnabled(entity.getIsEnabled());
            res.setPublishStatus(entity.getPublishStatus() == null ? entity.getIsEnabled() : entity.getPublishStatus());
            res.setCreateTime(entity.getCreateTime());
            res.setUpdateTime(entity.getUpdateTime());
            resList.add(res);
        }
        return resList;
    }

    /**
     * 查询 Prompt 模板列表。
     *
     * @return Prompt 模板列表
     */
    @Override
    public List<PromptTemplateRes> listPromptTemplates() {
        Long currentUserId = AdminAuthThreadLocal.getCurrentUserId();
        List<McpPromptTemplateEntity> entityList = null;
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            entityList = promptTemplateMapper.selectAll();
        } else {
            entityList = promptTemplateMapper.selectStudioList(currentUserId);
        }
        List<PromptTemplateRes> resList = new ArrayList<PromptTemplateRes>();
        for (McpPromptTemplateEntity entity : entityList) {
            PromptTemplateRes res = new PromptTemplateRes();
            res.setId(entity.getId());
            res.setPromptName(entity.getPromptName());
            res.setTitle(entity.getTitle());
            res.setDescription(entity.getDescription());
            res.setTemplateContent(entity.getTemplateContent());
            res.setArgumentsSchema(entity.getArgumentsSchema());
            res.setLinkedToolNames(entity.getLinkedToolNames());
            res.setEnabled(entity.getIsEnabled());
            res.setIsEnabled(entity.getIsEnabled());
            res.setPublishStatus(entity.getPublishStatus());
            res.setCreatorId(entity.getCreatorId());
            res.setCreateTime(entity.getCreateTime());
            res.setUpdateTime(entity.getUpdateTime());
            resList.add(res);
        }
        return resList;
    }

    /**
     * 查询 Resource 列表。
     *
     * @return Resource 列表
     */
    @Override
    public List<ResourceRes> listResources() {
        Long currentUserId = AdminAuthThreadLocal.getCurrentUserId();
        List<McpResourceEntity> entityList = null;
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            entityList = resourceMapper.selectAll();
        } else {
            entityList = resourceMapper.selectStudioList(currentUserId);
        }
        List<ResourceRes> resList = new ArrayList<ResourceRes>();
        for (McpResourceEntity entity : entityList) {
            ResourceRes res = new ResourceRes();
            res.setId(entity.getId());
            res.setResourceUri(entity.getResourceUri());
            res.setResourceName(entity.getName());
            res.setName(entity.getName());
            res.setDescription(entity.getDescription());
            res.setContentType(entity.getMimeType());
            res.setMimeType(entity.getMimeType());
            res.setObjectKey(entity.getObjectKey());
            res.setFileName(entity.getFileName());
            res.setFileSize(entity.getFileSize());
            res.setCreatorId(entity.getCreatorId());
            res.setEnabled(entity.getIsEnabled());
            res.setIsEnabled(entity.getIsEnabled());
            res.setPublishStatus(entity.getPublishStatus());
            res.setCreateTime(entity.getCreateTime());
            res.setUpdateTime(entity.getUpdateTime());
            resList.add(res);
        }
        return resList;
    }

    /**
     * 修改 Resource 启用状态。
     *
     * @param id        Resource ID
     * @param isEnabled 是否启用
     */
    @Override
    public void updateResourceEnabled(Long id, Integer isEnabled) {
        // 1、目录页启停属于管理员治理能力，只允许超级管理员操作。
        adminAccessService.requireCurrentUserSuperAdmin();
        resourceMapper.updateEnabled(id, isEnabled);
    }

    /**
     * 构建内置工具选项。
     *
     * @param toolName    工具名
     * @param description 工具描述
     * @param inputSchema 输入参数 Schema
     * @return 工具选项
     */
    private ToolOptionRes buildBuiltinTool(String toolName, String description, String inputSchema) {
        ToolOptionRes res = new ToolOptionRes();
        res.setToolName(toolName);
        res.setToolType("BUILTIN");
        res.setDescription(description);
        res.setInputSchema(inputSchema);
        return res;
    }
}
