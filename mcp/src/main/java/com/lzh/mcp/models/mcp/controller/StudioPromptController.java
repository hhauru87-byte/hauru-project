package com.lzh.mcp.models.mcp.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import com.lzh.mcp.models.mcp.pojo.dto.StudioPromptDebugReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioPromptSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.PromptTemplateRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioPromptDebugRes;
import com.lzh.mcp.models.mcp.service.StudioPromptService;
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
 * 创作空间 Prompt 接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/share/studio/prompts")
public class StudioPromptController {

    @Autowired
    private StudioPromptService studioPromptService;

    /**
     * 查询 Prompt 列表。
     *
     * @return Prompt 列表
     */
    @GetMapping
    public ApiResponse<List<PromptTemplateRes>> listPrompts() {
        return ApiResponse.success(studioPromptService.listPrompts(currentUserId()));
    }

    /**
     * 创建 Prompt。
     *
     * @param req Prompt 保存请求
     * @return Prompt 响应
     */
    @PostMapping
    public ApiResponse<PromptTemplateRes> createPrompt(@RequestBody StudioPromptSaveReq req) {
        return ApiResponse.success(studioPromptService.createPrompt(currentUserId(), req));
    }

    /**
     * 修改 Prompt。
     *
     * @param id Prompt ID
     * @param req Prompt 保存请求
     * @return Prompt 响应
     */
    @PutMapping("/{id}")
    public ApiResponse<PromptTemplateRes> updatePrompt(@PathVariable Long id, @RequestBody StudioPromptSaveReq req) {
        return ApiResponse.success(studioPromptService.updatePrompt(currentUserId(), id, req));
    }

    /**
     * 删除 Prompt。
     *
     * @param id Prompt ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deletePrompt(@PathVariable Long id) {
        studioPromptService.deletePrompt(currentUserId(), id);
        return ApiResponse.success();
    }

    /**
     * 预览 Prompt 渲染结果。
     *
     * @param req Prompt 预览请求
     * @return 预览响应
     */
    @PostMapping("/debug")
    public ApiResponse<StudioPromptDebugRes> debugPrompt(@RequestBody StudioPromptDebugReq req) {
        return ApiResponse.success(studioPromptService.debugPrompt(req));
    }

    /**
     * 公开发布 Prompt。
     *
     * @param id Prompt ID
     * @return Prompt 响应
     */
    @PostMapping("/{id}/publish")
    public ApiResponse<PromptTemplateRes> publish(@PathVariable Long id) {
        return ApiResponse.success(studioPromptService.publishPrompt(currentUserId(), id, 2));
    }

    /**
     * 不公开发布 Prompt。
     *
     * @param id Prompt ID
     * @return Prompt 响应
     */
    @PostMapping("/{id}/publish-private")
    public ApiResponse<PromptTemplateRes> publishPrivate(@PathVariable Long id) {
        return ApiResponse.success(studioPromptService.publishPrompt(currentUserId(), id, 1));
    }

    /**
     * 下线 Prompt。
     *
     * @param id Prompt ID
     * @return Prompt 响应
     */
    @PostMapping("/{id}/unpublish")
    public ApiResponse<PromptTemplateRes> unpublish(@PathVariable Long id) {
        return ApiResponse.success(studioPromptService.publishPrompt(currentUserId(), id, 0));
    }

    /**
     * 获取当前登录用户 ID。
     *
     * @return 当前用户 ID
     */
    private Long currentUserId() {
        return AdminAuthThreadLocal.getCurrentUserId();
    }
}
