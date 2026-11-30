package com.lzh.models.system.service;

import com.lzh.models.system.pojo.vo.reqvo.SysRoleCreateReq;
import com.lzh.models.system.pojo.vo.reqvo.SysRoleQueryReq;
import com.lzh.models.system.pojo.vo.reqvo.SysRoleUpdateReq;
import com.lzh.models.system.pojo.vo.resvo.SysRoleVo;
import com.lzh.models.users.pojo.vo.resvo.PageResult;

import java.util.List;

/**
 * 系统角色业务接口。
 */
public interface SysRoleService {

    /** 分页查询角色。 */
    PageResult<SysRoleVo> queryRoles(SysRoleQueryReq query);

    /** 查询指定角色详情。 */
    SysRoleVo getRole(Long id);

    /** 新增角色并返回角色 ID。 */
    Long createRole(SysRoleCreateReq req);

    /** 修改指定角色。 */
    void updateRole(Long id, SysRoleUpdateReq req);

    /** 删除未被用户和权限关系引用的角色。 */
    void deleteRole(Long id);

    /** 查询角色当前拥有的权限 ID。 */
    List<Long> getRolePermissionIds(Long id);

    /** 使用完整权限集合替换角色原有权限。 */
    void assignRolePermissions(Long id, List<Long> permissionIds);
}
