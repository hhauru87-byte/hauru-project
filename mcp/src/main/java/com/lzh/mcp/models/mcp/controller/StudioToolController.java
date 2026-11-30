package com.lzh.mcp.models.mcp.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.common.threadlocal.AdminAuthContext;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import com.lzh.mcp.models.mcp.pojo.dto.StudioToolDebugReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioToolSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.StudioToolDebugRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioToolRes;
import com.lzh.mcp.models.mcp.service.StudioToolService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 创作空间动态工具接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/share/studio/tools")
public class StudioToolController {

    @Autowired
    private StudioToolService studioToolService;

    /**
     * 查询动态工具列表。
     *
     * @return 动态工具列表
     */
    @GetMapping
    public ApiResponse<List<StudioToolRes>> listTools() {
        return ApiResponse.success(studioToolService.listTools(AdminAuthThreadLocal.getCurrentUserId()));
    }

    /**
     * 创建动态工具。
     *
     * @param req 动态工具保存请求
     * @return 动态工具响应
     */
    @PostMapping
    public ApiResponse<StudioToolRes> createTool(@RequestBody StudioToolSaveReq req) {
        return ApiResponse.success(studioToolService.createTool(AdminAuthThreadLocal.getCurrentUserId(), req));
    }

    /**
     * 修改动态工具。
     *
     * @param id  动态工具 ID
     * @param req 动态工具保存请求
     * @return 动态工具响应
     */
    @PutMapping("/{id}")
    public ApiResponse<StudioToolRes> updateTool(@PathVariable Long id, @RequestBody StudioToolSaveReq req) {
        return ApiResponse.success(studioToolService.updateTool(AdminAuthThreadLocal.getCurrentUserId(), id, req));
    }

    /**
     * 删除动态工具。
     *
     * @param id 动态工具 ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteTool(@PathVariable Long id) {
        studioToolService.deleteTool(AdminAuthThreadLocal.getCurrentUserId(), id);
        return ApiResponse.success();
    }

    /**
     * 调试未保存的动态工具。
     *
     * @param req 动态工具调试请求
     * @return 调试响应
     */
    @PostMapping("/debug")
    public ApiResponse<StudioToolDebugRes> debugTemporary(@RequestBody StudioToolDebugReq req) {
        AdminAuthContext context = AdminAuthThreadLocal.get();
        String username = context == null ? null : context.getUsername();
        return ApiResponse.success(studioToolService.debugTemporary(AdminAuthThreadLocal.getCurrentUserId(), username, req));
    }

    /**
     * 调试已保存的动态工具。
     *
     * @param id  动态工具 ID
     * @param req 动态工具调试请求
     * @return 调试响应
     */
    @PostMapping("/{id}/debug")
    public ApiResponse<StudioToolDebugRes> debugSaved(@PathVariable Long id, @RequestBody StudioToolDebugReq req) {
        AdminAuthContext context = AdminAuthThreadLocal.get();
        String username = context == null ? null : context.getUsername();
        return ApiResponse.success(studioToolService.debugSaved(AdminAuthThreadLocal.getCurrentUserId(), username, id, req));
    }

    /**
     * 公开发布动态工具。
     *
     * @param id 动态工具 ID
     * @return 动态工具响应
     */
    @PostMapping("/{id}/publish")
    public ApiResponse<StudioToolRes> publish(@PathVariable Long id) {
        return ApiResponse.success(studioToolService.publishTool(AdminAuthThreadLocal.getCurrentUserId(), id, 2));
    }

    /**
     * 不公开发布动态工具。
     *
     * @param id 动态工具 ID
     * @return 动态工具响应
     */
    @PostMapping("/{id}/publish-private")
    public ApiResponse<StudioToolRes> publishPrivate(@PathVariable Long id) {
        return ApiResponse.success(studioToolService.publishTool(AdminAuthThreadLocal.getCurrentUserId(), id, 1));
    }

    /**
     * 下线动态工具。
     *
     * @param id 动态工具 ID
     * @return 动态工具响应
     */
    @PostMapping("/{id}/unpublish")
    public ApiResponse<StudioToolRes> unpublish(@PathVariable Long id) {
        return ApiResponse.success(studioToolService.publishTool(AdminAuthThreadLocal.getCurrentUserId(), id, 0));
    }
}
