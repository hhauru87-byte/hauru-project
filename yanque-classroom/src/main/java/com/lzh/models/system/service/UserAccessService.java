package com.lzh.models.system.service;

import java.util.Set;

/** 当前用户访问权限查询服务。 */
public interface UserAccessService {

    /** 判断当前用户是否为启用状态的超级管理员。 */
    boolean isSuperAdmin(Long userId);

    /** 查询当前用户通过所有启用角色获得的权限编码集合。 */
    Set<String> getPermissionCodes(Long userId);

    /** 删除单个用户的权限缓存；用户角色关系变化后调用。 */
    void evictUserAccessCache(Long userId);

    /** 删除拥有指定角色的全部用户权限缓存；角色资料或状态变化后调用。 */
    void evictRoleUsersAccessCache(Long roleId);

    /** 删除拥有指定权限的全部用户权限缓存；权限资料或状态变化后调用。 */
    void evictPermissionUsersAccessCache(Long permissionId);
}
