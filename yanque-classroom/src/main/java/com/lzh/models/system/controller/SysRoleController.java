package com.lzh.models.system.controller;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.system.pojo.vo.reqvo.SysRoleCreateReq;
import com.lzh.models.system.pojo.vo.reqvo.SysRoleQueryReq;
import com.lzh.models.system.pojo.vo.reqvo.RolePermissionAssignReq;
import com.lzh.models.system.pojo.vo.reqvo.SysRoleUpdateReq;
import com.lzh.models.system.pojo.vo.resvo.SysRoleVo;
import com.lzh.models.system.service.SysRoleService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 系统角色 RESTful 接口。
 *
 * <p>完整访问前缀为 {@code /yq-admin/api/roles}。</p>
 */
@RestController
@RequestMapping("/api/roles")
public class SysRoleController {

    private final SysRoleService sysRoleService;

    public SysRoleController(SysRoleService sysRoleService) {
        this.sysRoleService = sysRoleService;
    }

    /** 分页查询角色：GET /api/roles。 */
    @GetMapping
    @RequirePermission(PermissionCodes.ROLE_LIST)
    public ApiResponse<PageResult<SysRoleVo>> queryRoles(@Valid SysRoleQueryReq query) {
        return ApiResponse.success(sysRoleService.queryRoles(query));
    }

    /** 查询角色详情：GET /api/roles/{id}。 */
    @GetMapping("/{id}")
    @RequirePermission(PermissionCodes.ROLE_DETAIL)
    public ApiResponse<SysRoleVo> getRole(@PathVariable("id") Long id) {
        return ApiResponse.success(sysRoleService.getRole(id));
    }

    /** 新增角色：POST /api/roles。 */
    @PostMapping
    @RequirePermission(PermissionCodes.ROLE_CREATE)
    public ApiResponse<Long> createRole(@Valid @RequestBody SysRoleCreateReq req) {
        return ApiResponse.success(sysRoleService.createRole(req));
    }

    /** 修改角色：PUT /api/roles/{id}。 */
    @PutMapping("/{id}")
    @RequirePermission(PermissionCodes.ROLE_UPDATE)
    public ApiResponse<Void> updateRole(@PathVariable("id") Long id,
                                        @Valid @RequestBody SysRoleUpdateReq req) {
        sysRoleService.updateRole(id, req);
        return ApiResponse.success();
    }

    /** 查询角色权限：GET /api/roles/{id}/permissions。 */
    @GetMapping("/{id}/permissions")
    @RequirePermission(PermissionCodes.ROLE_ASSIGN_PERMISSION)
    public ApiResponse<List<Long>> getRolePermissions(@PathVariable("id") Long id) {
        return ApiResponse.success(sysRoleService.getRolePermissionIds(id));
    }

    /** 保存角色权限：PUT /api/roles/{id}/permissions，空数组表示清空权限。 */
    @PutMapping("/{id}/permissions")
    @RequirePermission(PermissionCodes.ROLE_ASSIGN_PERMISSION)
    public ApiResponse<Void> assignRolePermissions(@PathVariable("id") Long id,
                                                   @Valid @RequestBody RolePermissionAssignReq req) {
        sysRoleService.assignRolePermissions(id, req.getPermissionIds());
        return ApiResponse.success();
    }

    /** 删除角色：DELETE /api/roles/{id}。 */
    @DeleteMapping("/{id}")
    @RequirePermission(PermissionCodes.ROLE_DELETE)
    public ApiResponse<Void> deleteRole(@PathVariable("id") Long id) {
        sysRoleService.deleteRole(id);
        return ApiResponse.success();
    }
}
