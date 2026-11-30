package com.lzh.mcp.models.audit.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.mcp.models.audit.mapper.McpAuditLogMapper;
import com.lzh.mcp.models.audit.pojo.entity.McpAuditLogEntity;
import com.lzh.mcp.models.audit.pojo.vo.AuditLogRes;
import com.lzh.mcp.models.audit.service.McpAuditLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * MCP 审计日志业务实现类。
 *
 * @author lzh
 */
@Service
public class McpAuditLogServiceImpl implements McpAuditLogService {

    private static final ZoneId CHINA_ZONE = ZoneId.of("Asia/Shanghai");

    @Autowired
    private McpAuditLogMapper auditLogMapper;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 查询审计日志列表。
     *
     * @return 审计日志列表
     */
    @Override
    public List<AuditLogRes> listAuditLogs() {
        List<McpAuditLogEntity> entityList = auditLogMapper.selectAll();
        return convertToResList(entityList);
    }

    /**
     * 查询当前用户可见的审计日志列表。
     *
     * @param currentUserId 当前用户ID
     * @param superAdmin    是否超级管理员
     * @return 审计日志列表
     */
    @Override
    public List<AuditLogRes> listAuditLogs(Long currentUserId, boolean superAdmin) {
        if (superAdmin) {
            return listAuditLogs();
        }
        List<McpAuditLogEntity> entityList = auditLogMapper.selectByUserId(currentUserId);
        return convertToResList(entityList);
    }

    /**
     * 查询最近审计日志。
     *
     * @return 最近审计日志列表
     */
    @Override
    public List<AuditLogRes> listRecentAuditLogs() {
        List<McpAuditLogEntity> entityList = auditLogMapper.selectRecent();
        return convertToResList(entityList);
    }

    /**
     * 查询当前用户可见的最近审计日志。
     *
     * @param currentUserId 当前用户ID
     * @param superAdmin    是否超级管理员
     * @return 最近审计日志列表
     */
    @Override
    public List<AuditLogRes> listRecentAuditLogs(Long currentUserId, boolean superAdmin) {
        if (superAdmin) {
            return listRecentAuditLogs();
        }
        List<McpAuditLogEntity> entityList = auditLogMapper.selectRecentByUserId(currentUserId);
        return convertToResList(entityList);
    }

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
    @Override
    public void recordToolCall(Long userId, String username, String toolName, String status, Long durationMs,
                               Map<String, Object> requestParams, String responseSummary, String errorMessage) {
        recordCapabilityCall(userId, username, "TOOL", toolName, "CALL", status, durationMs,
                requestParams, responseSummary, errorMessage);
    }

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
    @Override
    public void recordCapabilityCall(Long userId, String username, String capabilityType, String capabilityName,
                                     String capabilityAction, String status, Long durationMs,
                                     Map<String, Object> requestParams, String responseSummary, String errorMessage) {
        // 1、把请求参数转换成 JSON 摘要。
        String requestJson = toJson(requestParams);

        // 2、组装审计实体。
        McpAuditLogEntity entity = new McpAuditLogEntity();
        entity.setUserId(userId);
        entity.setUserName(username);
        entity.setToolName("TOOL".equals(capabilityType) ? capabilityName : null);
        entity.setCapabilityType(capabilityType);
        entity.setCapabilityName(capabilityName);
        entity.setCapabilityAction(capabilityAction);
        entity.setRequestParams(limitLength(requestJson, 2000));
        entity.setResponseSummary(limitLength(responseSummary, 4000));
        entity.setStatus(status);
        entity.setDurationMs(durationMs);
        entity.setErrorMessage(limitLength(errorMessage, 1000));

        // 3、保存审计日志。
        auditLogMapper.insert(entity);
    }

    /**
     * 统计今日调用数量。
     *
     * @return 今日调用数量
     */
    @Override
    public Integer countTodayCalls() {
        Date startTime = Date.from(LocalDate.now(CHINA_ZONE).atStartOfDay(CHINA_ZONE).toInstant());
        Date endTime = Date.from(LocalDate.now(CHINA_ZONE).plusDays(1).atStartOfDay(CHINA_ZONE).toInstant());
        return auditLogMapper.countBetween(startTime, endTime);
    }

    /**
     * 统计当前用户可见的今日调用数量。
     *
     * @param currentUserId 当前用户ID
     * @param superAdmin    是否超级管理员
     * @return 今日调用数量
     */
    @Override
    public Integer countTodayCalls(Long currentUserId, boolean superAdmin) {
        if (superAdmin) {
            return countTodayCalls();
        }
        Date startTime = Date.from(LocalDate.now(CHINA_ZONE).atStartOfDay(CHINA_ZONE).toInstant());
        Date endTime = Date.from(LocalDate.now(CHINA_ZONE).plusDays(1).atStartOfDay(CHINA_ZONE).toInstant());
        return auditLogMapper.countBetweenByUserId(currentUserId, startTime, endTime);
    }

    /**
     * 把审计实体列表转换成响应列表。
     *
     * @param entityList 审计实体列表
     * @return 审计响应列表
     */
    private List<AuditLogRes> convertToResList(List<McpAuditLogEntity> entityList) {
        List<AuditLogRes> resList = new ArrayList<AuditLogRes>();
        for (McpAuditLogEntity entity : entityList) {
            AuditLogRes res = new AuditLogRes();
            res.setId(entity.getId());
            res.setCreateTime(entity.getCreateTime());
            res.setUserId(entity.getUserId());
            res.setUserName(entity.getUserName());
            res.setToolName(entity.getToolName());
            res.setCapabilityType(entity.getCapabilityType());
            res.setCapabilityName(entity.getCapabilityName());
            res.setCapabilityAction(entity.getCapabilityAction());
            res.setRequestParams(entity.getRequestParams());
            res.setResponseSummary(entity.getResponseSummary());
            res.setStatus(entity.getStatus());
            res.setDurationMs(entity.getDurationMs());
            res.setErrorMessage(entity.getErrorMessage());
            resList.add(res);
        }
        return resList;
    }

    /**
     * 把对象转换成 JSON 字符串。
     *
     * @param value 原始对象
     * @return JSON 字符串
     */
    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            return String.valueOf(value);
        }
    }

    /**
     * 限制字符串长度，避免审计日志字段过长。
     *
     * @param value  原始字符串
     * @param length 最大长度
     * @return 限制后的字符串
     */
    private String limitLength(String value, int length) {
        if (value == null) {
            return null;
        }
        if (value.length() <= length) {
            return value;
        }
        return value.substring(0, length);
    }
}
