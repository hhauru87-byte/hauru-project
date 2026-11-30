package com.lzh.mcp.models.audit.mapper;

import com.lzh.mcp.models.audit.pojo.entity.McpAuditLogEntity;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Date;
import java.util.List;

/**
 * MCP 审计日志 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpAuditLogMapper {

    /**
     * 查询全部审计日志。
     *
     * @return 审计日志列表
     */
    @Select("select id, create_time, user_id, user_name, tool_name, capability_type, capability_name, capability_action, request_params, response_summary, status, duration_ms, error_message from mcp_audit_log order by id desc")
    List<McpAuditLogEntity> selectAll();

    /**
     * 查询指定用户审计日志。
     *
     * @param userId 用户ID
     * @return 审计日志列表
     */
    @Select("select id, create_time, user_id, user_name, tool_name, capability_type, capability_name, capability_action, request_params, response_summary, status, duration_ms, error_message from mcp_audit_log where user_id = #{userId} order by id desc")
    List<McpAuditLogEntity> selectByUserId(@Param("userId") Long userId);

    /**
     * 查询最近审计日志。
     *
     * @return 最近审计日志列表
     */
    @Select("select id, create_time, user_id, user_name, tool_name, capability_type, capability_name, capability_action, request_params, response_summary, status, duration_ms, error_message from mcp_audit_log order by id desc limit 10")
    List<McpAuditLogEntity> selectRecent();

    /**
     * 查询指定用户最近审计日志。
     *
     * @param userId 用户ID
     * @return 最近审计日志列表
     */
    @Select("select id, create_time, user_id, user_name, tool_name, capability_type, capability_name, capability_action, request_params, response_summary, status, duration_ms, error_message from mcp_audit_log where user_id = #{userId} order by id desc limit 10")
    List<McpAuditLogEntity> selectRecentByUserId(@Param("userId") Long userId);

    /**
     * 统计指定时间范围内的审计数量。
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 审计数量
     */
    @Select("select count(1) from mcp_audit_log where create_time >= #{startTime} and create_time < #{endTime}")
    Integer countBetween(@Param("startTime") Date startTime, @Param("endTime") Date endTime);

    /**
     * 统计指定用户在指定时间范围内的审计数量。
     *
     * @param userId    用户ID
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 审计数量
     */
    @Select("select count(1) from mcp_audit_log where user_id = #{userId} and create_time >= #{startTime} and create_time < #{endTime}")
    Integer countBetweenByUserId(@Param("userId") Long userId, @Param("startTime") Date startTime, @Param("endTime") Date endTime);

    /**
     * 新增审计日志。
     *
     * @param entity 审计日志实体
     */
    @Insert("insert into mcp_audit_log(user_id, user_name, tool_name, capability_type, capability_name, capability_action, request_params, response_summary, status, duration_ms, error_message) values(#{userId}, #{userName}, #{toolName}, #{capabilityType}, #{capabilityName}, #{capabilityAction}, #{requestParams}, #{responseSummary}, #{status}, #{durationMs}, #{errorMessage})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(McpAuditLogEntity entity);
}
