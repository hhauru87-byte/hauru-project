package com.lzh.mcp.models.mcp.mapper;

import com.lzh.mcp.models.mcp.pojo.entity.McpResourceEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * Resource Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpResourceMapper {

    /**
     * 查询全部 Resource。
     *
     * @return Resource 列表
     */
    @Select("select id, resource_uri, name, description, mime_type, object_key, file_name, file_size, creator_id, content_text, is_enabled, publish_status, create_time, update_time from mcp_resource order by id desc")
    List<McpResourceEntity> selectAll();

    /**
     * 查询当前用户创作空间可见的 Resource。
     *
     * @param creatorId 创建者用户 ID
     * @return Resource 列表
     */
    @Select("select id, resource_uri, name, description, mime_type, object_key, file_name, file_size, creator_id, content_text, is_enabled, publish_status, create_time, update_time from mcp_resource where creator_id = #{creatorId} order by id desc")
    List<McpResourceEntity> selectStudioList(@Param("creatorId") Long creatorId);

    /**
     * 查询已发布 Resource。
     *
     * @return Resource 列表
     */
    @Select("select id, resource_uri, name, description, mime_type, object_key, file_name, file_size, creator_id, content_text, is_enabled, publish_status, create_time, update_time from mcp_resource where is_enabled = 1 and publish_status <> 0 order by id desc")
    List<McpResourceEntity> selectPublishedList();

    /**
     * 查询公开 Resource。
     *
     * @return Resource 列表
     */
    @Select("select id, resource_uri, name, description, mime_type, object_key, file_name, file_size, creator_id, content_text, is_enabled, publish_status, create_time, update_time from mcp_resource where is_enabled = 1 and publish_status = 2 order by id desc")
    List<McpResourceEntity> selectPublicList();

    /**
     * 根据 ID 查询 Resource。
     *
     * @param id Resource ID
     * @return Resource 实体
     */
    @Select("select id, resource_uri, name, description, mime_type, object_key, file_name, file_size, creator_id, content_text, is_enabled, publish_status, create_time, update_time from mcp_resource where id = #{id}")
    McpResourceEntity selectById(@Param("id") Long id);

    /**
     * 根据 Resource URI 查询。
     *
     * @param resourceUri Resource URI
     * @return Resource 实体
     */
    @Select("select id, resource_uri, name, description, mime_type, object_key, file_name, file_size, creator_id, content_text, is_enabled, publish_status, create_time, update_time from mcp_resource where resource_uri = #{resourceUri}")
    McpResourceEntity selectByResourceUri(@Param("resourceUri") String resourceUri);

    /**
     * 根据 Resource URI 查询已发布 Resource。
     *
     * @param resourceUri Resource URI
     * @return Resource 实体
     */
    @Select("select id, resource_uri, name, description, mime_type, object_key, file_name, file_size, creator_id, content_text, is_enabled, publish_status, create_time, update_time from mcp_resource where resource_uri = #{resourceUri} and is_enabled = 1 and publish_status <> 0")
    McpResourceEntity selectEnabledByResourceUri(@Param("resourceUri") String resourceUri);

    /**
     * 新增 Resource。
     *
     * @param entity Resource 实体
     * @return 影响行数
     */
    @Insert("insert into mcp_resource(resource_uri, name, description, mime_type, object_key, file_name, file_size, creator_id, content_text, is_enabled, publish_status) values(#{resourceUri}, #{name}, #{description}, #{mimeType}, #{objectKey}, #{fileName}, #{fileSize}, #{creatorId}, #{contentText}, #{isEnabled}, #{publishStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(McpResourceEntity entity);

    /**
     * 修改 Resource。
     *
     * @param entity Resource 实体
     * @return 影响行数
     */
    @Update("update mcp_resource set resource_uri = #{resourceUri}, name = #{name}, description = #{description}, mime_type = #{mimeType}, object_key = #{objectKey}, file_name = #{fileName}, file_size = #{fileSize}, creator_id = #{creatorId}, content_text = #{contentText}, is_enabled = #{isEnabled}, publish_status = #{publishStatus} where id = #{id}")
    int update(McpResourceEntity entity);

    /**
     * 启用或禁用 Resource。
     *
     * @param id        Resource ID
     * @param isEnabled 是否启用
     */
    @Update("update mcp_resource set is_enabled = #{isEnabled} where id = #{id}")
    void updateEnabled(@Param("id") Long id, @Param("isEnabled") Integer isEnabled);

    /**
     * 修改 Resource 发布状态。
     *
     * @param id            Resource ID
     * @param enabled       是否启用
     * @param publishStatus 发布状态
     * @return 影响行数
     */
    @Update("update mcp_resource set is_enabled = #{enabled}, publish_status = #{publishStatus} where id = #{id}")
    int updatePublishStatus(@Param("id") Long id, @Param("enabled") Integer enabled, @Param("publishStatus") Integer publishStatus);

    /**
     * 根据 ID 删除 Resource。
     *
     * @param id Resource ID
     * @return 影响行数
     */
    @Delete("delete from mcp_resource where id = #{id}")
    int deleteById(@Param("id") Long id);
}
