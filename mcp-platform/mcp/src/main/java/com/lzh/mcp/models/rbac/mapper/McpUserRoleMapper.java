package com.lzh.mcp.models.rbac.mapper;

import com.lzh.mcp.models.rbac.pojo.entity.McpUserRoleEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户角色关联 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpUserRoleMapper {

    /**
     * 查询全部用户角色关系。
     *
     * @return 用户角色关系列表
     */
    @Select("select id, user_id, role_code, create_time from mcp_user_role order by id desc")
    List<McpUserRoleEntity> selectAll();

    /**
     * 根据用户ID查询角色编码。
     *
     * @param userId 用户ID
     * @return 角色编码列表
     */
    @Select("select role_code from mcp_user_role where user_id = #{userId}")
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);

    /**
     * 删除用户已有角色。
     *
     * @param userId 用户ID
     */
    @Delete("delete from mcp_user_role where user_id = #{userId}")
    void deleteByUserId(@Param("userId") Long userId);

    /**
     * 删除指定角色下的用户角色关系。
     *
     * @param roleCode 角色编码
     */
    @Delete("delete from mcp_user_role where role_code = #{roleCode}")
    void deleteByRoleCode(@Param("roleCode") String roleCode);

    /**
     * 新增用户角色关系。
     *
     * @param userId   用户ID
     * @param roleCode 角色编码
     */
    @Insert("insert into mcp_user_role(user_id, role_code) values(#{userId}, #{roleCode})")
    void insert(@Param("userId") Long userId, @Param("roleCode") String roleCode);
}
