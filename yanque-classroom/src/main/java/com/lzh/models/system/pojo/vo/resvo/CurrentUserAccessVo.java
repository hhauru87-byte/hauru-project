package com.lzh.models.system.pojo.vo.resvo;

import java.util.Set;

/**
 * 当前登录用户的访问权限响应。
 *
 * @param superAdmin 当前用户是否拥有启用状态的超级管理员角色
 * @param permissionCodes 当前用户通过所有启用角色获得的启用权限编码
 */
public record CurrentUserAccessVo(boolean superAdmin, Set<String> permissionCodes) {
}
