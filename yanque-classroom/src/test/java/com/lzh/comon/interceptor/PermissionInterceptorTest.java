package com.lzh.comon.interceptor;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.comon.enums.Logical;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.util.UserContext;
import com.lzh.models.system.service.UserAccessService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import java.lang.reflect.Method;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 自定义权限注解和权限拦截器测试。
 */
@ExtendWith(MockitoExtension.class)
class PermissionInterceptorTest {

    private static final Long USER_ID = 7L;

    @Mock
    private UserAccessService userAccessService;

    private PermissionInterceptor permissionInterceptor;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        permissionInterceptor = new PermissionInterceptor(userAccessService);
        request = new MockHttpServletRequest("GET", "/api/test");
        response = new MockHttpServletResponse();
        UserContext.setUserId(USER_ID);
    }

    @AfterEach
    void clearUserContext() {
        UserContext.clear();
    }

    /** 用户拥有注解声明的权限时正常放行。 */
    @Test
    void shouldAllowUserWithRequiredPermission() throws Exception {
        when(userAccessService.isSuperAdmin(USER_ID)).thenReturn(false);
        when(userAccessService.getPermissionCodes(USER_ID))
                .thenReturn(Set.of(PermissionCodes.USER_DELETE));

        assertTrue(permissionInterceptor.preHandle(
                request, response, handlerMethod("deleteUser")));
    }

    /** 用户缺少注解声明的权限时返回 403 业务异常。 */
    @Test
    void shouldRejectUserWithoutRequiredPermission() throws Exception {
        when(userAccessService.isSuperAdmin(USER_ID)).thenReturn(false);
        when(userAccessService.getPermissionCodes(USER_ID))
                .thenReturn(Set.of(PermissionCodes.USER_LIST));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> permissionInterceptor.preHandle(
                        request, response, handlerMethod("deleteUser")));

        assertEquals(CommonCode.FORBIDDEN.getCode(), exception.getCode());
    }

    /** SUPER_ADMIN 无需逐项查询权限编码即可访问受保护接口。 */
    @Test
    void shouldAllowSuperAdminDirectly() throws Exception {
        when(userAccessService.isSuperAdmin(USER_ID)).thenReturn(true);

        assertTrue(permissionInterceptor.preHandle(
                request, response, handlerMethod("deleteUser")));
        verify(userAccessService, never()).getPermissionCodes(USER_ID);
    }

    /** ANY 模式下拥有任意一个权限即可放行。 */
    @Test
    void shouldSupportAnyPermissionLogicalMode() throws Exception {
        when(userAccessService.isSuperAdmin(USER_ID)).thenReturn(false);
        when(userAccessService.getPermissionCodes(USER_ID))
                .thenReturn(Set.of(PermissionCodes.USER_UPDATE));

        assertTrue(permissionInterceptor.preHandle(
                request, response, handlerMethod("createOrUpdateUser")));
    }

    /** 没有权限注解的方法只要求通过前面的登录和签名校验。 */
    @Test
    void shouldIgnoreMethodWithoutPermissionAnnotation() throws Exception {
        assertTrue(permissionInterceptor.preHandle(
                request, response, handlerMethod("authenticatedOnly")));
        verify(userAccessService, never()).isSuperAdmin(USER_ID);
    }

    /** 根据测试 Controller 方法名创建 Spring HandlerMethod。 */
    private HandlerMethod handlerMethod(String methodName) throws NoSuchMethodException {
        Method method = TestController.class.getDeclaredMethod(methodName);
        return new HandlerMethod(new TestController(), method);
    }

    /** 仅用于模拟真实 Controller 上的权限注解。 */
    private static class TestController {

        @RequirePermission(PermissionCodes.USER_DELETE)
        public void deleteUser() {
        }

        @RequirePermission(
                value = {PermissionCodes.USER_CREATE, PermissionCodes.USER_UPDATE},
                logical = Logical.ANY)
        public void createOrUpdateUser() {
        }

        public void authenticatedOnly() {
        }
    }
}
