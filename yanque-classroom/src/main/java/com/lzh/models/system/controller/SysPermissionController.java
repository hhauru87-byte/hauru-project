package com.lzh.models.system.controller;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.system.pojo.vo.reqvo.SysPermissionCreateReq;
import com.lzh.models.system.pojo.vo.reqvo.SysPermissionQueryReq;
import com.lzh.models.system.pojo.vo.reqvo.SysPermissionUpdateReq;
import com.lzh.models.system.pojo.vo.resvo.SysPermissionVo;
import com.lzh.models.system.service.SysPermissionService;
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

/**
 * 系统权限 RESTful 接口。
 *
 * <p>完整访问前缀为 {@code /yq-admin/api/permissions}。</p>
 */
@RestController
@RequestMapping("/api/permissions")
public class SysPermissionController {

    private final SysPermissionService sysPermissionService;

    public SysPermissionController(SysPermissionService sysPermissionService) {
        this.sysPermissionService = sysPermissionService;
    }

    /** 分页查询权限：GET /api/permissions。 */
    @GetMapping
    @RequirePermission(PermissionCodes.PERMISSION_LIST)
    public ApiResponse<PageResult<SysPermissionVo>> queryPermissions(
            @Valid SysPermissionQueryReq query) {
        return ApiResponse.success(sysPermissionService.queryPermissions(query));
    }

    /** 查询权限详情：GET /api/permissions/{id}。 */
    @GetMapping("/{id}")
    @RequirePermission(PermissionCodes.PERMISSION_DETAIL)
    public ApiResponse<SysPermissionVo> getPermission(@PathVariable("id") Long id) {
        return ApiResponse.success(sysPermissionService.getPermission(id));
    }

    /** 新增权限：POST /api/permissions。 */
    @PostMapping
    @RequirePermission(PermissionCodes.PERMISSION_CREATE)
    public ApiResponse<Long> createPermission(@Valid @RequestBody SysPermissionCreateReq req) {
        return ApiResponse.success(sysPermissionService.createPermission(req));
    }

    /** 修改权限：PUT /api/permissions/{id}。 */
    @PutMapping("/{id}")
    @RequirePermission(PermissionCodes.PERMISSION_UPDATE)
    public ApiResponse<Void> updatePermission(@PathVariable("id") Long id,
                                              @Valid @RequestBody SysPermissionUpdateReq req) {
        sysPermissionService.updatePermission(id, req);
        return ApiResponse.success();
    }

    /** 删除权限：DELETE /api/permissions/{id}。 */
    @DeleteMapping("/{id}")
    @RequirePermission(PermissionCodes.PERMISSION_DELETE)
    public ApiResponse<Void> deletePermission(@PathVariable("id") Long id) {
        sysPermissionService.deletePermission(id);
        return ApiResponse.success();
    }
}
