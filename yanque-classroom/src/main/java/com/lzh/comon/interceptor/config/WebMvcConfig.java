package com.lzh.comon.interceptor.config;

import com.lzh.comon.constants.JwtConstants;
import com.lzh.comon.interceptor.PermissionInterceptor;
import com.lzh.comon.interceptor.RequestSignInterceptor;
import com.lzh.comon.interceptor.TokenInterceptor;
import com.lzh.models.order.PendingPaymentAuth;
import com.lzh.models.student.StudentAuthConstants;
import com.lzh.models.student.StudentRequestSignInterceptor;
import com.lzh.models.student.StudentTokenInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Spring MVC 配置：管理员、正式学生和待支付访客使用三条互不混用的认证链。 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {
    /** 精确放行这些内部接口；接口自身仍强制校验 X-Internal-Token。 */
    private static final String AI_SCHEDULE_TOOL_PATH = "/internal/ai/tools/student-day-schedule";
    private static final String TEXT_TO_SQL_EXECUTE_PATH = "/internal/ai/text-to-sql/execute";
    private final TokenInterceptor tokenInterceptor;
    private final RequestSignInterceptor requestSignInterceptor;
    private final PermissionInterceptor permissionInterceptor;
    private final StudentTokenInterceptor studentTokenInterceptor;
    private final StudentRequestSignInterceptor studentRequestSignInterceptor;
    private final PendingPaymentAuth pendingPaymentAuth;

    public WebMvcConfig(TokenInterceptor tokenInterceptor, RequestSignInterceptor requestSignInterceptor,
                        PermissionInterceptor permissionInterceptor, StudentTokenInterceptor studentTokenInterceptor,
                        StudentRequestSignInterceptor studentRequestSignInterceptor, PendingPaymentAuth pendingPaymentAuth) {
        this.tokenInterceptor = tokenInterceptor; this.requestSignInterceptor = requestSignInterceptor;
        this.permissionInterceptor = permissionInterceptor; this.studentTokenInterceptor = studentTokenInterceptor;
        this.studentRequestSignInterceptor = studentRequestSignInterceptor; this.pendingPaymentAuth = pendingPaymentAuth;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(tokenInterceptor).addPathPatterns("/**")
                .excludePathPatterns(JwtConstants.LOGIN_PATH, "/student/**", "/alipay/notify",
                        AI_SCHEDULE_TOOL_PATH, TEXT_TO_SQL_EXECUTE_PATH,
                        "/swagger-ui/**", "/swagger-resources/**", "/v3/**").order(1);
        registry.addInterceptor(requestSignInterceptor).addPathPatterns("/**")
                .excludePathPatterns(JwtConstants.LOGIN_PATH, "/student/**", "/alipay/notify",
                        AI_SCHEDULE_TOOL_PATH, TEXT_TO_SQL_EXECUTE_PATH,
                        "/swagger-ui/**", "/swagger-resources/**", "/v3/**").order(2);
        registry.addInterceptor(permissionInterceptor).addPathPatterns("/**")
                .excludePathPatterns(JwtConstants.LOGIN_PATH, "/student/**", "/alipay/notify",
                        AI_SCHEDULE_TOOL_PATH, TEXT_TO_SQL_EXECUTE_PATH,
                        "/swagger-ui/**", "/swagger-resources/**", "/v3/**").order(3);

        registry.addInterceptor(studentTokenInterceptor).addPathPatterns("/student/**")
                .excludePathPatterns(StudentAuthConstants.LOGIN_PATH, "/student/pending/**").order(1);
        registry.addInterceptor(studentRequestSignInterceptor).addPathPatterns("/student/**")
                .excludePathPatterns(StudentAuthConstants.LOGIN_PATH, "/student/pending/**").order(2);
        registry.addInterceptor(pendingPaymentAuth).addPathPatterns("/student/pending/**").order(1);
    }
}
