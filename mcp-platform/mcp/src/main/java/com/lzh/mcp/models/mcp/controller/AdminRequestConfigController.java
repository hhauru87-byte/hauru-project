package com.lzh.mcp.models.mcp.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import com.lzh.mcp.models.mcp.pojo.dto.StudioApiSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.StudioApiRes;
import com.lzh.mcp.models.mcp.service.StudioApiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理后台 API 请求配置接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/admin/request-configs")
public class AdminRequestConfigController {

    @Autowired
    private StudioApiService studioApiService;

    /**
     * 查询全部 API 请求配置。
     *
     * @return API 请求配置列表
     */
    @GetMapping
    public ApiResponse<List<StudioApiRes>> listRequestConfigs() {
        return ApiResponse.success(studioApiService.listAdminApis(AdminAuthThreadLocal.getCurrentUserId()));
    }

    /**
     * 创建 API 请求配置。
     *
     * @param req API 保存请求
     * @return API 响应
     */
    @PostMapping
    public ApiResponse<StudioApiRes> createRequestConfig(@RequestBody StudioApiSaveReq req) {
        return ApiResponse.success(studioApiService.createApi(AdminAuthThreadLocal.getCurrentUserId(), req));
    }

    /**
     * 修改 API 请求配置。
     *
     * @param id  API ID
     * @param req API 保存请求
     * @return API 响应
     */
    @PutMapping("/{id}")
    public ApiResponse<StudioApiRes> updateRequestConfig(@PathVariable Long id, @RequestBody StudioApiSaveReq req) {
        return ApiResponse.success(studioApiService.updateApi(AdminAuthThreadLocal.getCurrentUserId(), id, req));
    }
}
