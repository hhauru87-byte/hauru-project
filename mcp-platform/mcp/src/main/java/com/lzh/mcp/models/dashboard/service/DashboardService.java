package com.lzh.mcp.models.dashboard.service;

import com.lzh.mcp.models.dashboard.pojo.vo.DashboardRes;

/**
 * 管理后台首页统计业务接口。
 *
 * @author lzh
 */
public interface DashboardService {

    /**
     * 查询首页统计数据。
     *
     * @return 首页统计响应
     */
    DashboardRes getDashboard();
}
