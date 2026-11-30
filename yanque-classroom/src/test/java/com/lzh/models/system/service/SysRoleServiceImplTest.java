package com.lzh.models.system.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.system.mapper.SysRoleMapper;
import com.lzh.models.system.pojo.entity.SysRoleEntity;
import com.lzh.models.system.pojo.vo.reqvo.SysRoleCreateReq;
import com.lzh.models.system.service.impl.SysRoleServiceImpl;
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
 * 角色业务边界测试。
 */
@ExtendWith(MockitoExtension.class)
class SysRoleServiceImplTest {

    @Mock
    private SysRoleMapper sysRoleMapper;

    @Mock
    private UserAccessService userAccessService;

    @InjectMocks
    private SysRoleServiceImpl sysRoleService;

    /** 验证新增角色会去除首尾空格、补充默认状态并返回数据库主键。 */
    @Test
    void shouldCreateRoleWithDefaultStatus() {
        SysRoleCreateReq req = new SysRoleCreateReq();
        req.setRoleCode("  TEACHER  ");
        req.setRoleName("  讲师  ");

        when(sysRoleMapper.selectByCode("TEACHER")).thenReturn(null);
        when(sysRoleMapper.insert(any(SysRoleEntity.class))).thenAnswer(invocation -> {
            SysRoleEntity role = invocation.getArgument(0);
            role.setId(8L);
            assertEquals("TEACHER", role.getRoleCode());
            assertEquals("讲师", role.getRoleName());
            assertEquals("ACTIVE", role.getStatus());
            return 1;
        });

        assertEquals(8L, sysRoleService.createRole(req));
    }

    /** 验证重复角色编码会返回明确的业务错误。 */
    @Test
    void shouldRejectDuplicatedRoleCode() {
        SysRoleCreateReq req = new SysRoleCreateReq();
        req.setRoleCode("ADMIN");
        req.setRoleName("管理员");
        when(sysRoleMapper.selectByCode("ADMIN")).thenReturn(new SysRoleEntity());

        BusinessException exception = assertThrows(
                BusinessException.class, () -> sysRoleService.createRole(req));

        assertEquals(CommonCode.ROLE_CODE_EXISTS.getCode(), exception.getCode());
        verify(sysRoleMapper, never()).insert(any());
    }

    /** 验证已经分配给用户的角色不能直接删除。 */
    @Test
    void shouldRejectDeletingRoleAssignedToUsers() {
        SysRoleEntity role = new SysRoleEntity();
        role.setId(1L);
        when(sysRoleMapper.selectById(1L)).thenReturn(role);
        when(sysRoleMapper.countUserRelations(1L)).thenReturn(1L);

        BusinessException exception = assertThrows(
                BusinessException.class, () -> sysRoleService.deleteRole(1L));

        assertEquals(CommonCode.ROLE_IN_USE.getCode(), exception.getCode());
        verify(sysRoleMapper, never()).deleteById(1L);
    }
}
