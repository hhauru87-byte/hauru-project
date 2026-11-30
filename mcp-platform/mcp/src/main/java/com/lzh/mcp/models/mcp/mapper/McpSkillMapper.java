package com.lzh.mcp.models.mcp.mapper;

import com.lzh.mcp.models.mcp.pojo.entity.McpSkillEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * MCP Skill Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpSkillMapper {

    /**
     * 查询全部 Skill。
     *
     * @return Skill 列表
     */
    @Select("select id, skill_code, name, description, category, object_key, file_name, file_size, creator_id, is_enabled, publish_status, create_time, update_time from mcp_skill order by id desc")
    List<McpSkillEntity> selectAll();

    /**
     * 查询当前用户创作空间可见的 Skill。
     *
     * @param creatorId 创建者用户 ID
     * @return Skill 列表
     */
    @Select("select id, skill_code, name, description, category, object_key, file_name, file_size, creator_id, is_enabled, publish_status, create_time, update_time from mcp_skill where creator_id = #{creatorId} order by id desc")
    List<McpSkillEntity> selectStudioList(@Param("creatorId") Long creatorId);

    /**
     * 查询公开 Skill。
     *
     * @return Skill 列表
     */
    @Select("select id, skill_code, name, description, category, object_key, file_name, file_size, creator_id, is_enabled, publish_status, create_time, update_time from mcp_skill where is_enabled = 1 and publish_status = 2 order by id desc")
    List<McpSkillEntity> selectPublicList();

    /**
     * 根据 ID 查询 Skill。
     *
     * @param id Skill ID
     * @return Skill 实体
     */
    @Select("select id, skill_code, name, description, category, object_key, file_name, file_size, creator_id, is_enabled, publish_status, create_time, update_time from mcp_skill where id = #{id}")
    McpSkillEntity selectById(@Param("id") Long id);

    /**
     * 根据 Skill 编码查询。
     *
     * @param skillCode Skill 编码
     * @return Skill 实体
     */
    @Select("select id, skill_code, name, description, category, object_key, file_name, file_size, creator_id, is_enabled, publish_status, create_time, update_time from mcp_skill where skill_code = #{skillCode}")
    McpSkillEntity selectBySkillCode(@Param("skillCode") String skillCode);

    /**
     * 根据 Skill 编码查询已发布 Skill。
     *
     * @param skillCode Skill 编码
     * @return Skill 实体
     */
    @Select("select id, skill_code, name, description, category, object_key, file_name, file_size, creator_id, is_enabled, publish_status, create_time, update_time from mcp_skill where skill_code = #{skillCode} and is_enabled = 1 and publish_status <> 0")
    McpSkillEntity selectEnabledBySkillCode(@Param("skillCode") String skillCode);

    /**
     * 新增 Skill。
     *
     * @param entity Skill 实体
     * @return 影响行数
     */
    @Insert("insert into mcp_skill(skill_code, name, description, category, object_key, file_name, file_size, creator_id, is_enabled, publish_status) values(#{skillCode}, #{name}, #{description}, #{category}, #{objectKey}, #{fileName}, #{fileSize}, #{creatorId}, #{isEnabled}, #{publishStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(McpSkillEntity entity);

    /**
     * 修改 Skill。
     *
     * @param entity Skill 实体
     * @return 影响行数
     */
    @Update("update mcp_skill set skill_code = #{skillCode}, name = #{name}, description = #{description}, category = #{category}, object_key = #{objectKey}, file_name = #{fileName}, file_size = #{fileSize}, creator_id = #{creatorId}, is_enabled = #{isEnabled}, publish_status = #{publishStatus} where id = #{id}")
    int update(McpSkillEntity entity);

    /**
     * 修改 Skill 发布状态。
     *
     * @param id            Skill ID
     * @param enabled       是否启用
     * @param publishStatus 发布状态
     * @return 影响行数
     */
    @Update("update mcp_skill set is_enabled = #{enabled}, publish_status = #{publishStatus} where id = #{id}")
    int updatePublishStatus(@Param("id") Long id, @Param("enabled") Integer enabled, @Param("publishStatus") Integer publishStatus);

    /**
     * 根据 ID 删除 Skill。
     *
     * @param id Skill ID
     * @return 影响行数
     */
    @Delete("delete from mcp_skill where id = #{id}")
    int deleteById(@Param("id") Long id);
}
