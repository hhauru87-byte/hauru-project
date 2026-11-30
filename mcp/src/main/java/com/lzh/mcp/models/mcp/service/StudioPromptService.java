package com.lzh.mcp.models.mcp.service;

import com.lzh.mcp.models.mcp.pojo.dto.StudioPromptDebugReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioPromptSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.PromptTemplateRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioPromptDebugRes;

import java.util.List;
import java.util.Map;

/**
 * 创作空间 Prompt 业务接口。
 *
 * @author lzh
 */
public interface StudioPromptService {

    /**
     * 查询创作空间 Prompt 列表。
     *
     * @param currentUserId 当前用户 ID
     * @return Prompt 列表
     */
    List<PromptTemplateRes> listPrompts(Long currentUserId);

    /**
     * 创建 Prompt。
     *
     * @param currentUserId 当前用户 ID
     * @param req Prompt 保存请求
     * @return Prompt 响应
     */
    PromptTemplateRes createPrompt(Long currentUserId, StudioPromptSaveReq req);

    /**
     * 修改 Prompt。
     *
     * @param currentUserId 当前用户 ID
     * @param id Prompt ID
     * @param req Prompt 保存请求
     * @return Prompt 响应
     */
    PromptTemplateRes updatePrompt(Long currentUserId, Long id, StudioPromptSaveReq req);

    /**
     * 删除 Prompt。
     *
     * @param currentUserId 当前用户 ID
     * @param id Prompt ID
     */
    void deletePrompt(Long currentUserId, Long id);

    /**
     * 预览 Prompt 渲染结果。
     *
     * @param req Prompt 预览请求
     * @return Prompt 预览结果
     */
    StudioPromptDebugRes debugPrompt(StudioPromptDebugReq req);

    /**
     * 修改 Prompt 发布状态。
     *
     * @param currentUserId 当前用户 ID
     * @param id Prompt ID
     * @param publishStatus 发布状态
     * @return Prompt 响应
     */
    PromptTemplateRes publishPrompt(Long currentUserId, Long id, Integer publishStatus);

    /**
     * 渲染已保存的 Prompt。
     *
     * @param promptName Prompt 名称
     * @param arguments 模板参数
     * @return 渲染后的 Prompt 内容
     */
    String renderSavedPrompt(String promptName, Map<String, Object> arguments);
}
