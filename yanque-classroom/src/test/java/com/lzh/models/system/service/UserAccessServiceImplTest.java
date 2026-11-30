package com.lzh.models.system.service;

import com.lzh.comon.util.RedisUtil;
import com.lzh.models.system.mapper.SysUserAccessMapper;
import com.lzh.models.system.service.impl.UserAccessServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static com.lzh.comon.constants.PermissionCacheConstants.USER_ACCESS_KEY_PREFIX;
import static com.lzh.comon.constants.PermissionCacheConstants.USER_ACCESS_TTL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 用户角色权限 Redis 缓存服务测试。
 */
@ExtendWith(MockitoExtension.class)
class UserAccessServiceImplTest {

    @Mock
    private SysUserAccessMapper sysUserAccessMapper;

    @Mock
    private RedisUtil redisUtil;

    @InjectMocks
    private UserAccessServiceImpl userAccessService;

    /** 缓存未命中时查询数据库，并把超级管理员结果写入 Redis。 */
    @Test
    void shouldLoadSuperAdminFromDatabaseAndCacheIt() {
        String cacheKey = USER_ACCESS_KEY_PREFIX + 1L;
        when(redisUtil.get(cacheKey)).thenReturn(null);
        when(sysUserAccessMapper.countActiveRoleByCode(1L, "SUPER_ADMIN")).thenReturn(1L);

        assertTrue(userAccessService.isSuperAdmin(1L));
        verify(sysUserAccessMapper, never()).selectActivePermissionCodes(1L);
        verify(redisUtil).set(eq(cacheKey), anyString(), eq(USER_ACCESS_TTL));
    }

    /** Redis 已有权限快照时不再访问 MySQL。 */
    @Test
    void shouldReturnPermissionCodesDirectlyFromRedis() {
        String cacheKey = USER_ACCESS_KEY_PREFIX + 2L;
        when(redisUtil.get(cacheKey)).thenReturn(
                "{\"superAdmin\":false,\"permissionCodes\":[\"system:user:list\"]}");

        assertEquals(Set.of("system:user:list"),
                userAccessService.getPermissionCodes(2L));
        verifyNoInteractions(sysUserAccessMapper);
    }

    /** 回源数据库时会对多角色产生的重复权限编码去重，并缓存结果。 */
    @Test
    void shouldCacheDistinctPermissionCodesOnMiss() {
        String cacheKey = USER_ACCESS_KEY_PREFIX + 3L;
        when(redisUtil.get(cacheKey)).thenReturn(null);
        when(sysUserAccessMapper.countActiveRoleByCode(3L, "SUPER_ADMIN")).thenReturn(0L);
        when(sysUserAccessMapper.selectActivePermissionCodes(3L)).thenReturn(List.of(
                "system:user:list", "system:user:list", "system:user:create"));

        assertEquals(Set.of("system:user:list", "system:user:create"),
                userAccessService.getPermissionCodes(3L));
        verify(redisUtil).set(eq(cacheKey), anyString(), eq(USER_ACCESS_TTL));
    }

    /** 角色变化时只删除拥有该角色的用户缓存，并自动去重用户 ID。 */
    @Test
    void shouldEvictAffectedRoleUsers() {
        when(sysUserAccessMapper.selectUserIdsByRoleId(9L))
                .thenReturn(List.of(1L, 2L, 1L));

        userAccessService.evictRoleUsersAccessCache(9L);

        verify(redisUtil, times(1)).delete(USER_ACCESS_KEY_PREFIX + 1L);
        verify(redisUtil, times(1)).delete(USER_ACCESS_KEY_PREFIX + 2L);
    }
}
