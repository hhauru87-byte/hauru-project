package com.lzh.mcp.common.config;

import com.lzh.mcp.common.interceptors.AdminAuthInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 管理后台 Web 配置类。
 *
 * @author lzh
 */
@Configuration
public class AdminWebConfig implements WebMvcConfigurer {

    @Autowired
    private AdminAuthInterceptor adminAuthInterceptor;

    /**
     * 注册管理后台登录拦截器。
     *
     * @param registry 拦截器注册对象
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminAuthInterceptor)
                .addPathPatterns("/api/admin/**") // 要连接的路径
                .addPathPatterns("/api/share/**") // 创作空间接口也使用后台登录态
                .excludePathPatterns("/api/admin/auth/login"); // 排除的拦截路径
    }
}
