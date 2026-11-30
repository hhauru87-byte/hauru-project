package com.lzh.comon.interceptor;

import cn.hutool.core.util.StrUtil;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.constants.JwtConstants;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.filter.CachedBodyHttpServletRequest;
import com.lzh.comon.util.RedisUtil;
import com.lzh.comon.util.RequestSignUtil;
import com.lzh.comon.util.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;
import java.util.Locale;

/**
 * 请求签名拦截器：校验时间戳、HMAC 签名和 nonce，防止请求篡改与重放。
 */
@Component
public class RequestSignInterceptor implements HandlerInterceptor {

    private static final String NONCE_PATTERN = "[A-Za-z0-9_-]{16,64}";
    private static final String SIGN_PATTERN = "[0-9a-fA-F]{64}";

    private final RedisUtil redisUtil;

    public RequestSignInterceptor(RedisUtil redisUtil) {
        this.redisUtil = redisUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String timestamp = request.getHeader(JwtConstants.SIGN_TIMESTAMP_HEADER);
        String nonce = request.getHeader(JwtConstants.SIGN_NONCE_HEADER);
        String actualSign = request.getHeader(JwtConstants.SIGN_HEADER);
        validateHeaders(timestamp, nonce, actualSign);

        long requestTime = parseTimestamp(timestamp);
        validateRequestTime(requestTime);

        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw BusinessException.of(CommonCode.TOKEN_INVALID);
        }

        String secret = redisUtil.get(JwtConstants.SIGN_SECRET_KEY_PREFIX + userId);
        if (StrUtil.isBlank(secret)) {
            throw BusinessException.of(CommonCode.SIGN_SECRET_NOT_FOUND);
        }

        String canonicalText = RequestSignUtil.buildCanonicalText(
                request.getMethod(),
                getRequestPath(request),
                RequestSignUtil.canonicalizeQuery(request.getParameterMap()),
                RequestSignUtil.sha256Hex(getRequestBody(request)),
                timestamp,
                nonce);
        String expectedSign = RequestSignUtil.hmacSha256Hex(secret, canonicalText);
        String normalizedSign = actualSign.toLowerCase(Locale.ROOT);

        if (!RequestSignUtil.constantTimeEquals(expectedSign, normalizedSign)) {
            throw BusinessException.of(CommonCode.SIGN_INVALID);
        }

        Duration nonceTtl = getNonceTtl(requestTime);
        String nonceKey = JwtConstants.SIGN_NONCE_KEY_PREFIX + userId + ":" + nonce;
        Boolean firstRequest = redisUtil.setIfAbsent(
                nonceKey,
                timestamp,
                nonceTtl);
        if (!Boolean.TRUE.equals(firstRequest)) {
            throw BusinessException.of(CommonCode.SIGN_NONCE_REPEATED);
        }

        return true;
    }

    private void validateHeaders(String timestamp, String nonce, String sign) {
        if (StrUtil.hasBlank(timestamp, nonce, sign)) {
            throw BusinessException.of(CommonCode.SIGN_HEADER_MISSING);
        }
        if (!nonce.matches(NONCE_PATTERN)) {
            throw BusinessException.of(CommonCode.SIGN_HEADER_MISSING, "请求 nonce 格式不合法");
        }
        if (!sign.matches(SIGN_PATTERN)) {
            throw BusinessException.of(CommonCode.SIGN_INVALID);
        }
    }

    private long parseTimestamp(String timestamp) {
        try {
            return Long.parseLong(timestamp);
        } catch (NumberFormatException exception) {
            throw BusinessException.of(CommonCode.SIGN_TIMESTAMP_INVALID);
        }
    }

    private void validateRequestTime(long requestTime) {
        long now = System.currentTimeMillis();
        long validMillis = JwtConstants.SIGN_VALID_DURATION.toMillis();
        if (requestTime < now - validMillis || requestTime > now + validMillis) {
            throw BusinessException.of(CommonCode.SIGN_REQUEST_EXPIRED);
        }
    }

    private Duration getNonceTtl(long requestTime) {
        long validMillis = JwtConstants.SIGN_VALID_DURATION.toMillis();
        long requestExpiresAt = requestTime + validMillis;
        long remainingMillis = requestExpiresAt - System.currentTimeMillis();
        return Duration.ofMillis(Math.max(1_000L, remainingMillis));
    }

    private String getRequestPath(HttpServletRequest request) {
        String requestUri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (StrUtil.isNotEmpty(contextPath) && requestUri.startsWith(contextPath)) {
            return requestUri.substring(contextPath.length());
        }
        return requestUri;
    }

    private byte[] getRequestBody(HttpServletRequest request) {
        if (request instanceof CachedBodyHttpServletRequest cachedRequest) {
            return cachedRequest.getCachedBody();
        }
        return new byte[0];
    }
}
