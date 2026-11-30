package com.lzh.models.system.service;

import com.lzh.models.system.pojo.vo.reqvo.SysPermissionCreateReq;
import com.lzh.models.system.pojo.vo.reqvo.SysPermissionQueryReq;
import com.lzh.models.system.pojo.vo.reqvo.SysPermissionUpdateReq;
import com.lzh.models.system.pojo.vo.resvo.SysPermissionVo;
import com.lzh.models.users.pojo.vo.resvo.PageResult;

/**
 * 系统权限业务接口。
 */
public interface SysPermissionService {

    /** 分页查询权限。 */
    PageResult<SysPermissionVo> queryPermissions(SysPermissionQueryReq query);

    /** 查询指定权限详情。 */
    SysPermissionVo getPermission(Long id);

    /** 新增权限并返回权限 ID。 */
    Long createPermission(SysPermissionCreateReq req);

    /** 修改指定权限。 */
    void updatePermission(Long id, SysPermissionUpdateReq req);

    /** 删除没有子节点且没有被角色引用的权限。 */
    void deletePermission(Long id);
}
