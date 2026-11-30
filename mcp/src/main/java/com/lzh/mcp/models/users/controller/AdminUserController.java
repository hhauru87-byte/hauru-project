package com.lzh.mcp.models.users.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.models.rbac.pojo.dto.CodeListReq;
import com.lzh.mcp.models.rbac.pojo.vo.UserRoleRes;
import com.lzh.mcp.models.rbac.service.McpRoleService;
import com.lzh.mcp.models.users.pojo.dto.UserSaveReq;
import com.lzh.mcp.models.users.pojo.vo.UserRes;
import com.lzh.mcp.models.users.service.McpUserService;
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
 * 管理后台用户管理接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    @Autowired
    private McpUserService userService;

    @Autowired
    private McpRoleService roleService;

    /**
     * 查询用户列表。
     *
     * @return 用户列表
     */
    @GetMapping
    public ApiResponse<List<UserRes>> listUsers() {
        return ApiResponse.success(userService.listUsers());
    }

    /**
     * 新增用户。
     *
     * @param req 用户保存请求
     * @return 用户响应
     */
    @PostMapping
    public ApiResponse<UserRes> createUser(@RequestBody UserSaveReq req) {
        return ApiResponse.success(userService.createUser(req));
    }

    /**
     * 修改用户。
     *
     * @param id  用户ID
     * @param req 用户保存请求
     * @return 用户响应
     */
    @PutMapping("/{id}")
    public ApiResponse<UserRes> updateUser(@PathVariable Long id, @RequestBody UserSaveReq req) {
        return ApiResponse.success(userService.updateUser(id, req));
    }

    /**
     * 删除用户。
     *
     * @param id 用户ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ApiResponse.success();
    }

    /**
     * 查询全部用户角色关系。
     *
     * @return 用户角色关系列表
     */
    @GetMapping("/role-relations")
    public ApiResponse<List<UserRoleRes>> listUserRoleRelations() {
        return ApiResponse.success(roleService.listUserRoleRelations());
    }

    /**
     * 给用户重新分配角色。
     *
     * @param userId 用户ID
     * @param req    角色编码列表请求
     * @return 操作结果
     */
    @PutMapping("/{userId}/roles")
    public ApiResponse<Void> replaceUserRoles(@PathVariable Long userId, @RequestBody CodeListReq req) {
        userService.replaceUserRoles(userId, req);
        return ApiResponse.success();
    }
}
