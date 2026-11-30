package com.lzh.mcp.common.security;

import cn.hutool.jwt.JWT;
import com.lzh.mcp.common.threadlocal.AdminAuthContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * 管理后台 JWT 生成和校验服务。
 *
 * @author lzh
 */
@Service
public class AdminJwtTokenService {

    private final byte[] secretBytes;
    private final long expireSeconds;

    /**
     * 创建管理后台 JWT 服务。
     *
     * @param secret        JWT 签名密钥
     * @param expireSeconds JWT 有效秒数
     */
    public AdminJwtTokenService(@Value("${bear.admin.jwt-secret}") String secret,
                                @Value("${bear.admin.jwt-expire-seconds}") long expireSeconds) {
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.expireSeconds = expireSeconds;
    }

    /**
     * 为管理后台用户生成 JWT。
     *
     * @param userId   用户ID
     * @param username 用户名
     * @return JWT 字符串
     */
    public String createToken(Long userId, String username) {
        long expireMillis = System.currentTimeMillis() + expireSeconds * 1000;
        return JWT.create()
                .setKey(secretBytes)
                .setPayload("userId", userId)
                .setPayload("username", username)
                .setPayload("expireTime", expireMillis)
                .setExpiresAt(new Date(expireMillis))
                .sign();
    }

    /**
     * 校验 JWT 并解析登录用户上下文。
     *
     * @param token JWT 字符串
     * @return 登录用户上下文，校验失败时返回 null
     */
    public AdminAuthContext parseToken(String token) {
        try {
            if (token == null || token.trim().isEmpty()) {
                return null;
            }

            // 1、先校验签名，签名不正确说明 Token 被伪造或密钥不匹配。
            JWT jwt = JWT.of(token).setKey(secretBytes);
            if (!jwt.verify()) {
                return null;
            }

            // 2、再校验过期时间，过期后前端必须重新登录。
            Object expireTime = jwt.getPayload("expireTime");
            if (expireTime == null || Long.parseLong(String.valueOf(expireTime)) < System.currentTimeMillis()) {
                return null;
            }

            // 3、最后把 Token 中的用户信息转换成线程上下文。
            AdminAuthContext context = new AdminAuthContext();
            Object userId = jwt.getPayload("userId");
            Object username = jwt.getPayload("username");
            context.setUserId(userId == null ? null : Long.valueOf(String.valueOf(userId)));
            context.setUsername(username == null ? null : String.valueOf(username));
            return context;
        } catch (Exception exception) {
            return null;
        }
    }
}
