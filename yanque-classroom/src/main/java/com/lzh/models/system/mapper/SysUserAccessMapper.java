package com.lzh.models.system.mapper;

import org.apache.ibatis.annotations.Param;
import java.util.List;

/** 当前用户角色和权限查询 Mapper。 */
public interface SysUserAccessMapper {

    /** 查询用户通过所有启用角色获得的启用权限编码，SQL 使用 distinct 去重。 */
    List<String> selectActivePermissionCodes(@Param("userId") Long userId);

    /** 统计用户是否拥有指定的启用角色，用于 SUPER_ADMIN 快速放行。 */
    long countActiveRoleByCode(@Param("userId") Long userId,
                               @Param("roleCode") String roleCode);

    /** 查询已经分配指定角色的用户 ID，用于角色变化后精准清理缓存。 */
    List<Long> selectUserIdsByRoleId(@Param("roleId") Long roleId);

    /** 查询通过任意角色获得指定权限的用户 ID，用于权限变化后精准清理缓存。 */
    List<Long> selectUserIdsByPermissionId(@Param("permissionId") Long permissionId);
}
