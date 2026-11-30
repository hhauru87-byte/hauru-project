package com.lzh.models.system.service.impl;

import com.alibaba.fastjson2.JSON;
import com.lzh.comon.util.RedisUtil;
import com.lzh.models.system.mapper.SysUserAccessMapper;
import com.lzh.models.system.pojo.cache.UserAccessCache;
import com.lzh.models.system.service.UserAccessService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.lzh.comon.constants.PermissionCacheConstants.USER_ACCESS_KEY_PREFIX;
import static com.lzh.comon.constants.PermissionCacheConstants.USER_ACCESS_TTL;

/**
 * 当前用户访问权限查询实现。
 *
 * <p>权限拦截时优先读取 Redis。缓存未命中才查询 MySQL，并把超级管理员标记和
 * 权限编码集合一起缓存。角色或权限发生变化时，由业务服务主动删除受影响缓存。</p>
 */
@Slf4j
@Service
public class UserAccessServiceImpl implements UserAccessService {

    private static final String SUPER_ADMIN_ROLE_CODE = "SUPER_ADMIN";

    private final SysUserAccessMapper sysUserAccessMapper;
    private final RedisUtil redisUtil;

    public UserAccessServiceImpl(SysUserAccessMapper sysUserAccessMapper,
                                 RedisUtil redisUtil) {
        this.sysUserAccessMapper = sysUserAccessMapper;
        this.redisUtil = redisUtil;
    }

    @Override
    public boolean isSuperAdmin(Long userId) {
        return getOrLoadUserAccess(userId).isSuperAdmin();
    }

    @Override
    public Set<String> getPermissionCodes(Long userId) {
        return Set.copyOf(getOrLoadUserAccess(userId).getPermissionCodes());
    }

    /**
     * 优先读取 Redis；缓存不存在、内容损坏或 Redis 暂时不可用时回源 MySQL。
     * 空权限集合也会写入缓存，避免无权限用户每次请求都穿透到数据库。
     */
    private UserAccessCache getOrLoadUserAccess(Long userId) {
        if (userId == null) {
            return new UserAccessCache(false, Set.of());
        }

        String cacheKey = buildCacheKey(userId);
        UserAccessCache cachedAccess = readCache(cacheKey, userId);
        if (cachedAccess != null) {
            return cachedAccess;
        }

        // 缓存未命中时一次性查询超级管理员标记和权限集合。
        boolean superAdmin = sysUserAccessMapper
                .countActiveRoleByCode(userId, SUPER_ADMIN_ROLE_CODE) > 0;
        Set<String> permissionCodes = new HashSet<>();
        if (!superAdmin) {
            List<String> databaseCodes = sysUserAccessMapper.selectActivePermissionCodes(userId);
            if (databaseCodes != null) {
                permissionCodes.addAll(databaseCodes);
            }
        }

        UserAccessCache loadedAccess = new UserAccessCache(superAdmin, permissionCodes);
        writeCache(cacheKey, userId, loadedAccess);
        return loadedAccess;
    }

    /** 读取并反序列化权限缓存；异常时返回 null，让调用方安全回源数据库。 */
    private UserAccessCache readCache(String cacheKey, Long userId) {
        try {
            String cachedJson = redisUtil.get(cacheKey);
            if (!StringUtils.hasText(cachedJson)) {
                return null;
            }
            UserAccessCache cachedAccess = JSON.parseObject(cachedJson, UserAccessCache.class);
            if (cachedAccess != null) {
                log.debug("命中用户权限缓存，userId={}", userId);
            }
            return cachedAccess;
        } catch (RuntimeException exception) {
            log.warn("读取用户权限缓存失败，将回源数据库，userId={}", userId, exception);
            return null;
        }
    }

    /** 写入权限快照并设置 TTL；写缓存失败不影响本次数据库鉴权结果。 */
    private void writeCache(String cacheKey, Long userId, UserAccessCache userAccess) {
        try {
            redisUtil.set(cacheKey, JSON.toJSONString(userAccess), USER_ACCESS_TTL);
            log.debug("写入用户权限缓存，userId={}, ttlMinutes={}",
                    userId, USER_ACCESS_TTL.toMinutes());
        } catch (RuntimeException exception) {
            log.warn("写入用户权限缓存失败，本次继续使用数据库结果，userId={}", userId, exception);
        }
    }

    @Override
    public void evictUserAccessCache(Long userId) {
        if (userId == null) {
            return;
        }
        redisUtil.delete(buildCacheKey(userId));
        log.debug("删除用户权限缓存，userId={}", userId);
    }

    @Override
    public void evictRoleUsersAccessCache(Long roleId) {
        if (roleId != null) {
            evictUsers(sysUserAccessMapper.selectUserIdsByRoleId(roleId));
        }
    }

    @Override
    public void evictPermissionUsersAccessCache(Long permissionId) {
        if (permissionId != null) {
            evictUsers(sysUserAccessMapper.selectUserIdsByPermissionId(permissionId));
        }
    }

    /** 批量删除受角色或权限变更影响的用户缓存。 */
    private void evictUsers(List<Long> userIds) {
        if (userIds != null) {
            userIds.stream().distinct().forEach(this::evictUserAccessCache);
        }
    }

    private String buildCacheKey(Long userId) {
        return USER_ACCESS_KEY_PREFIX + userId;
    }
}
