package com.lzh.mcp.common.interceptors;

import com.lzh.mcp.common.security.AdminJwtTokenService;
import com.lzh.mcp.common.threadlocal.AdminAuthContext;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 管理后台登录拦截器。
 *
 * @author lzh
 */
@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    @Autowired
    private AdminJwtTokenService adminJwtTokenService;

    /**
     * Controller 执行前校验管理后台 JWT。
     *
     * @param request  当前请求
     * @param response 当前响应
     * @param handler  处理器对象
     * @return 是否放行
     * @throws Exception 拦截器异常
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 获取请求头 Authorization
        String authorization = request.getHeader("Authorization");
        String token = null;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            token = authorization.substring("Bearer ".length()).trim();
        }

        // context 里面就是从Token中解析出来的用户的ID和用户的名称
        AdminAuthContext context = adminJwtTokenService.parseToken(token);
        if (context == null || context.getUserId() == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            // 直接向页面输出错误的信息
            response.getWriter().write("{\"code\":401,\"message\":\"登录已过期，请重新登录\",\"data\":null}");
            // 终止当前的请求
            return false;
        }
        // 上下文 也就是当前的ThreadLocal对象
        AdminAuthThreadLocal.set(context);
        // 放行 继续向下执行
        return true;
    }

    /**
     * 请求结束后清理线程上下文。
     *
     * @param request  当前请求
     * @param response 当前响应
     * @param handler  处理器对象
     * @param ex       请求异常
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 因为线程是TOMCAT线程池中的线程 需要进行复用 不会进行销毁 所以要在使用结束后 把线程上的值给清理掉
        // 否则会出现用户数据的混乱 或者 内存泄露
        AdminAuthThreadLocal.clear();
    }
}
