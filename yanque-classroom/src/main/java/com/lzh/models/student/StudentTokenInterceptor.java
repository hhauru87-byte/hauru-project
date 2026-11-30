package com.lzh.models.student;

import cn.hutool.core.util.StrUtil;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTUtil;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.constants.JwtConstants;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.util.RedisUtil;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.AsyncHandlerInterceptor;

import java.nio.charset.StandardCharsets;

/** 校验学生端 Token，并把学生 ID 写入独立的线程上下文。 */
@Component
public class StudentTokenInterceptor implements AsyncHandlerInterceptor {

    private static final String TOKEN_VERIFIED_ATTRIBUTE =
            StudentTokenInterceptor.class.getName() + ".TOKEN_VERIFIED";
    private final RedisUtil redisUtil;

    public StudentTokenInterceptor(RedisUtil redisUtil) {
        this.redisUtil = redisUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        // 只有同一请求初次认证后写入的服务端标记，才能用于 SSE 的 ASYNC 二次分派。
        if (DispatcherType.ASYNC.equals(request.getDispatcherType())
                && Boolean.TRUE.equals(request.getAttribute(TOKEN_VERIFIED_ATTRIBUTE))) {
            return true;
        }
        String authorization = request.getHeader(JwtConstants.AUTHORIZATION_HEADER);
        if (StrUtil.isBlank(authorization)) throw BusinessException.of(CommonCode.TOKEN_NOT_FOUND);
        String token = authorization.startsWith(JwtConstants.BEARER_PREFIX)
                ? authorization.substring(JwtConstants.BEARER_PREFIX.length()).trim() : authorization.trim();
        JWT jwt;
        try {
            if (!JWTUtil.verify(token, JwtConstants.JWT_SECRET.getBytes(StandardCharsets.UTF_8))) {
                throw BusinessException.of(CommonCode.TOKEN_INVALID);
            }
            jwt = JWTUtil.parseToken(token);
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw BusinessException.of(CommonCode.TOKEN_INVALID);
        }
        if (!StudentAuthConstants.ACTOR_STUDENT.equals(String.valueOf(jwt.getPayload(StudentAuthConstants.ACTOR_CLAIM)))) {
            throw BusinessException.of(CommonCode.TOKEN_INVALID);
        }
        Long studentId = longClaim(jwt, JwtConstants.JWT_CLAIM_USER_ID);
        long expires = longClaim(jwt, JwtConstants.JWT_CLAIM_EXPIRE_TIME);
        if (System.currentTimeMillis() >= expires) throw BusinessException.of(CommonCode.TOKEN_EXPIRED);
        String redisToken = redisUtil.get(StudentAuthConstants.TOKEN_KEY_PREFIX + studentId);
        if (StrUtil.isBlank(redisToken) || !token.equals(redisToken)) {
            throw BusinessException.of(CommonCode.TOKEN_INVALID);
        }
        StudentContext.setStudentId(studentId);
        request.setAttribute(TOKEN_VERIFIED_ATTRIBUTE, Boolean.TRUE);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        StudentContext.clear();
    }

    /**
     * SSE 等异步请求离开原 Servlet 线程时立即清理学生上下文。
     *
     * <p>业务方法已经在创建异步任务前取得学生 ID，清理后不会影响后续流式回调。</p>
     */
    @Override
    public void afterConcurrentHandlingStarted(
            HttpServletRequest request, HttpServletResponse response, Object handler) {
        StudentContext.clear();
    }

    private Long longClaim(JWT jwt, String name) {
        try {
            return Long.valueOf(String.valueOf(jwt.getPayload(name)));
        } catch (Exception exception) {
            throw BusinessException.of(CommonCode.TOKEN_INVALID);
        }
    }
}
