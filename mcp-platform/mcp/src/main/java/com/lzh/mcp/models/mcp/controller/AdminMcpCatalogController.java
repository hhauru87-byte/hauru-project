package com.lzh.mcp.models.mcp.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.models.mcp.pojo.vo.DynamicToolRes;
import com.lzh.mcp.models.mcp.pojo.vo.PromptTemplateRes;
import com.lzh.mcp.models.mcp.pojo.vo.ResourceRes;
import com.lzh.mcp.models.mcp.service.McpCatalogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理后台 MCP 能力目录接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/admin")
public class AdminMcpCatalogController {

    @Autowired
    private McpCatalogService catalogService;

    /**
     * 查询动态工具列表。
     *
     * @return 动态工具列表
     */
    @GetMapping("/dynamic-tools")
    public ApiResponse<List<DynamicToolRes>> listDynamicTools() {
        return ApiResponse.success(catalogService.listDynamicTools());
    }

    /**
     * 查询 Prompt 模板列表。
     *
     * @return Prompt 模板列表
     */
    @GetMapping("/prompt-templates")
    public ApiResponse<List<PromptTemplateRes>> listPromptTemplates() {
        return ApiResponse.success(catalogService.listPromptTemplates());
    }

    /**
     * 查询 Resource 列表。
     *
     * @return Resource 列表
     */
    @GetMapping("/resources")
    public ApiResponse<List<ResourceRes>> listResources() {
        return ApiResponse.success(catalogService.listResources());
    }

    /**
     * 启用 Resource。
     *
     * @param id Resource ID
     * @return 操作结果
     */
    @PostMapping("/resources/{id}/enable")
    public ApiResponse<Void> enableResource(@PathVariable Long id) {
        catalogService.updateResourceEnabled(id, 1);
        return ApiResponse.success();
    }

    /**
     * 禁用 Resource。
     *
     * @param id Resource ID
     * @return 操作结果
     */
    @PostMapping("/resources/{id}/disable")
    public ApiResponse<Void> disableResource(@PathVariable Long id) {
        catalogService.updateResourceEnabled(id, 0);
        return ApiResponse.success();
    }
}
