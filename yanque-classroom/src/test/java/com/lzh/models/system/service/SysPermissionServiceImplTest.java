package com.lzh.models.system.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.system.mapper.SysPermissionMapper;
import com.lzh.models.system.pojo.entity.SysPermissionEntity;
import com.lzh.models.system.pojo.vo.reqvo.SysPermissionCreateReq;
import com.lzh.models.system.pojo.vo.reqvo.SysPermissionUpdateReq;
import com.lzh.models.system.service.impl.SysPermissionServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 权限业务边界测试。
 */
@ExtendWith(MockitoExtension.class)
class SysPermissionServiceImplTest {

    @Mock
    private SysPermissionMapper sysPermissionMapper;

    @Mock
    private UserAccessService userAccessService;

    @InjectMocks
    private SysPermissionServiceImpl sysPermissionService;

    /** 验证新增子权限时会校验父权限并补充默认字段。 */
    @Test
    void shouldCreatePermissionUnderExistingParent() {
        SysPermissionCreateReq req = new SysPermissionCreateReq();
        req.setParentId(5L);
        req.setPermissionCode("system:user:create");
        req.setPermissionName("新增用户");
        req.setPermissionType("BUTTON");

        SysPermissionEntity parent = new SysPermissionEntity();
        parent.setId(5L);
        parent.setParentId(0L);
        when(sysPermissionMapper.selectByCode("system:user:create")).thenReturn(null);
        when(sysPermissionMapper.selectById(5L)).thenReturn(parent);
        when(sysPermissionMapper.insert(any(SysPermissionEntity.class))).thenAnswer(invocation -> {
            SysPermissionEntity permission = invocation.getArgument(0);
            permission.setId(10L);
            assertEquals("ACTIVE", permission.getStatus());
            assertEquals(0, permission.getSortNum());
            return 1;
        });

        assertEquals(10L, sysPermissionService.createPermission(req));
    }

    /** 验证不能把父权限改成自身后代，防止形成循环权限树。 */
    @Test
    void shouldRejectMovingPermissionUnderItsDescendant() {
        SysPermissionEntity current = new SysPermissionEntity();
        current.setId(1L);
        current.setParentId(0L);

        SysPermissionEntity child = new SysPermissionEntity();
        child.setId(2L);
        child.setParentId(1L);

        SysPermissionUpdateReq req = new SysPermissionUpdateReq();
        req.setParentId(2L);
        when(sysPermissionMapper.selectById(1L)).thenReturn(current);
        when(sysPermissionMapper.selectById(2L)).thenReturn(child);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> sysPermissionService.updatePermission(1L, req));

        assertEquals(CommonCode.PERMISSION_PARENT_INVALID.getCode(), exception.getCode());
        verify(sysPermissionMapper, never()).updateById(any());
    }

    /** 验证存在子节点的权限不能直接删除。 */
    @Test
    void shouldRejectDeletingPermissionWithChildren() {
        SysPermissionEntity permission = new SysPermissionEntity();
        permission.setId(1L);
        when(sysPermissionMapper.selectById(1L)).thenReturn(permission);
        when(sysPermissionMapper.countChildren(1L)).thenReturn(2L);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> sysPermissionService.deletePermission(1L));

        assertEquals(CommonCode.PERMISSION_HAS_CHILDREN.getCode(), exception.getCode());
        verify(sysPermissionMapper, never()).deleteById(1L);
    }
}
