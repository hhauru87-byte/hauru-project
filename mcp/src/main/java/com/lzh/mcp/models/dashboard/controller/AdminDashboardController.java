package com.lzh.mcp.models.dashboard.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.models.dashboard.pojo.vo.DashboardRes;
import com.lzh.mcp.models.dashboard.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理后台首页统计接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    @Autowired
    private DashboardService dashboardService;

    /**
     * 查询首页统计数据。
     *
     * @return 首页统计响应
     */
    @GetMapping
    public ApiResponse<DashboardRes> getDashboard() {
        return ApiResponse.success(dashboardService.getDashboard());
    }
}
