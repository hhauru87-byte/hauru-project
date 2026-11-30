package com.lzh.mcp.models.mcp.service;

import com.lzh.mcp.models.mcp.pojo.dto.StudioApiDebugReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioApiSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioApiTemporaryDebugReq;
import com.lzh.mcp.models.mcp.pojo.vo.StudioApiDebugRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioApiRes;

import java.util.List;

/**
 * 创作空间 API 业务接口。
 *
 * @author lzh
 */
public interface StudioApiService {

    /**
     * 查询管理后台 API 配置列表。
     *
     * @return API 配置列表
     */
    List<StudioApiRes> listAdminApis(Long currentUserId);

    /**
     * 查询创作空间 API 列表。
     *
     * @param currentUserId 当前登录用户 ID
     * @return API 列表
     */
    List<StudioApiRes> listStudioApis(Long currentUserId);

    /**
     * 创建 API 配置。
     *
     * @param currentUserId 当前登录用户 ID
     * @param req           API 保存请求
     * @return API 响应
     */
    StudioApiRes createApi(Long currentUserId, StudioApiSaveReq req);

    /**
     * 修改 API 配置。
     *
     * @param currentUserId 当前登录用户 ID
     * @param id            API ID
     * @param req           API 保存请求
     * @return API 响应
     */
    StudioApiRes updateApi(Long currentUserId, Long id, StudioApiSaveReq req);

    /**
     * 删除 API 配置。
     *
     * @param currentUserId 当前登录用户 ID
     * @param id            API ID
     */
    void deleteApi(Long currentUserId, Long id);

    /**
     * 调试未保存的 API 配置。
     *
     * @param currentUserId 当前登录用户 ID
     * @param req           临时调试请求
     * @return 调试响应
     */
    StudioApiDebugRes debugTemporary(Long currentUserId, StudioApiTemporaryDebugReq req);

    /**
     * 调试已保存的 API 配置。
     *
     * @param currentUserId 当前登录用户 ID
     * @param id            API ID
     * @param req           调试请求
     * @return 调试响应
     */
    StudioApiDebugRes debugSaved(Long currentUserId, Long id, StudioApiDebugReq req);

    /**
     * 发布 API。
     *
     * @param currentUserId 当前登录用户 ID
     * @param id            API ID
     * @param publishStatus 发布状态
     * @return API 响应
     */
    StudioApiRes publishApi(Long currentUserId, Long id, Integer publishStatus);
}
