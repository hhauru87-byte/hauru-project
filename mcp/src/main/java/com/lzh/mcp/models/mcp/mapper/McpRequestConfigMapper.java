package com.lzh.mcp.models.mcp.mapper;

import com.lzh.mcp.models.mcp.pojo.entity.McpRequestConfigEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * API 请求配置 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpRequestConfigMapper {

    /**
     * 查询全部 API 配置。
     *
     * @return API 配置列表
     */
    @Select("select id, request_id, config_key, name, type, method, url, headers, body_template, params_default, connect_timeout_ms, read_timeout_ms, service_name, method_name, args_schema, creator_id, is_enabled, rate_limit_per_minute, publish_status, description, category, create_time, update_time from mcp_request_config order by id desc")
    List<McpRequestConfigEntity> selectAll();

    /**
     * 查询当前用户创作的 API 配置。
     *
     * @param creatorId 创建者用户 ID
     * @return API 配置列表
     */
    @Select("select id, request_id, config_key, name, type, method, url, headers, body_template, params_default, connect_timeout_ms, read_timeout_ms, service_name, method_name, args_schema, creator_id, is_enabled, rate_limit_per_minute, publish_status, description, category, create_time, update_time from mcp_request_config where creator_id = #{creatorId} order by id desc")
    List<McpRequestConfigEntity> selectStudioList(@Param("creatorId") Long creatorId);

    /**
     * 查询已上线 API 配置。
     *
     * @return API 配置列表
     */
    @Select("select id, request_id, config_key, name, type, method, url, headers, body_template, params_default, connect_timeout_ms, read_timeout_ms, service_name, method_name, args_schema, creator_id, is_enabled, rate_limit_per_minute, publish_status, description, category, create_time, update_time from mcp_request_config where is_enabled = 1 and publish_status <> 0 order by id desc")
    List<McpRequestConfigEntity> selectPublishedList();

    /**
     * 查询公开 API 配置。
     *
     * @return API 配置列表
     */
    @Select("select id, request_id, config_key, name, type, method, url, headers, body_template, params_default, connect_timeout_ms, read_timeout_ms, service_name, method_name, args_schema, creator_id, is_enabled, rate_limit_per_minute, publish_status, description, category, create_time, update_time from mcp_request_config where is_enabled = 1 and publish_status = 2 order by id desc")
    List<McpRequestConfigEntity> selectPublicList();

    /**
     * 根据 ID 查询 API 配置。
     *
     * @param id API 配置 ID
     * @return API 配置实体
     */
    @Select("select id, request_id, config_key, name, type, method, url, headers, body_template, params_default, connect_timeout_ms, read_timeout_ms, service_name, method_name, args_schema, creator_id, is_enabled, rate_limit_per_minute, publish_status, description, category, create_time, update_time from mcp_request_config where id = #{id}")
    McpRequestConfigEntity selectById(@Param("id") Long id);

    /**
     * 根据配置 Key 查询 API 配置。
     *
     * @param configKey 配置 Key
     * @return API 配置实体
     */
    @Select("select id, request_id, config_key, name, type, method, url, headers, body_template, params_default, connect_timeout_ms, read_timeout_ms, service_name, method_name, args_schema, creator_id, is_enabled, rate_limit_per_minute, publish_status, description, category, create_time, update_time from mcp_request_config where config_key = #{configKey}")
    McpRequestConfigEntity selectByConfigKey(@Param("configKey") String configKey);

    /**
     * 根据接口 ID 查询 API 配置。
     *
     * @param requestId 接口 ID
     * @return API 配置实体
     */
    @Select("select id, request_id, config_key, name, type, method, url, headers, body_template, params_default, connect_timeout_ms, read_timeout_ms, service_name, method_name, args_schema, creator_id, is_enabled, rate_limit_per_minute, publish_status, description, category, create_time, update_time from mcp_request_config where request_id = #{requestId}")
    McpRequestConfigEntity selectByRequestId(@Param("requestId") String requestId);

    /**
     * 新增 API 配置。
     *
     * @param entity API 配置实体
     * @return 影响行数
     */
    @Insert("insert into mcp_request_config (request_id, config_key, name, type, method, url, headers, body_template, params_default, connect_timeout_ms, read_timeout_ms, service_name, method_name, args_schema, creator_id, is_enabled, rate_limit_per_minute, publish_status, description, category) values (#{requestId}, #{configKey}, #{name}, #{type}, #{method}, #{url}, #{headers}, #{bodyTemplate}, #{paramsDefault}, #{connectTimeoutMs}, #{readTimeoutMs}, #{serviceName}, #{methodName}, #{argsSchema}, #{creatorId}, #{isEnabled}, #{rateLimitPerMinute}, #{publishStatus}, #{description}, #{category})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(McpRequestConfigEntity entity);

    /**
     * 修改 API 配置。
     *
     * @param entity API 配置实体
     * @return 影响行数
     */
    @Update("update mcp_request_config set request_id = #{requestId}, config_key = #{configKey}, name = #{name}, type = #{type}, method = #{method}, url = #{url}, headers = #{headers}, body_template = #{bodyTemplate}, params_default = #{paramsDefault}, connect_timeout_ms = #{connectTimeoutMs}, read_timeout_ms = #{readTimeoutMs}, service_name = #{serviceName}, method_name = #{methodName}, args_schema = #{argsSchema}, creator_id = #{creatorId}, is_enabled = #{isEnabled}, rate_limit_per_minute = #{rateLimitPerMinute}, publish_status = #{publishStatus}, description = #{description}, category = #{category} where id = #{id}")
    int update(McpRequestConfigEntity entity);

    /**
     * 根据 ID 删除 API 配置。
     *
     * @param id API 配置 ID
     * @return 影响行数
     */
    @Delete("delete from mcp_request_config where id = #{id}")
    int deleteById(@Param("id") Long id);

    /**
     * 统计已启用 API 配置数量。
     *
     * @return 已启用 API 配置数量
     */
    @Select("select count(1) from mcp_request_config where is_enabled = 1 and publish_status <> 0")
    Integer countEnabled();

    /**
     * 统计指定用户已启用 API 配置数量。
     *
     * @param creatorId 创建者用户 ID
     * @return 已启用 API 配置数量
     */
    @Select("select count(1) from mcp_request_config where creator_id = #{creatorId} and is_enabled = 1 and publish_status <> 0")
    Integer countEnabledByCreatorId(@Param("creatorId") Long creatorId);
}
