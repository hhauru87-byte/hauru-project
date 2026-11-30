package com.lzh.models.system.controller;

import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.util.UserContext;
import com.lzh.models.system.pojo.vo.resvo.CurrentUserAccessVo;
import com.lzh.models.system.service.UserAccessService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.lzh.comon.apires.CommonCode.UNAUTHORIZED;

/**
 * 当前登录用户访问能力接口。
 *
 * <p>该接口不使用 {@code RequirePermission}，因为所有已登录用户都必须先读取自己的
 * 菜单权限；Token 与请求签名拦截器仍会正常校验请求。</p>
 */
@RestController
@RequestMapping("/api/access")
public class CurrentUserAccessController {

    private final UserAccessService userAccessService;

    public CurrentUserAccessController(UserAccessService userAccessService) {
        this.userAccessService = userAccessService;
    }

    /** 查询当前用户的超级管理员标记和完整权限编码集合。 */
    @GetMapping("/me")
    public ApiResponse<CurrentUserAccessVo> getCurrentUserAccess() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw BusinessException.of(UNAUTHORIZED);
        }
        return ApiResponse.success(new CurrentUserAccessVo(
                userAccessService.isSuperAdmin(userId),
                userAccessService.getPermissionCodes(userId)));
    }
}
