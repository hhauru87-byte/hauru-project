package com.lzh.mcp.common.security;

import com.lzh.mcp.common.exception.BusinessException;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import com.lzh.mcp.models.rbac.mapper.McpUserRoleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 管理后台权限判断服务。
 *
 * @author lzh
 */
@Service
public class AdminAccessService {

    private static final String ADMIN_ROLE_CODE = "ADMIN";

    @Autowired
    private McpUserRoleMapper userRoleMapper;

    /**
     * 判断当前登录用户是否为超级管理员。
     *
     * @return 是否为超级管理员
     */
    public boolean isCurrentUserSuperAdmin() {
        Long currentUserId = AdminAuthThreadLocal.getCurrentUserId();
        return isSuperAdmin(currentUserId);
    }

    /**
     * 判断指定用户是否为超级管理员。
     *
     * @param userId 用户ID
     * @return 是否为超级管理员
     */
    public boolean isSuperAdmin(Long userId) {
        if (userId == null) {
            return false;
        }
        List<String> roleCodeList = userRoleMapper.selectRoleCodesByUserId(userId);
        if (roleCodeList == null || roleCodeList.isEmpty()) {
            return false;
        }
        for (String roleCode : roleCodeList) {
            if (ADMIN_ROLE_CODE.equals(roleCode)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 要求当前登录用户必须是超级管理员。
     */
    public void requireCurrentUserSuperAdmin() {
        if (!isCurrentUserSuperAdmin()) {
            BusinessException.of(403, "只有超级管理员可以操作该功能");
        }
    }

    /**
     * 获取当前登录用户的角色编码列表。
     *
     * @return 角色编码列表
     */
    public List<String> currentUserRoleCodes() {
        Long currentUserId = AdminAuthThreadLocal.getCurrentUserId();
        return userRoleMapper.selectRoleCodesByUserId(currentUserId);
    }
}
