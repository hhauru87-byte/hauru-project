package com.lzh.mcp.models.mcp.service;

import com.lzh.mcp.models.mcp.pojo.dto.StudioToolDebugReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioToolSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.StudioToolDebugRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioToolRes;

import java.util.List;

/**
 * 创作空间动态工具业务接口。
 *
 * @author lzh
 */
public interface StudioToolService {

    /**
     * 查询动态工具列表。
     *
     * @return 动态工具列表
     */
    List<StudioToolRes> listTools(Long currentUserId);

    /**
     * 创建动态工具。
     *
     * @param req 动态工具保存请求
     * @return 动态工具响应
     */
    StudioToolRes createTool(Long currentUserId, StudioToolSaveReq req);

    /**
     * 修改动态工具。
     *
     * @param id  动态工具 ID
     * @param req 动态工具保存请求
     * @return 动态工具响应
     */
    StudioToolRes updateTool(Long currentUserId, Long id, StudioToolSaveReq req);

    /**
     * 删除动态工具。
     *
     * @param id 动态工具 ID
     */
    void deleteTool(Long currentUserId, Long id);

    /**
     * 调试未保存的动态工具。
     *
     * @param currentUserId 当前用户 ID
     * @param username      当前用户名
     * @param req           调试请求
     * @return 调试响应
     */
    StudioToolDebugRes debugTemporary(Long currentUserId, String username, StudioToolDebugReq req);

    /**
     * 调试已保存的动态工具。
     *
     * @param currentUserId 当前用户 ID
     * @param username      当前用户名
     * @param id            动态工具 ID
     * @param req           调试请求
     * @return 调试响应
     */
    StudioToolDebugRes debugSaved(Long currentUserId, String username, Long id, StudioToolDebugReq req);

    /**
     * 发布动态工具。
     *
     * @param id            动态工具 ID
     * @param publishStatus 发布状态
     * @return 动态工具响应
     */
    StudioToolRes publishTool(Long currentUserId, Long id, Integer publishStatus);
}
