package com.lzh.mcp.models.mcp.service;

import com.lzh.mcp.models.mcp.pojo.dto.StudioFilePresignReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioResourceSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.ResourceRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioFilePresignRes;

import java.util.List;

/**
 * 创作空间 Resource 业务接口。
 *
 * @author lzh
 */
public interface StudioResourceService {

    /**
     * 查询创作空间 Resource 列表。
     *
     * @param currentUserId 当前用户 ID
     * @return Resource 列表
     */
    List<ResourceRes> listResources(Long currentUserId);

    /**
     * 创建 Resource。
     *
     * @param currentUserId 当前用户 ID
     * @param req Resource 保存请求
     * @return Resource 响应
     */
    ResourceRes createResource(Long currentUserId, StudioResourceSaveReq req);

    /**
     * 修改 Resource。
     *
     * @param currentUserId 当前用户 ID
     * @param id Resource ID
     * @param req Resource 保存请求
     * @return Resource 响应
     */
    ResourceRes updateResource(Long currentUserId, Long id, StudioResourceSaveReq req);

    /**
     * 删除 Resource。
     *
     * @param currentUserId 当前用户 ID
     * @param id Resource ID
     */
    void deleteResource(Long currentUserId, Long id);

    /**
     * 创建 Resource 上传地址。
     *
     * @param req 上传请求
     * @return 上传地址响应
     */
    StudioFilePresignRes presignUpload(StudioFilePresignReq req);

    /**
     * 创建 Resource 下载地址。
     *
     * @param id Resource ID
     * @return 下载地址响应
     */
    StudioFilePresignRes presignDownload(Long id);

    /**
     * 修改 Resource 发布状态。
     *
     * @param currentUserId 当前用户 ID
     * @param id Resource ID
     * @param publishStatus 发布状态
     * @return Resource 响应
     */
    ResourceRes publishResource(Long currentUserId, Long id, Integer publishStatus);

    /**
     * 读取 Resource 正文。
     *
     * @param resourceUri Resource URI
     * @return Resource 正文
     */
    String readResourceText(String resourceUri);
}
