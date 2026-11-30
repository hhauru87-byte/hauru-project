package com.lzh.mcp.models.mcp.mapper;

import com.lzh.mcp.models.mcp.pojo.entity.McpUserResourceSelectionEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * Token Resource 选择 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpUserResourceSelectionMapper {

    /**
     * 查询全部 Token Resource 选择。
     *
     * @return Token Resource 选择列表
     */
    @Select("select id, token_id, resource_uri, is_enabled, create_time from mcp_user_resource_selection order by id desc")
    List<McpUserResourceSelectionEntity> selectAll();

    /**
     * 查询某个 Token 已启用的 Resource URI。
     *
     * @param tokenId Token ID
     * @return Resource URI 列表
     */
    @Select("select resource_uri from mcp_user_resource_selection where token_id = #{tokenId} and is_enabled = 1")
    List<String> selectEnabledResourceUrisByTokenId(@Param("tokenId") Long tokenId);

    /**
     * 删除某个 Token 的 Resource 选择。
     *
     * @param tokenId Token ID
     */
    @Delete("delete from mcp_user_resource_selection where token_id = #{tokenId}")
    void deleteByTokenId(@Param("tokenId") Long tokenId);

    /**
     * 删除指定 Resource 的 Token 选择关系。
     *
     * @param resourceUri Resource URI
     */
    @Delete("delete from mcp_user_resource_selection where resource_uri = #{resourceUri}")
    void deleteByResourceUri(@Param("resourceUri") String resourceUri);

    /**
     * 新增 Token Resource 选择。
     *
     * @param tokenId     Token ID
     * @param resourceUri Resource URI
     * @param isEnabled   是否启用
     */
    @Insert("insert into mcp_user_resource_selection(token_id, resource_uri, is_enabled) values(#{tokenId}, #{resourceUri}, #{isEnabled})")
    void insert(@Param("tokenId") Long tokenId, @Param("resourceUri") String resourceUri, @Param("isEnabled") Integer isEnabled);
}
