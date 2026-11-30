package com.lzh.mcp.models.audit.pojo.vo;

import lombok.Data;

import java.util.Date;

/**
 * 审计日志响应。
 *
 * @author lzh
 */
@Data
public class AuditLogRes {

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
