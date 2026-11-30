package com.lzh.mcp.models.rbac.mapper;

import com.lzh.mcp.models.rbac.pojo.entity.McpRoleToolEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 角色工具权限 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpRoleToolMapper {

    /**
     * 查询全部角色工具权限。
     *
     * @return 角色工具权限列表
     */
    @Select("select id, role_code, tool_name, create_time from mcp_role_tool order by id desc")
    List<McpRoleToolEntity> selectAll();

    /**
     * 根据角色编码查询工具名。
     *
     * @param roleCodeList 角色编码列表
     * @return 工具名列表
     */
    @Select({"<script>",
            "select distinct tool_name from mcp_role_tool",
            "where role_code in",
            "<foreach collection='roleCodeList' item='roleCode' open='(' separator=',' close=')'>",
            "#{roleCode}",
            "</foreach>",
            "</script>"})
    List<String> selectToolNamesByRoleCodes(@Param("roleCodeList") List<String> roleCodeList);

    /**
     * 删除角色已有工具权限。
     *
     * @param roleCode 角色编码
     */
    @Delete("delete from mcp_role_tool where role_code = #{roleCode}")
    void deleteByRoleCode(@Param("roleCode") String roleCode);

    /**
     * 删除指定工具的角色权限关系。
     *
     * @param toolName 工具名
     */
    @Delete("delete from mcp_role_tool where tool_name = #{toolName}")
    void deleteByToolName(@Param("toolName") String toolName);

    /**
     * 新增角色工具权限。
     *
     * @param roleCode 角色编码
     * @param toolName 工具名
     */
    @Insert("insert into mcp_role_tool(role_code, tool_name) values(#{roleCode}, #{toolName})")
    void insert(@Param("roleCode") String roleCode, @Param("toolName") String toolName);
}
