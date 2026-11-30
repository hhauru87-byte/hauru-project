package com.lzh.models.users.controller;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.users.pojo.vo.reqvo.LoginReq;
import com.lzh.models.users.pojo.vo.reqvo.SysUserCreateReq;
import com.lzh.models.users.pojo.vo.reqvo.SysUserQueryReq;
import com.lzh.models.users.pojo.vo.reqvo.SysUserUpdateReq;
import com.lzh.models.users.pojo.vo.reqvo.UserRoleAssignReq;
import com.lzh.models.users.pojo.vo.resvo.LoginRes;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import com.lzh.models.users.pojo.vo.resvo.SysUserVo;
import com.lzh.models.users.service.SysUserService;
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
 * 系统用户接口：负责接收登录请求以及用户的增、删、改、查请求。
 */
@RestController
@RequestMapping("/api/sysUser")
public class SysUserController {

    /** 用户业务服务，具体业务逻辑由 Service 层完成。 */
    private final SysUserService sysUserService;

    public SysUserController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    /**
     * 用户登录。
     *
     * @param req 前端提交的用户名和密码；@Valid 会触发参数校验
     * @return 登录成功后生成的 Token 和请求签名密钥
     */
    @PostMapping("/login")
    public ApiResponse<LoginRes> login(@Valid @RequestBody LoginReq req) {
        return ApiResponse.success(sysUserService.login(req));
    }

    /**
     * 分页查询用户。
     *
     * <p>请求示例：
     * {@code GET /api/sysUser?pageNum=1&pageSize=10&username=admin&status=ACTIVE}
     *
     * @param query 分页参数和可选查询条件
     * @return 当前页用户列表及总记录数
     */
    @GetMapping
    @RequirePermission(PermissionCodes.USER_LIST)
    public ApiResponse<PageResult<SysUserVo>> querySystemUserPage(@Valid SysUserQueryReq query) {
        return ApiResponse.success(sysUserService.querySystemUserPage(query));
    }

    /**
     * 根据用户 ID 查询详情。
     *
     * <p>同时保留旧路径 {@code /getByUid/{id}}，避免已有调用失效。
     *
     * @param id URL 路径中的用户 ID
     * @return 用户信息，密码字段会在业务层清空
     */
    @GetMapping({"/{id}", "/getByUid/{id}"})
    @RequirePermission(PermissionCodes.USER_DETAIL)
    public ApiResponse<SysUserVo> getByUid(@PathVariable("id") Long id) {
        return ApiResponse.success(sysUserService.getByUid(id));
    }

    /**
     * 新增用户。
     *
     * @param req 新用户资料
     * @return 新增成功后的用户 ID
     */
    @PostMapping
    @RequirePermission(PermissionCodes.USER_CREATE)
    public ApiResponse<Long> addSystemUser(@Valid @RequestBody SysUserCreateReq req) {
        return ApiResponse.success(sysUserService.addSystemUser(req));
    }

    /**
     * 修改指定用户。
     *
     * @param id 要修改的用户 ID
     * @param req 需要修改的字段；未传的字段保持原值
     * @return 无响应数据，code 为 200 表示成功
     */
    @PutMapping("/{id}")
    @RequirePermission(PermissionCodes.USER_UPDATE)
    public ApiResponse<Void> modifySystemUser(@PathVariable("id") Long id,
                                    @Valid @RequestBody SysUserUpdateReq req) {
        sysUserService.modifySystemUser(id, req);
        return ApiResponse.success();
    }

    /**
     * 查询用户当前拥有的角色 ID。
     *
     * @param id 用户 ID
     * @return 已分配的角色 ID 集合
     */
    @GetMapping("/{id}/roles")
    @RequirePermission(PermissionCodes.USER_ASSIGN_ROLE)
    public ApiResponse<List<Long>> getUserRoles(@PathVariable("id") Long id) {
        return ApiResponse.success(sysUserService.getUserRoleIds(id));
    }

    /**
     * 使用完整角色集合替换用户原有角色；传空数组表示清空授权。
     *
     * @param id 用户 ID
     * @param req 需要保存的角色 ID 集合
     */
    @PutMapping("/{id}/roles")
    @RequirePermission(PermissionCodes.USER_ASSIGN_ROLE)
    public ApiResponse<Void> assignUserRoles(@PathVariable("id") Long id,
                                             @Valid @RequestBody UserRoleAssignReq req) {
        sysUserService.assignUserRoles(id, req.getRoleIds());
        return ApiResponse.success();
    }

    /**
     * 删除指定用户，并清理该用户保存在 Redis 中的登录状态。
     *
     * @param id 要删除的用户 ID
     * @return 无响应数据，code 为 200 表示成功
     */
    @DeleteMapping("/{id}")
    @RequirePermission(PermissionCodes.USER_DELETE)
    public ApiResponse<Void> removeSystemUser(@PathVariable("id") Long id) {
        sysUserService.removeSystemUser(id);
        return ApiResponse.success();
    }
}
