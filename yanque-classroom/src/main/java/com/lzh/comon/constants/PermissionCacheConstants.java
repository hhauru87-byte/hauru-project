package com.lzh.comon.constants;

import java.time.Duration;

/**
 * 用户权限 Redis 缓存常量。
 */
public final class PermissionCacheConstants {

    /** 每个用户的访问权限缓存 key 前缀，完整 key 末尾拼接用户 ID。 */
    public static final String USER_ACCESS_KEY_PREFIX = "yanque:auth:user-access:";

    /**
     * 权限缓存有效期。
     * 正常的后台授权变更会主动删除缓存，该时间主要兜底直接修改数据库等外部变更。
     */
    public static final Duration USER_ACCESS_TTL = Duration.ofMinutes(30);

    private PermissionCacheConstants() {
    }
}
