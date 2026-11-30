package com.lzh.mcp.models.rbac.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.models.rbac.pojo.dto.CodeListReq;
import com.lzh.mcp.models.rbac.pojo.dto.RoleSaveReq;
import com.lzh.mcp.models.rbac.pojo.vo.RolePromptRes;
import com.lzh.mcp.models.rbac.pojo.vo.RoleRes;
import com.lzh.mcp.models.rbac.pojo.vo.RoleResourceRes;
import com.lzh.mcp.models.rbac.pojo.vo.RoleToolRes;
import com.lzh.mcp.models.rbac.service.McpRoleService;
import org.springframework.beans.factory.annotation.Autowired;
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
 * 管理后台角色和权限接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/admin")
public class AdminRoleController {

    @Autowired
    private McpRoleService roleService;

    /**
     * 查询角色列表。
     *
     * @return 角色列表
     */
    @GetMapping("/roles")
    public ApiResponse<List<RoleRes>> listRoles() {
        return ApiResponse.success(roleService.listRoles());
    }

    /**
     * 创建角色。
     *
     * @param req 角色保存请求
     * @return 角色响应
     */
    @PostMapping("/roles")
    public ApiResponse<RoleRes> createRole(@RequestBody RoleSaveReq req) {
        return ApiResponse.success(roleService.createRole(req));
    }

    /**
     * 修改角色。
     *
     * @param id  前端传入的路径变量，这里实际承载 roleCode
     * @param req 角色保存请求
     * @return 角色响应
     */
    @PutMapping("/roles/{id}")
    public ApiResponse<RoleRes> updateRole(@PathVariable("id") String id, @RequestBody RoleSaveReq req) {
        return ApiResponse.success(roleService.updateRole(id, req));
    }

    /**
     * 删除角色。
     *
     * @param id 前端传入的路径变量，这里实际承载 roleCode
     * @return 操作结果
     */
    @DeleteMapping("/roles/{id}")
    public ApiResponse<Void> deleteRole(@PathVariable("id") String id) {
        roleService.deleteRole(id);
        return ApiResponse.success();
    }

    /**
     * 查询角色工具权限。
     *
     * @return 角色工具权限列表
     */
    @GetMapping("/role-tools")
    public ApiResponse<List<RoleToolRes>> listRoleTools() {
        return ApiResponse.success(roleService.listRoleTools());
    }

    /**
     * 查询角色 Prompt 权限。
     *
     * @return 角色 Prompt 权限列表
     */
    @GetMapping("/role-prompts")
    public ApiResponse<List<RolePromptRes>> listRolePrompts() {
        return ApiResponse.success(roleService.listRolePrompts());
    }

    /**
     * 查询角色 Resource 权限。
     *
     * @return 角色 Resource 权限列表
     */
    @GetMapping("/role-resources")
    public ApiResponse<List<RoleResourceRes>> listRoleResources() {
        return ApiResponse.success(roleService.listRoleResources());
    }

    /**
     * 替换角色工具权限。
     *
     * @param roleCode 角色编码
     * @param req      工具编码列表请求
     * @return 操作结果
     */
    @PutMapping("/roles/{roleCode}/tools")
    public ApiResponse<Void> replaceRoleTools(@PathVariable String roleCode, @RequestBody CodeListReq req) {
        roleService.replaceRoleTools(roleCode, req);
        return ApiResponse.success();
    }

    /**
     * 替换角色 Prompt 权限。
     *
     * @param roleCode 角色编码
     * @param req      Prompt 编码列表请求
     * @return 操作结果
     */
    @PutMapping("/roles/{roleCode}/prompts")
    public ApiResponse<Void> replaceRolePrompts(@PathVariable String roleCode, @RequestBody CodeListReq req) {
        roleService.replaceRolePrompts(roleCode, req);
        return ApiResponse.success();
    }

    /**
     * 替换角色 Resource 权限。
     *
     * @param roleCode 角色编码
     * @param req      Resource URI 列表请求
     * @return 操作结果
     */
    @PutMapping("/roles/{roleCode}/resources")
    public ApiResponse<Void> replaceRoleResources(@PathVariable String roleCode, @RequestBody CodeListReq req) {
        roleService.replaceRoleResources(roleCode, req);
        return ApiResponse.success();
    }
}
