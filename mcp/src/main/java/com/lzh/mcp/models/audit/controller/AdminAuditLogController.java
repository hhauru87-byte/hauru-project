package com.lzh.mcp.models.audit.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.common.security.AdminAccessService;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import com.lzh.mcp.models.audit.pojo.vo.AuditLogRes;
import com.lzh.mcp.models.audit.service.McpAuditLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理后台审计日志接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/admin/audit-logs")
public class AdminAuditLogController {

    @Autowired
    private McpAuditLogService auditLogService;

    @Autowired
    private AdminAccessService adminAccessService;

    /**
     * 查询审计日志列表。
     *
     * @return 审计日志列表
     */
    @GetMapping
    public ApiResponse<List<AuditLogRes>> listAuditLogs() {
        return ApiResponse.success(auditLogService.listAuditLogs(AdminAuthThreadLocal.getCurrentUserId(),
                adminAccessService.isCurrentUserSuperAdmin()));
    }
}
