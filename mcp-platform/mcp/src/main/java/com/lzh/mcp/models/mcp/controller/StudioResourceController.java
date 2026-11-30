package com.lzh.mcp.models.mcp.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import com.lzh.mcp.models.mcp.pojo.dto.StudioFilePresignReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioResourceSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.ResourceRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioFilePresignRes;
import com.lzh.mcp.models.mcp.service.StudioResourceService;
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
 * 创作空间 Resource 接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/share/studio/resources")
public class StudioResourceController {

    @Autowired
    private StudioResourceService studioResourceService;

    /**
     * 查询 Resource 列表。
     *
     * @return Resource 列表
     */
    @GetMapping
    public ApiResponse<List<ResourceRes>> listResources() {
        return ApiResponse.success(studioResourceService.listResources(currentUserId()));
    }

    /**
     * 创建 Resource。
     *
     * @param req Resource 保存请求
     * @return Resource 响应
     */
    @PostMapping
    public ApiResponse<ResourceRes> createResource(@RequestBody StudioResourceSaveReq req) {
        return ApiResponse.success(studioResourceService.createResource(currentUserId(), req));
    }

    /**
     * 修改 Resource。
     *
     * @param id Resource ID
     * @param req Resource 保存请求
     * @return Resource 响应
     */
    @PutMapping("/{id}")
    public ApiResponse<ResourceRes> updateResource(@PathVariable Long id, @RequestBody StudioResourceSaveReq req) {
        return ApiResponse.success(studioResourceService.updateResource(currentUserId(), id, req));
    }

    /**
     * 删除 Resource。
     *
     * @param id Resource ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteResource(@PathVariable Long id) {
        studioResourceService.deleteResource(currentUserId(), id);
        return ApiResponse.success();
    }

    /**
     * 获取 Resource 上传地址。
     *
     * @param req 上传请求
     * @return 上传地址
     */
    @PostMapping("/presign-upload")
    public ApiResponse<StudioFilePresignRes> presignUpload(@RequestBody StudioFilePresignReq req) {
        return ApiResponse.success(studioResourceService.presignUpload(req));
    }

    /**
     * 获取 Resource 下载地址。
     *
     * @param id Resource ID
     * @return 下载地址
     */
    @GetMapping("/{id}/presign-download")
    public ApiResponse<StudioFilePresignRes> presignDownload(@PathVariable Long id) {
        return ApiResponse.success(studioResourceService.presignDownload(id));
    }

    /**
     * 公开发布 Resource。
     *
     * @param id Resource ID
     * @return Resource 响应
     */
    @PostMapping("/{id}/publish")
    public ApiResponse<ResourceRes> publish(@PathVariable Long id) {
        return ApiResponse.success(studioResourceService.publishResource(currentUserId(), id, 2));
    }

    /**
     * 不公开发布 Resource。
     *
     * @param id Resource ID
     * @return Resource 响应
     */
    @PostMapping("/{id}/publish-private")
    public ApiResponse<ResourceRes> publishPrivate(@PathVariable Long id) {
        return ApiResponse.success(studioResourceService.publishResource(currentUserId(), id, 1));
    }

    /**
     * 下线 Resource。
     *
     * @param id Resource ID
     * @return Resource 响应
     */
    @PostMapping("/{id}/unpublish")
    public ApiResponse<ResourceRes> unpublish(@PathVariable Long id) {
        return ApiResponse.success(studioResourceService.publishResource(currentUserId(), id, 0));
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
