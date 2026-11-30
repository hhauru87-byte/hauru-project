package com.lzh.mcp.models.mcp.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import com.lzh.mcp.models.mcp.pojo.dto.DataSourceSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.DataSourceRes;
import com.lzh.mcp.models.mcp.service.DataSourceService;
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
 * 管理后台数据源接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/admin/data-sources")
public class AdminDataSourceController {

    @Autowired
    private DataSourceService dataSourceService;

    /**
     * 查询数据源列表。
     *
     * @return 数据源列表
     */
    @GetMapping
    public ApiResponse<List<DataSourceRes>> listDataSources() {
        return ApiResponse.success(dataSourceService.listDataSources());
    }

    /**
     * 创建数据源。
     *
     * @param req 数据源保存请求
     * @return 数据源响应
     */
    @PostMapping
    public ApiResponse<DataSourceRes> createDataSource(@RequestBody DataSourceSaveReq req) {
        return ApiResponse.success(dataSourceService.createDataSource(AdminAuthThreadLocal.getCurrentUserId(), req));
    }

    /**
     * 修改数据源。
     *
     * @param id  数据源 ID
     * @param req 数据源保存请求
     * @return 数据源响应
     */
    @PutMapping("/{id}")
    public ApiResponse<DataSourceRes> updateDataSource(@PathVariable Long id, @RequestBody DataSourceSaveReq req) {
        return ApiResponse.success(dataSourceService.updateDataSource(AdminAuthThreadLocal.getCurrentUserId(), id, req));
    }

    /**
     * 删除数据源。
     *
     * @param id 数据源 ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteDataSource(@PathVariable Long id) {
        dataSourceService.deleteDataSource(id);
        return ApiResponse.success();
    }

    /**
     * 测试未保存的数据源连接。
     *
     * @param req 数据源保存请求
     * @return 操作结果
     */
    @PostMapping("/test-connection")
    public ApiResponse<Void> testTemporaryConnection(@RequestBody DataSourceSaveReq req) {
        dataSourceService.testTemporaryConnection(req);
        return ApiResponse.success();
    }

    /**
     * 测试已保存的数据源连接。
     *
     * @param id  数据源 ID
     * @param req 数据源保存请求
     * @return 操作结果
     */
    @PostMapping("/{id}/test-connection")
    public ApiResponse<Void> testSavedConnection(@PathVariable Long id, @RequestBody DataSourceSaveReq req) {
        dataSourceService.testSavedConnection(id, req);
        return ApiResponse.success();
    }
}
