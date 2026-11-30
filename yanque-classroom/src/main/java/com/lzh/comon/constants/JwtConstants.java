package com.lzh.comon.constants;

import java.time.Duration;

/**
 * JWT 登录认证相关常量。
 */
public final class JwtConstants {

    /** 请求中携带 Token 的标准请求头。 */
    public static final String AUTHORIZATION_HEADER = "Authorization";
    /** Authorization 请求头中的 Token 前缀。 */
    public static final String BEARER_PREFIX = "Bearer ";
    /** 登录接口路径，登录请求不需要 Token。 */
    public static final String LOGIN_PATH = "/api/sysUser/login";
    /** 请求签名相关的请求头名称。 */
    public static final String SIGN_TIMESTAMP_HEADER = "X-Timestamp";
    public static final String SIGN_NONCE_HEADER = "X-Nonce";
    public static final String SIGN_HEADER = "X-Sign";
    /** Redis 中请求随机数、Token 和签名密钥的 key 前缀。 */
    public static final String SIGN_NONCE_KEY_PREFIX = "yanque:sign:nonce:";
    public static final String JWT_TOKEN_KEY_PREFIX = "yanque:jwt:token:";
    public static final String SIGN_SECRET_KEY_PREFIX = "yanque:sign:secret:";
    /** JWT 签名密钥；正式环境应从安全配置或环境变量读取。 */
    public static final String JWT_SECRET = "yanque:jwt:token";
    /** JWT 载荷中的字段名称。 */
    public static final String JWT_CLAIM_USER_ID = "uid";
    public static final String JWT_CLAIM_EXPIRE_TIME = "expire_time";
    public static final String JWT_CLAIM_ID = "jti";
    /** 登录 Token 和请求签名的默认有效期。 */
    public static final Duration LOGIN_TOKEN_TTL = Duration.ofHours(24);
    public static final Duration SIGN_VALID_DURATION = Duration.ofMinutes(5);

    private JwtConstants() {
    }
}
