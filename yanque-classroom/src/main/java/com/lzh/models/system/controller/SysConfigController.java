package com.lzh.models.system.controller;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.system.pojo.vo.reqvo.SysConfigCreateReq;
import com.lzh.models.system.pojo.vo.reqvo.SysConfigQueryReq;
import com.lzh.models.system.pojo.vo.reqvo.SysConfigUpdateReq;
import com.lzh.models.system.pojo.vo.resvo.SysConfigVo;
import com.lzh.models.system.service.SysConfigManageService;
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

/** 系统动态配置 RESTful 接口，完整前缀为 /yq-admin/api/configs。 */
@RestController
@RequestMapping("/api/configs")
public class SysConfigController {
    private final SysConfigManageService service;

    public SysConfigController(SysConfigManageService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(PermissionCodes.CONFIG_LIST)
    public ApiResponse<PageResult<SysConfigVo>> query(@Valid SysConfigQueryReq query) {
        return ApiResponse.success(service.query(query));
    }

    @GetMapping("/{id}")
    @RequirePermission(PermissionCodes.CONFIG_DETAIL)
    public ApiResponse<SysConfigVo> get(@PathVariable Long id) {
        return ApiResponse.success(service.get(id));
    }

    @PostMapping
    @RequirePermission(PermissionCodes.CONFIG_CREATE)
    public ApiResponse<Long> create(@Valid @RequestBody SysConfigCreateReq req) {
        return ApiResponse.success(service.create(req));
    }

    @PutMapping("/{id}")
    @RequirePermission(PermissionCodes.CONFIG_UPDATE)
    public ApiResponse<Void> update(@PathVariable Long id, @Valid @RequestBody SysConfigUpdateReq req) {
        service.update(id, req);
        return ApiResponse.success();
    }

    @DeleteMapping("/{id}")
    @RequirePermission(PermissionCodes.CONFIG_DELETE)
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.success();
    }
}
