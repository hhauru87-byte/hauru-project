package com.lzh.mcp.models.mcp.mapper;

import com.lzh.mcp.models.mcp.pojo.entity.McpDynamicToolEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 动态工具 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpDynamicToolMapper {

    /**
     * 查询动态工具基础字段列表。
     *
     * @return 动态工具基础字段列表
     */
    @Select("select id, tool_name, tool_description, input_schema, creator_id, is_enabled, create_time, update_time from mcp_dynamic_tool order by id desc")
    List<McpDynamicToolEntity> selectBasicAll();

    /**
     * 查询已启用动态工具基础字段列表。
     *
     * @return 已启用动态工具基础字段列表
     */
    @Select("select id, tool_name, tool_description, input_schema, creator_id, is_enabled, create_time, update_time from mcp_dynamic_tool where is_enabled = 1 order by id desc")
    List<McpDynamicToolEntity> selectBasicEnabledList();

    /**
     * 根据工具名查询已启用动态工具基础字段。
     *
     * @param toolName 工具名
     * @return 动态工具基础字段实体
     */
    @Select("select id, tool_name, tool_description, input_schema, creator_id, is_enabled, create_time, update_time from mcp_dynamic_tool where tool_name = #{toolName} and is_enabled = 1")
    McpDynamicToolEntity selectBasicEnabledByToolName(@Param("toolName") String toolName);

    /**
     * 查询全部动态工具。
     *
     * @return 动态工具列表
     */
    @Select("select id, tool_name, tool_description, input_schema, groovy_script, linked_request_keys, linked_data_source_ids, creator_id, is_enabled, publish_status, create_time, update_time from mcp_dynamic_tool order by id desc")
    List<McpDynamicToolEntity> selectAll();

    /**
     * 查询当前用户创作空间可见的动态工具。
     *
     * @param creatorId 创建者用户 ID
     * @return 动态工具列表
     */
    @Select("select id, tool_name, tool_description, input_schema, groovy_script, linked_request_keys, linked_data_source_ids, creator_id, is_enabled, publish_status, create_time, update_time from mcp_dynamic_tool where creator_id = #{creatorId} order by id desc")
    List<McpDynamicToolEntity> selectStudioList(@Param("creatorId") Long creatorId);

    /**
     * 查询已启用的动态工具。
     *
     * @return 已启用动态工具列表
     */
    @Select("select id, tool_name, tool_description, input_schema, groovy_script, linked_request_keys, linked_data_source_ids, creator_id, is_enabled, publish_status, create_time, update_time from mcp_dynamic_tool where is_enabled = 1 and publish_status <> 0 order by id desc")
    List<McpDynamicToolEntity> selectEnabledList();

    /**
     * 查询公开动态工具。
     *
     * @return 公开动态工具列表
     */
    @Select("select id, tool_name, tool_description, input_schema, groovy_script, linked_request_keys, linked_data_source_ids, creator_id, is_enabled, publish_status, create_time, update_time from mcp_dynamic_tool where is_enabled = 1 and publish_status = 2 order by id desc")
    List<McpDynamicToolEntity> selectPublicList();

    /**
     * 根据工具名查询已启用动态工具。
     *
     * @param toolName 工具名
     * @return 动态工具实体
     */
    @Select("select id, tool_name, tool_description, input_schema, groovy_script, linked_request_keys, linked_data_source_ids, creator_id, is_enabled, publish_status, create_time, update_time from mcp_dynamic_tool where tool_name = #{toolName} and is_enabled = 1 and publish_status <> 0")
    McpDynamicToolEntity selectEnabledByToolName(@Param("toolName") String toolName);

    /**
     * 根据 ID 查询动态工具。
     *
     * @param id 动态工具 ID
     * @return 动态工具实体
     */
    @Select("select id, tool_name, tool_description, input_schema, groovy_script, linked_request_keys, linked_data_source_ids, creator_id, is_enabled, publish_status, create_time, update_time from mcp_dynamic_tool where id = #{id}")
    McpDynamicToolEntity selectById(@Param("id") Long id);

    /**
     * 根据工具名查询动态工具。
     *
     * @param toolName 工具名
     * @return 动态工具实体
     */
    @Select("select id, tool_name, tool_description, input_schema, groovy_script, linked_request_keys, linked_data_source_ids, creator_id, is_enabled, publish_status, create_time, update_time from mcp_dynamic_tool where tool_name = #{toolName}")
    McpDynamicToolEntity selectByToolName(@Param("toolName") String toolName);

    /**
     * 统计动态工具创作所需字段数量。
     *
     * @return 已存在的创作字段数量
     */
    @Select("select count(1) from information_schema.columns where table_schema = database() and table_name = 'mcp_dynamic_tool' and column_name in ('groovy_script', 'linked_request_keys', 'linked_data_source_ids', 'publish_status', 'creator_id')")
    Integer countStudioColumns();

    /**
     * 新增动态工具。
     *
     * @param entity 动态工具实体
     * @return 影响行数
     */
    @Insert("insert into mcp_dynamic_tool (tool_name, tool_description, input_schema, groovy_script, linked_request_keys, linked_data_source_ids, creator_id, is_enabled, publish_status) values (#{toolName}, #{toolDescription}, #{inputSchema}, #{groovyScript}, #{linkedRequestKeys}, #{linkedDataSourceIds}, #{creatorId}, #{isEnabled}, #{publishStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(McpDynamicToolEntity entity);

    /**
     * 修改动态工具。
     *
     * @param entity 动态工具实体
     * @return 影响行数
     */
    @Update("update mcp_dynamic_tool set tool_name = #{toolName}, tool_description = #{toolDescription}, input_schema = #{inputSchema}, groovy_script = #{groovyScript}, linked_request_keys = #{linkedRequestKeys}, linked_data_source_ids = #{linkedDataSourceIds}, creator_id = #{creatorId}, is_enabled = #{isEnabled}, publish_status = #{publishStatus} where id = #{id}")
    int update(McpDynamicToolEntity entity);

    /**
     * 修改动态工具发布状态。
     *
     * @param id            动态工具 ID
     * @param enabled       是否启用
     * @param publishStatus 发布状态
     * @return 影响行数
     */
    @Update("update mcp_dynamic_tool set is_enabled = #{enabled}, publish_status = #{publishStatus} where id = #{id}")
    int updatePublishStatus(@Param("id") Long id, @Param("enabled") Integer enabled, @Param("publishStatus") Integer publishStatus);

    /**
     * 统计已启用动态工具数量。
     *
     * @return 已启用动态工具数量
     */
    @Select("select count(1) from mcp_dynamic_tool where is_enabled = 1")
    Integer countEnabled();

    /**
     * 统计指定用户已启用动态工具数量。
     *
     * @param creatorId 创建者用户 ID
     * @return 已启用动态工具数量
     */
    @Select("select count(1) from mcp_dynamic_tool where creator_id = #{creatorId} and is_enabled = 1")
    Integer countEnabledByCreatorId(@Param("creatorId") Long creatorId);

    /**
     * 根据 ID 删除动态工具。
     *
     * @param id 动态工具 ID
     * @return 影响行数
     */
    @Delete("delete from mcp_dynamic_tool where id = #{id}")
    int deleteById(@Param("id") Long id);
}
