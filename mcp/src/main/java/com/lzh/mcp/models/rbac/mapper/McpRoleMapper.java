package com.lzh.mcp.models.rbac.mapper;

import com.lzh.mcp.models.rbac.pojo.entity.McpRoleEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * MCP 角色 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpRoleMapper {

    /**
     * 查询全部角色。
     *
     * @return 角色列表
     */
    @Select("select id, role_code, role_name, description, is_enabled, create_time, update_time from mcp_role order by id desc")
    List<McpRoleEntity> selectAll();

    /**
     * 根据角色编码查询角色。
     *
     * @param roleCode 角色编码
     * @return 角色实体
     */
    @Select("select id, role_code, role_name, description, is_enabled, create_time, update_time from mcp_role where role_code = #{roleCode}")
    McpRoleEntity selectByRoleCode(@Param("roleCode") String roleCode);

    /**
     * 统计角色数量。
     *
     * @return 角色数量
     */
    @Select("select count(1) from mcp_role")
    Integer countAll();

    /**
     * 新增角色。
     *
     * @param entity 角色实体
     */
    @Insert("insert into mcp_role(role_code, role_name, description, is_enabled) values(#{roleCode}, #{roleName}, #{description}, #{isEnabled})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(McpRoleEntity entity);

    /**
     * 修改角色。
     *
     * @param entity 角色实体
     */
    @Update("update mcp_role set role_name=#{roleName}, description=#{description}, is_enabled=#{isEnabled} where role_code=#{roleCode}")
    void updateByRoleCode(McpRoleEntity entity);

    /**
     * 根据角色编码删除角色。
     *
     * @param roleCode 角色编码
     */
    @Delete("delete from mcp_role where role_code = #{roleCode}")
    void deleteByRoleCode(@Param("roleCode") String roleCode);
}
