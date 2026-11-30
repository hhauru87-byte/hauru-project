package com.lzh.mcp.models.mcp.mapper;

import com.lzh.mcp.models.mcp.pojo.entity.McpPromptTemplateEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * Prompt 模板 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpPromptTemplateMapper {

    /**
     * 查询全部 Prompt 模板。
     *
     * @return Prompt 模板列表
     */
    @Select("select id, prompt_name, title, description, arguments_schema, template_content, linked_tool_names, creator_id, is_enabled, publish_status, create_time, update_time from mcp_prompt_template order by id desc")
    List<McpPromptTemplateEntity> selectAll();

    /**
     * 查询当前用户创作空间可见的 Prompt。
     *
     * @param creatorId 创建者用户 ID
     * @return Prompt 列表
     */
    @Select("select id, prompt_name, title, description, arguments_schema, template_content, linked_tool_names, creator_id, is_enabled, publish_status, create_time, update_time from mcp_prompt_template where creator_id = #{creatorId} order by id desc")
    List<McpPromptTemplateEntity> selectStudioList(@Param("creatorId") Long creatorId);

    /**
     * 查询已发布 Prompt。
     *
     * @return Prompt 列表
     */
    @Select("select id, prompt_name, title, description, arguments_schema, template_content, linked_tool_names, creator_id, is_enabled, publish_status, create_time, update_time from mcp_prompt_template where is_enabled = 1 and publish_status <> 0 order by id desc")
    List<McpPromptTemplateEntity> selectPublishedList();

    /**
     * 查询公开 Prompt。
     *
     * @return Prompt 列表
     */
    @Select("select id, prompt_name, title, description, arguments_schema, template_content, linked_tool_names, creator_id, is_enabled, publish_status, create_time, update_time from mcp_prompt_template where is_enabled = 1 and publish_status = 2 order by id desc")
    List<McpPromptTemplateEntity> selectPublicList();

    /**
     * 根据 ID 查询 Prompt。
     *
     * @param id Prompt ID
     * @return Prompt 实体
     */
    @Select("select id, prompt_name, title, description, arguments_schema, template_content, linked_tool_names, creator_id, is_enabled, publish_status, create_time, update_time from mcp_prompt_template where id = #{id}")
    McpPromptTemplateEntity selectById(@Param("id") Long id);

    /**
     * 根据 Prompt 名称查询。
     *
     * @param promptName Prompt 名称
     * @return Prompt 实体
     */
    @Select("select id, prompt_name, title, description, arguments_schema, template_content, linked_tool_names, creator_id, is_enabled, publish_status, create_time, update_time from mcp_prompt_template where prompt_name = #{promptName}")
    McpPromptTemplateEntity selectByPromptName(@Param("promptName") String promptName);

    /**
     * 根据 Prompt 名称查询已发布 Prompt。
     *
     * @param promptName Prompt 名称
     * @return Prompt 实体
     */
    @Select("select id, prompt_name, title, description, arguments_schema, template_content, linked_tool_names, creator_id, is_enabled, publish_status, create_time, update_time from mcp_prompt_template where prompt_name = #{promptName} and is_enabled = 1 and publish_status <> 0")
    McpPromptTemplateEntity selectEnabledByPromptName(@Param("promptName") String promptName);

    /**
     * 新增 Prompt。
     *
     * @param entity Prompt 实体
     * @return 影响行数
     */
    @Insert("insert into mcp_prompt_template(prompt_name, title, description, arguments_schema, template_content, linked_tool_names, creator_id, is_enabled, publish_status) values(#{promptName}, #{title}, #{description}, #{argumentsSchema}, #{templateContent}, #{linkedToolNames}, #{creatorId}, #{isEnabled}, #{publishStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(McpPromptTemplateEntity entity);

    /**
     * 修改 Prompt。
     *
     * @param entity Prompt 实体
     * @return 影响行数
     */
    @Update("update mcp_prompt_template set prompt_name = #{promptName}, title = #{title}, description = #{description}, arguments_schema = #{argumentsSchema}, template_content = #{templateContent}, linked_tool_names = #{linkedToolNames}, creator_id = #{creatorId}, is_enabled = #{isEnabled}, publish_status = #{publishStatus} where id = #{id}")
    int update(McpPromptTemplateEntity entity);

    /**
     * 修改 Prompt 发布状态。
     *
     * @param id            Prompt ID
     * @param enabled       是否启用
     * @param publishStatus 发布状态
     * @return 影响行数
     */
    @Update("update mcp_prompt_template set is_enabled = #{enabled}, publish_status = #{publishStatus} where id = #{id}")
    int updatePublishStatus(@Param("id") Long id, @Param("enabled") Integer enabled, @Param("publishStatus") Integer publishStatus);

    /**
     * 根据 ID 删除 Prompt。
     *
     * @param id Prompt ID
     * @return 影响行数
     */
    @Delete("delete from mcp_prompt_template where id = #{id}")
    int deleteById(@Param("id") Long id);
}
