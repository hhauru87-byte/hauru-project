package com.lzh.models.student;

import cn.hutool.core.util.StrUtil;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.constants.JwtConstants;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.filter.CachedBodyHttpServletRequest;
import com.lzh.comon.util.RedisUtil;
import com.lzh.comon.util.RequestSignUtil;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;
import java.util.Locale;

/** 按与管理端相同的六段原文规则校验学生端请求签名。 */
@Component
public class StudentRequestSignInterceptor implements HandlerInterceptor {

    private static final String SIGN_VERIFIED_ATTRIBUTE =
            StudentRequestSignInterceptor.class.getName() + ".SIGN_VERIFIED";
    private final RedisUtil redisUtil;

    public StudentRequestSignInterceptor(RedisUtil redisUtil) {
        this.redisUtil = redisUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        // 只有同一请求初次验签后写入的服务端标记，才能跳过 SSE 二次 nonce 校验。
        if (DispatcherType.ASYNC.equals(request.getDispatcherType())
                && Boolean.TRUE.equals(request.getAttribute(SIGN_VERIFIED_ATTRIBUTE))) {
            return true;
        }
        String timestamp = request.getHeader(JwtConstants.SIGN_TIMESTAMP_HEADER);
        String nonce = request.getHeader(JwtConstants.SIGN_NONCE_HEADER);
        String sign = request.getHeader(JwtConstants.SIGN_HEADER);
        if (StrUtil.hasBlank(timestamp, nonce, sign)) throw BusinessException.of(CommonCode.SIGN_HEADER_MISSING);
        if (!nonce.matches("[A-Za-z0-9_-]{16,64}") || !sign.matches("[0-9a-fA-F]{64}")) {
            throw BusinessException.of(CommonCode.SIGN_INVALID);
        }
        long requestTime;
        try {
            requestTime = Long.parseLong(timestamp);
        } catch (NumberFormatException exception) {
            throw BusinessException.of(CommonCode.SIGN_TIMESTAMP_INVALID);
        }
        long validMillis = JwtConstants.SIGN_VALID_DURATION.toMillis();
        long now = System.currentTimeMillis();
        if (requestTime < now - validMillis || requestTime > now + validMillis) {
            throw BusinessException.of(CommonCode.SIGN_REQUEST_EXPIRED);
        }
        Long studentId = StudentContext.getStudentId();
        String secret = redisUtil.get(StudentAuthConstants.SIGN_SECRET_KEY_PREFIX + studentId);
        if (StrUtil.isBlank(secret)) throw BusinessException.of(CommonCode.SIGN_SECRET_NOT_FOUND);
        String uri = request.getRequestURI();
        if (StrUtil.isNotEmpty(request.getContextPath()) && uri.startsWith(request.getContextPath())) {
            uri = uri.substring(request.getContextPath().length());
        }
        byte[] body = request instanceof CachedBodyHttpServletRequest cached ? cached.getCachedBody() : new byte[0];
        String source = RequestSignUtil.buildCanonicalText(request.getMethod(), uri,
                RequestSignUtil.canonicalizeQuery(request.getParameterMap()),
                RequestSignUtil.sha256Hex(body), timestamp, nonce);
        String expected = RequestSignUtil.hmacSha256Hex(secret, source);
        if (!RequestSignUtil.constantTimeEquals(expected, sign.toLowerCase(Locale.ROOT))) {
            throw BusinessException.of(CommonCode.SIGN_INVALID);
        }
        Duration ttl = Duration.ofMillis(Math.max(1_000L, requestTime + validMillis - now));
        Boolean first = redisUtil.setIfAbsent(StudentAuthConstants.NONCE_KEY_PREFIX + studentId + ":" + nonce,
                timestamp, ttl);
        if (!Boolean.TRUE.equals(first)) throw BusinessException.of(CommonCode.SIGN_NONCE_REPEATED);
        request.setAttribute(SIGN_VERIFIED_ATTRIBUTE, Boolean.TRUE);
        return true;
    }
}
