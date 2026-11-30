package com.lzh.mcp.models.dashboard.pojo.vo;

import com.lzh.mcp.models.audit.pojo.vo.AuditLogRes;
import lombok.Data;

import java.util.List;

/**
 * 管理后台首页统计响应。
 *
 * @author lzh
 */
@Data
public class DashboardRes {

    private Integer users;
    private Integer roles;
    private Integer activeTokens;
    private Integer enabledRequests;
    private Integer enabledDynamicTools;
    private Integer todayCalls;
    private List<AuditLogRes> recentAudits;
}
