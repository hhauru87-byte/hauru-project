package com.lzh.mcp.models.audit.service;

import com.lzh.mcp.models.audit.pojo.vo.AuditLogRes;

import java.util.List;
import java.util.Map;

/**
 * MCP 审计日志业务接口。
 *
 * @author lzh
 */
public interface McpAuditLogService {

    /**
     * 查询审计日志列表。
     *
     * @return 审计日志列表
     */
    List<AuditLogRes> listAuditLogs();

    /**
     * 查询当前用户可见的审计日志列表。
     *
     * @param currentUserId 当前用户ID
     * @param superAdmin    是否超级管理员
     * @return 审计日志列表
     */
    List<AuditLogRes> listAuditLogs(Long currentUserId, boolean superAdmin);

    /**
     * 查询最近审计日志。
     *
     * @return 最近审计日志列表
     */
    List<AuditLogRes> listRecentAuditLogs();

    /**
     * 查询当前用户可见的最近审计日志。
     *
     * @param currentUserId 当前用户ID
     * @param superAdmin    是否超级管理员
     * @return 最近审计日志列表
     */
    List<AuditLogRes> listRecentAuditLogs(Long currentUserId, boolean superAdmin);

    /**
     * 记录工具调用审计。
     *
     * @param userId          用户ID
     * @param username        用户名
     * @param toolName        工具名
     * @param status          调用状态
     * @param durationMs      调用耗时
     * @param requestParams   请求参数
     * @param responseSummary 响应摘要
     * @param errorMessage    错误信息
     */
    void recordToolCall(Long userId, String username, String toolName, String status, Long durationMs,
                        Map<String, Object> requestParams, String responseSummary, String errorMessage);

    /**
     * 记录 MCP 能力调用审计。
     *
     * @param userId          用户ID
     * @param username        用户名
     * @param capabilityType  能力类型
     * @param capabilityName  能力名称
     * @param capabilityAction 能力动作
     * @param status          调用状态
     * @param durationMs      调用耗时
     * @param requestParams   请求参数
     * @param responseSummary 响应摘要
     * @param errorMessage    错误信息
     */
    void recordCapabilityCall(Long userId, String username, String capabilityType, String capabilityName,
                              String capabilityAction, String status, Long durationMs,
                              Map<String, Object> requestParams, String responseSummary, String errorMessage);

    /**
     * 统计今日调用数量。
     *
     * @return 今日调用数量
     */
    Integer countTodayCalls();

    /**
     * 统计当前用户可见的今日调用数量。
     *
     * @param currentUserId 当前用户ID
     * @param superAdmin    是否超级管理员
     * @return 今日调用数量
     */
    Integer countTodayCalls(Long currentUserId, boolean superAdmin);
}
