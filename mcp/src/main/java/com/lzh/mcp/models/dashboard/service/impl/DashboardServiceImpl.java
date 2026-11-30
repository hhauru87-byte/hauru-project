package com.lzh.mcp.models.dashboard.service.impl;

import com.lzh.mcp.models.audit.service.McpAuditLogService;
import com.lzh.mcp.common.security.AdminAccessService;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import com.lzh.mcp.models.dashboard.pojo.vo.DashboardRes;
import com.lzh.mcp.models.dashboard.service.DashboardService;
import com.lzh.mcp.models.mcp.mapper.McpDynamicToolMapper;
import com.lzh.mcp.models.mcp.mapper.McpRequestConfigMapper;
import com.lzh.mcp.models.mcp.mapper.McpUserTokenMapper;
import com.lzh.mcp.models.rbac.mapper.McpRoleMapper;
import com.lzh.mcp.models.users.mapper.McpUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 管理后台首页统计业务实现类。
 *
 * @author lzh
 */
@Service
public class DashboardServiceImpl implements DashboardService {

    @Autowired
    private McpUserMapper userMapper;

    @Autowired
    private McpRoleMapper roleMapper;

    @Autowired
    private McpUserTokenMapper tokenMapper;

    @Autowired
    private McpRequestConfigMapper requestConfigMapper;

    @Autowired
    private McpDynamicToolMapper dynamicToolMapper;

    @Autowired
    private McpAuditLogService auditLogService;

    @Autowired
    private AdminAccessService adminAccessService;

    /**
     * 查询首页统计数据。
     *
     * @return 首页统计响应
     */
    @Override
    public DashboardRes getDashboard() {
        // 1、根据当前登录用户身份决定统计范围。
        Long currentUserId = AdminAuthThreadLocal.getCurrentUserId();
        boolean superAdmin = adminAccessService.isCurrentUserSuperAdmin();

        // 2、分别查询各个业务模块的统计值。
        DashboardRes res = new DashboardRes();
        if (superAdmin) {
            res.setUsers(userMapper.countAll());
            res.setRoles(roleMapper.countAll());
            res.setActiveTokens(tokenMapper.countActive());
            res.setEnabledRequests(requestConfigMapper.countEnabled());
            res.setEnabledDynamicTools(dynamicToolMapper.countEnabled());
        } else {
            res.setUsers(1);
            res.setRoles(0);
            res.setActiveTokens(tokenMapper.countActiveByUserId(currentUserId));
            res.setEnabledRequests(requestConfigMapper.countEnabledByCreatorId(currentUserId));
            res.setEnabledDynamicTools(dynamicToolMapper.countEnabledByCreatorId(currentUserId));
        }

        // 3、查询今日工具调用和最近审计日志。
        res.setTodayCalls(auditLogService.countTodayCalls(currentUserId, superAdmin));
        res.setRecentAudits(auditLogService.listRecentAuditLogs(currentUserId, superAdmin));
        return res;
    }
}
