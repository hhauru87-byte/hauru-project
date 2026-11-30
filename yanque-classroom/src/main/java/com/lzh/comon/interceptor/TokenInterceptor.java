package com.lzh.comon.interceptor;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.constants.JwtConstants;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.util.RedisUtil;
import com.lzh.comon.util.UserContext;
import cn.hutool.core.util.StrUtil;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 校验登录 Token，并把当前用户 ID 保存到请求线程上下文。
 */
@Component
public class TokenInterceptor implements HandlerInterceptor {

    /** 用于核对 Redis 中保存的有效 Token。 */
    private final RedisUtil redisUtil;

    public TokenInterceptor(RedisUtil redisUtil) {
        this.redisUtil = redisUtil;
    }

    /**
     * Controller 执行前校验 Token；返回 true 才会继续处理请求。
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 1. 从 Authorization 请求头中提取 Token。
        String token = getToken(request);
        if (StrUtil.isBlank(token)) {
            throw BusinessException.of(CommonCode.TOKEN_NOT_FOUND);
        }

        // 2. 校验 JWT 签名并解析载荷。
        JWT jwt = parseAndVerifyToken(token);
        // 3. 读取过期时间，拒绝已经过期的 Token。
        long expireTime = getLongClaim(jwt, JwtConstants.JWT_CLAIM_EXPIRE_TIME);
        if (System.currentTimeMillis() >= expireTime) {
            throw BusinessException.of(CommonCode.TOKEN_EXPIRED);
        }

        // 4. 从 JWT 中读取当前用户 ID。
        Long userId = getLongClaim(jwt, JwtConstants.JWT_CLAIM_USER_ID);
        // 5. 与 Redis 中的登录状态对比；不一致表示已失效或已被替换。
        String redisToken = redisUtil.get(JwtConstants.JWT_TOKEN_KEY_PREFIX + userId);
        if (StrUtil.isBlank(redisToken) || !token.equals(redisToken)) {
            throw BusinessException.of(CommonCode.TOKEN_INVALID);
        }

        // 6. 保存到 ThreadLocal，后续业务代码可以获取当前用户 ID。
        UserContext.setUserId(userId);
        return true;
    }

    /** 请求完成后清理当前线程保存的用户信息。 */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }

    /** 支持“Bearer token”和直接传 token 两种格式。 */
    private String getToken(HttpServletRequest request) {
        String authorization = request.getHeader(JwtConstants.AUTHORIZATION_HEADER);
        if (StrUtil.isBlank(authorization)) {
            return null;
        }
        if (authorization.startsWith(JwtConstants.BEARER_PREFIX)) {
            return authorization.substring(JwtConstants.BEARER_PREFIX.length()).trim();
        }
        return authorization.trim();
    }

    /** 验证 JWT 签名并解析 Token，任何解析异常都转换为统一业务异常。 */
    private JWT parseAndVerifyToken(String token) {
        try {
            if (!JWTUtil.verify(token, JwtConstants.JWT_SECRET.getBytes(StandardCharsets.UTF_8))) {
                throw BusinessException.of(CommonCode.TOKEN_INVALID);
            }
            return JWTUtil.parseToken(token);
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw BusinessException.of(CommonCode.TOKEN_INVALID);
        }
    }

    /** 从 JWT 载荷中读取必须存在的 Long 类型字段。 */
    private Long getLongClaim(JWT jwt, String claimName) {
        try {
            Object claimValue = jwt.getPayload(claimName);
            if (claimValue == null) {
                throw BusinessException.of(CommonCode.TOKEN_INVALID);
            }
            return Long.valueOf(claimValue.toString());
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw BusinessException.of(CommonCode.TOKEN_INVALID);
        }
    }
}
