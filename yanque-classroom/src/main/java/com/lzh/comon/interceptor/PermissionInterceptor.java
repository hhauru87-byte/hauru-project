package com.lzh.comon.interceptor;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.enums.Logical;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.util.UserContext;
import com.lzh.models.system.service.UserAccessService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.Set;

/**
 * Controller 权限拦截器。
 *
 * <p>Token 拦截器负责确认用户身份，请求签名拦截器负责确认请求可信，
 * 本拦截器最后根据 {@link RequirePermission} 判断用户是否允许执行目标接口。</p>
 */
@Component
public class PermissionInterceptor implements HandlerInterceptor {

    private final UserAccessService userAccessService;

    public PermissionInterceptor(UserAccessService userAccessService) {
        this.userAccessService = userAccessService;
    }

    /**
     * 在 Controller 执行前读取权限注解并完成鉴权。
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) {
        // 浏览器跨域预检请求没有业务权限含义，直接交给后续 CORS 处理。
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 静态资源等请求的 handler 不是 Controller 方法，不参与注解鉴权。
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        RequirePermission requirePermission = findPermissionAnnotation(handlerMethod);
        // 没有声明权限的接口只经过登录和签名校验，不做额外权限编码判断。
        if (requirePermission == null) {
            return true;
        }

        String[] requiredCodes = requirePermission.value();
        if (requiredCodes.length == 0) {
            throw BusinessException.of(CommonCode.FORBIDDEN, "接口未配置有效的权限编码");
        }

        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw BusinessException.of(CommonCode.TOKEN_INVALID);
        }

        // 启用状态的 SUPER_ADMIN 角色拥有全部接口权限。
        if (userAccessService.isSuperAdmin(userId)) {
            return true;
        }

        Set<String> userPermissionCodes = userAccessService.getPermissionCodes(userId);
        boolean granted = hasRequiredPermission(
                userPermissionCodes, requiredCodes, requirePermission.logical());
        if (!granted) {
            throw BusinessException.of(CommonCode.FORBIDDEN,
                    "权限不足，需要权限：" + String.join(",", requiredCodes));
        }
        return true;
    }

    /**
     * 方法注解优先；方法没有配置时再读取 Controller 类上的注解。
     */
    private RequirePermission findPermissionAnnotation(HandlerMethod handlerMethod) {
        RequirePermission methodAnnotation = AnnotatedElementUtils.findMergedAnnotation(
                handlerMethod.getMethod(), RequirePermission.class);
        if (methodAnnotation != null) {
            return methodAnnotation;
        }
        return AnnotatedElementUtils.findMergedAnnotation(
                handlerMethod.getBeanType(), RequirePermission.class);
    }

    /** 根据注解声明的 ALL 或 ANY 关系判断权限集合。 */
    private boolean hasRequiredPermission(Set<String> userPermissionCodes,
                                          String[] requiredCodes,
                                          Logical logical) {
        if (logical == Logical.ANY) {
            return Arrays.stream(requiredCodes).anyMatch(userPermissionCodes::contains);
        }
        return Arrays.stream(requiredCodes).allMatch(userPermissionCodes::contains);
    }
}
