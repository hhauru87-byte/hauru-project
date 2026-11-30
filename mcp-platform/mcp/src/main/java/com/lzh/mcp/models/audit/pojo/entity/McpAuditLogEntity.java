package com.lzh.mcp.models.audit.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * MCP 调用审计日志实体，对应 mcp_audit_log 表。
 *
 * @author lzh
 */
@Data
public class McpAuditLogEntity {

    private Long id;
    private Date createTime;
    private Long userId;
    private String userName;
    private String toolName;
    private String capabilityType;
    private String capabilityName;
    private String capabilityAction;
    private String requestParams;
    private String responseSummary;
    private String status;
    private Long durationMs;
    private String errorMessage;
}
