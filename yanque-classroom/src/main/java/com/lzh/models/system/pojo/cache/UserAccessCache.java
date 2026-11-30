package com.lzh.models.system.pojo.cache;

import java.util.HashSet;
import java.util.Set;

/**
 * Redis 中保存的用户访问权限快照。
 *
 * <p>把超级管理员标记和权限编码放在同一个缓存对象中，可以确保一次 MySQL 回源
 * 同时完成两项查询，避免权限拦截器分别访问数据库。</p>
 */
public class UserAccessCache {

    /** 当前用户是否拥有启用状态的 SUPER_ADMIN 角色。 */
    private boolean superAdmin;

    /** 当前用户通过启用角色获得的启用权限编码集合。 */
    private Set<String> permissionCodes = new HashSet<>();

    /** FastJSON2 反序列化需要无参构造方法。 */
    public UserAccessCache() {
    }

    public UserAccessCache(boolean superAdmin, Set<String> permissionCodes) {
        this.superAdmin = superAdmin;
        this.permissionCodes = permissionCodes == null ? new HashSet<>() : permissionCodes;
    }

    public boolean isSuperAdmin() {
        return superAdmin;
    }

    public void setSuperAdmin(boolean superAdmin) {
        this.superAdmin = superAdmin;
    }

    public Set<String> getPermissionCodes() {
        return permissionCodes;
    }

    public void setPermissionCodes(Set<String> permissionCodes) {
        this.permissionCodes = permissionCodes == null ? new HashSet<>() : permissionCodes;
    }
}
