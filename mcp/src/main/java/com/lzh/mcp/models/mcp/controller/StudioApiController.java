package com.lzh.mcp.models.mcp.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import com.lzh.mcp.models.mcp.pojo.dto.StudioApiDebugReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioApiSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioApiTemporaryDebugReq;
import com.lzh.mcp.models.mcp.pojo.vo.StudioApiDebugRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioApiRes;
import com.lzh.mcp.models.mcp.service.StudioApiService;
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
 * 创作空间 API 接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/share/studio/apis")
public class StudioApiController {

    @Autowired
    private StudioApiService studioApiService;

    /**
     * 查询创作空间 API 列表。
     *
     * @return API 列表
     */
    @GetMapping
    public ApiResponse<List<StudioApiRes>> listApis() {
        return ApiResponse.success(studioApiService.listStudioApis(currentUserId()));
    }

    /**
     * 创建 API 配置。
     *
     * @param req API 保存请求
     * @return API 响应
     */
    @PostMapping
    public ApiResponse<StudioApiRes> createApi(@RequestBody StudioApiSaveReq req) {
        return ApiResponse.success(studioApiService.createApi(currentUserId(), req));
    }

    /**
     * 修改 API 配置。
     *
     * @param id  API ID
     * @param req API 保存请求
     * @return API 响应
     */
    @PutMapping("/{id}")
    public ApiResponse<StudioApiRes> updateApi(@PathVariable Long id, @RequestBody StudioApiSaveReq req) {
        return ApiResponse.success(studioApiService.updateApi(currentUserId(), id, req));
    }

    /**
     * 删除 API 配置。
     *
     * @param id API ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteApi(@PathVariable Long id) {
        studioApiService.deleteApi(currentUserId(), id);
        return ApiResponse.success();
    }

    /**
     * 调试未保存的 API 配置。
     *
     * @param req 临时调试请求
     * @return 调试响应
     */
    @PostMapping("/debug")
    public ApiResponse<StudioApiDebugRes> debugTemporary(@RequestBody StudioApiTemporaryDebugReq req) {
        return ApiResponse.success(studioApiService.debugTemporary(currentUserId(), req));
    }

    /**
     * 调试已保存的 API 配置。
     *
     * @param id  API ID
     * @param req 调试请求
     * @return 调试响应
     */
    @PostMapping("/{id}/debug")
    public ApiResponse<StudioApiDebugRes> debugSaved(@PathVariable Long id, @RequestBody StudioApiDebugReq req) {
        return ApiResponse.success(studioApiService.debugSaved(currentUserId(), id, req));
    }

    /**
     * 公开发布 API。
     *
     * @param id API ID
     * @return API 响应
     */
    @PostMapping("/{id}/publish")
    public ApiResponse<StudioApiRes> publish(@PathVariable Long id) {
        return ApiResponse.success(studioApiService.publishApi(currentUserId(), id, 2));
    }

    /**
     * 不公开发布 API。
     *
     * @param id API ID
     * @return API 响应
     */
    @PostMapping("/{id}/publish-private")
    public ApiResponse<StudioApiRes> publishPrivate(@PathVariable Long id) {
        return ApiResponse.success(studioApiService.publishApi(currentUserId(), id, 1));
    }

    /**
     * 下线 API。
     *
     * @param id API ID
     * @return API 响应
     */
    @PostMapping("/{id}/unpublish")
    public ApiResponse<StudioApiRes> unpublish(@PathVariable Long id) {
        return ApiResponse.success(studioApiService.publishApi(currentUserId(), id, 0));
    }

    /**
     * 获取当前后台用户 ID。
     *
     * @return 当前后台用户 ID
     */
    private Long currentUserId() {
        return AdminAuthThreadLocal.getCurrentUserId();
    }
}
