package com.lzh.mcp.models.rbac.mapper;

import com.lzh.mcp.models.rbac.pojo.entity.McpRoleResourceEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 角色 Resource 权限 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpRoleResourceMapper {

    /**
     * 查询全部角色 Resource 权限。
     *
     * @return 角色 Resource 权限列表
     */
    @Select("select id, role_code, resource_uri, create_time from mcp_role_resource order by id desc")
    List<McpRoleResourceEntity> selectAll();

    /**
     * 根据角色编码查询 Resource URI。
     *
     * @param roleCodeList 角色编码列表
     * @return Resource URI 列表
     */
    @Select({"<script>",
            "select distinct resource_uri from mcp_role_resource",
            "where role_code in",
            "<foreach collection='roleCodeList' item='roleCode' open='(' separator=',' close=')'>",
            "#{roleCode}",
            "</foreach>",
            "</script>"})
    List<String> selectResourceUrisByRoleCodes(@Param("roleCodeList") List<String> roleCodeList);

    /**
     * 删除角色已有 Resource 权限。
     *
     * @param roleCode 角色编码
     */
    @Delete("delete from mcp_role_resource where role_code = #{roleCode}")
    void deleteByRoleCode(@Param("roleCode") String roleCode);

    /**
     * 删除指定 Resource 的角色权限关系。
     *
     * @param resourceUri Resource URI
     */
    @Delete("delete from mcp_role_resource where resource_uri = #{resourceUri}")
    void deleteByResourceUri(@Param("resourceUri") String resourceUri);

    /**
     * 新增角色 Resource 权限。
     *
     * @param roleCode    角色编码
     * @param resourceUri Resource URI
     */
    @Insert("insert into mcp_role_resource(role_code, resource_uri) values(#{roleCode}, #{resourceUri})")
    void insert(@Param("roleCode") String roleCode, @Param("resourceUri") String resourceUri);
}
