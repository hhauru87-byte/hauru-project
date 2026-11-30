package com.lzh.models.order;

import cn.hutool.core.util.IdUtil;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTUtil;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.constants.JwtConstants;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.filter.CachedBodyHttpServletRequest;
import com.lzh.comon.util.RedisUtil;
import com.lzh.comon.util.RequestSignUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** 待支付访客使用独立短期 Token 与请求签名，不能借此访问正式学生接口。 */
@Component
public class PendingPaymentAuth implements HandlerInterceptor {
    public static final String PHONE_ATTRIBUTE = "pendingPaymentPhone";
    private static final String ACTOR = "pending_payment";
    private static final String TOKEN_PREFIX = "yanque:payment:pending:token:";
    private static final String SECRET_PREFIX = "yanque:payment:pending:secret:";
    private static final String NONCE_PREFIX = "yanque:payment:pending:nonce:";
    private static final Duration TTL = Duration.ofMinutes(30);
    private static final SecureRandom RANDOM = new SecureRandom();
    private final RedisUtil redis;

    public PendingPaymentAuth(RedisUtil redis) { this.redis = redis; }

    /** 手机号匹配预支付订单后签发短期凭证。 */
    public Map<String, String> issue(String phone) {
        long expiresAt = System.currentTimeMillis() + TTL.toMillis();
        Map<String, Object> payload = new HashMap<>();
        payload.put("phone", phone); payload.put("actor", ACTOR);
        payload.put(JwtConstants.JWT_CLAIM_EXPIRE_TIME, expiresAt);
        payload.put(JwtConstants.JWT_CLAIM_ID, IdUtil.simpleUUID());
        String token = JWTUtil.createToken(payload, JwtConstants.JWT_SECRET.getBytes(StandardCharsets.UTF_8));
        byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes);
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        redis.set(TOKEN_PREFIX + phone, token, TTL); redis.set(SECRET_PREFIX + phone, secret, TTL);
        return Map.of("token", token, "signSecret", secret);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        String authorization = request.getHeader(JwtConstants.AUTHORIZATION_HEADER);
        if (!StringUtils.hasText(authorization)) throw BusinessException.of(CommonCode.TOKEN_NOT_FOUND);
        String token = authorization.startsWith(JwtConstants.BEARER_PREFIX)
                ? authorization.substring(JwtConstants.BEARER_PREFIX.length()).trim() : authorization.trim();
        JWT jwt;
        try {
            if (!JWTUtil.verify(token, JwtConstants.JWT_SECRET.getBytes(StandardCharsets.UTF_8))) throw new IllegalArgumentException();
            jwt = JWTUtil.parseToken(token);
        } catch (Exception exception) { throw BusinessException.of(CommonCode.TOKEN_INVALID); }
        String phone = String.valueOf(jwt.getPayload("phone"));
        if (!ACTOR.equals(String.valueOf(jwt.getPayload("actor"))) || !token.equals(redis.get(TOKEN_PREFIX + phone))) {
            throw BusinessException.of(CommonCode.TOKEN_INVALID);
        }
        long expiresAt;
        try { expiresAt = Long.parseLong(String.valueOf(jwt.getPayload(JwtConstants.JWT_CLAIM_EXPIRE_TIME))); }
        catch (Exception exception) { throw BusinessException.of(CommonCode.TOKEN_INVALID); }
        if (System.currentTimeMillis() >= expiresAt) throw BusinessException.of(CommonCode.TOKEN_EXPIRED);
        verifySignature(request, phone);
        request.setAttribute(PHONE_ATTRIBUTE, phone);
        return true;
    }

    private void verifySignature(HttpServletRequest request, String phone) {
        String timestamp = request.getHeader(JwtConstants.SIGN_TIMESTAMP_HEADER);
        String nonce = request.getHeader(JwtConstants.SIGN_NONCE_HEADER);
        String sign = request.getHeader(JwtConstants.SIGN_HEADER);
        if (!StringUtils.hasText(timestamp) || !StringUtils.hasText(nonce) || !StringUtils.hasText(sign)) {
            throw BusinessException.of(CommonCode.SIGN_HEADER_MISSING);
        }
        long requestTime;
        try { requestTime = Long.parseLong(timestamp); } catch (Exception exception) { throw BusinessException.of(CommonCode.SIGN_TIMESTAMP_INVALID); }
        long now = System.currentTimeMillis(), validMillis = JwtConstants.SIGN_VALID_DURATION.toMillis();
        if (requestTime < now - validMillis || requestTime > now + validMillis) throw BusinessException.of(CommonCode.SIGN_REQUEST_EXPIRED);
        String secret = redis.get(SECRET_PREFIX + phone);
        if (!StringUtils.hasText(secret)) throw BusinessException.of(CommonCode.SIGN_SECRET_NOT_FOUND);
        String uri = request.getRequestURI();
        if (StringUtils.hasText(request.getContextPath()) && uri.startsWith(request.getContextPath())) uri = uri.substring(request.getContextPath().length());
        byte[] body = request instanceof CachedBodyHttpServletRequest cached ? cached.getCachedBody() : new byte[0];
        String source = RequestSignUtil.buildCanonicalText(request.getMethod(), uri,
                RequestSignUtil.canonicalizeQuery(request.getParameterMap()), RequestSignUtil.sha256Hex(body), timestamp, nonce);
        String expected = RequestSignUtil.hmacSha256Hex(secret, source);
        if (!RequestSignUtil.constantTimeEquals(expected, sign.toLowerCase(Locale.ROOT))) throw BusinessException.of(CommonCode.SIGN_INVALID);
        Duration nonceTtl = Duration.ofMillis(Math.max(1000L, requestTime + validMillis - now));
        if (!Boolean.TRUE.equals(redis.setIfAbsent(NONCE_PREFIX + phone + ":" + nonce, timestamp, nonceTtl))) {
            throw BusinessException.of(CommonCode.SIGN_NONCE_REPEATED);
        }
    }
}
