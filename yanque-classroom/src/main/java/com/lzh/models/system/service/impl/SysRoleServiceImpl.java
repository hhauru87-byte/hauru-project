package com.lzh.models.system.service.impl;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.system.mapper.SysRoleMapper;
import com.lzh.models.system.pojo.entity.SysRoleEntity;
import com.lzh.models.system.pojo.vo.reqvo.SysRoleCreateReq;
import com.lzh.models.system.pojo.vo.reqvo.SysRoleQueryReq;
import com.lzh.models.system.pojo.vo.reqvo.SysRoleUpdateReq;
import com.lzh.models.system.pojo.vo.resvo.SysRoleVo;
import com.lzh.models.system.service.SysRoleService;
import com.lzh.models.system.service.UserAccessService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 系统角色业务实现，负责角色唯一性、关联关系和操作结果校验。
 */
@Service
public class SysRoleServiceImpl implements SysRoleService {

    /** 新增角色时使用的默认状态。 */
    private static final String STATUS_ACTIVE = "ACTIVE";

    private final SysRoleMapper sysRoleMapper;
    private final UserAccessService userAccessService;

    public SysRoleServiceImpl(SysRoleMapper sysRoleMapper,
                              UserAccessService userAccessService) {
        this.sysRoleMapper = sysRoleMapper;
        this.userAccessService = userAccessService;
    }

    /**
     * 先查询总数，再读取当前页数据，避免空结果时执行无意义的明细查询。
     */
    @Override
    public PageResult<SysRoleVo> queryRoles(SysRoleQueryReq query) {
        long total = sysRoleMapper.countByCondition(query);
        if (total == 0) {
            return new PageResult<>(query.getPageNum(), query.getPageSize(), 0L, List.of());
        }

        List<SysRoleVo> roles = sysRoleMapper
                .selectByCondition(query, query.getOffset(), query.getPageSize())
                .stream()
                .map(this::toVo)
                .toList();
        return new PageResult<>(query.getPageNum(), query.getPageSize(), total, roles);
    }

    @Override
    public SysRoleVo getRole(Long id) {
        SysRoleVo role = toVo(getRequiredRole(id));
        role.setPermissionIds(sysRoleMapper.selectPermissionIdsByRoleId(id));
        return role;
    }

    /**
     * 新增前主动检查角色编码，数据库唯一约束作为并发场景的最终保障。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createRole(SysRoleCreateReq req) {
        String roleCode = req.getRoleCode().trim();
        if (sysRoleMapper.selectByCode(roleCode) != null) {
            throw BusinessException.of(CommonCode.ROLE_CODE_EXISTS);
        }

        SysRoleEntity role = new SysRoleEntity();
        BeanUtils.copyProperties(req, role);
        role.setRoleCode(roleCode);
        role.setRoleName(req.getRoleName().trim());
        if (!StringUtils.hasText(role.getStatus())) {
            role.setStatus(STATUS_ACTIVE);
        }

        try {
            if (sysRoleMapper.insert(role) != 1) {
                throw BusinessException.of(CommonCode.ROLE_OPERATION_FAILED, "新增角色失败");
            }
        } catch (DuplicateKeyException exception) {
            throw BusinessException.of(CommonCode.ROLE_CODE_EXISTS);
        }

        // 角色资料与初始权限关系一起提交，保证新增结果完整。
        if (req.getPermissionIds() != null) {
            replaceRolePermissions(role.getId(), req.getPermissionIds());
        }
        return role.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRole(Long id, SysRoleUpdateReq req) {
        getRequiredRole(id);
        if (!req.hasAnyField()) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "至少传入一个需要修改的角色字段");
        }
        validateRequiredText(req.getRoleCode(), "角色编码不能为空");
        validateRequiredText(req.getRoleName(), "角色名称不能为空");

        SysRoleEntity role = new SysRoleEntity();
        BeanUtils.copyProperties(req, role);
        role.setId(id);

        if (req.getRoleCode() != null) {
            String roleCode = req.getRoleCode().trim();
            SysRoleEntity sameCodeRole = sysRoleMapper.selectByCode(roleCode);
            if (sameCodeRole != null && !id.equals(sameCodeRole.getId())) {
                throw BusinessException.of(CommonCode.ROLE_CODE_EXISTS);
            }
            role.setRoleCode(roleCode);
        }
        if (req.getRoleName() != null) {
            role.setRoleName(req.getRoleName().trim());
        }

        try {
            if (sysRoleMapper.updateById(role) != 1) {
                throw BusinessException.of(CommonCode.ROLE_OPERATION_FAILED, "修改角色失败");
            }
        } catch (DuplicateKeyException exception) {
            throw BusinessException.of(CommonCode.ROLE_CODE_EXISTS);
        }

        if (req.getPermissionIds() != null) {
            replaceRolePermissions(id, req.getPermissionIds());
        }

        // 角色资料或权限集合变化都可能改变鉴权结果，修改成功后清理关联用户缓存。
        userAccessService.evictRoleUsersAccessCache(id);
    }

    /**
     * 角色仍有关联数据时拒绝删除，避免关系表留下无法使用的角色 ID。
     */
    @Override
    public void deleteRole(Long id) {
        getRequiredRole(id);
        if (sysRoleMapper.countUserRelations(id) > 0) {
            throw BusinessException.of(CommonCode.ROLE_IN_USE, "角色已分配给用户，不能删除");
        }
        if (sysRoleMapper.countPermissionRelations(id) > 0) {
            throw BusinessException.of(CommonCode.ROLE_IN_USE, "角色仍绑定权限，不能删除");
        }
        if (sysRoleMapper.deleteById(id) != 1) {
            throw BusinessException.of(CommonCode.ROLE_OPERATION_FAILED, "删除角色失败");
        }
    }

    /** 查询角色当前权限，供 RESTful 子资源接口独立回显。 */
    @Override
    public List<Long> getRolePermissionIds(Long id) {
        getRequiredRole(id);
        return sysRoleMapper.selectPermissionIdsByRoleId(id);
    }

    /** 独立保存角色权限，并清理拥有该角色的用户权限缓存。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignRolePermissions(Long id, List<Long> permissionIds) {
        getRequiredRole(id);
        replaceRolePermissions(id, permissionIds);
        userAccessService.evictRoleUsersAccessCache(id);
    }

    /** 用完整权限集合替换角色原有权限；空集合代表清空。 */
    private void replaceRolePermissions(Long roleId, List<Long> requestedPermissionIds) {
        List<Long> permissionIds = normalizeIds(requestedPermissionIds);
        if (!permissionIds.isEmpty()
                && sysRoleMapper.countPermissionsByIds(permissionIds) != permissionIds.size()) {
            throw BusinessException.of(CommonCode.PERMISSION_NOT_FOUND, "包含不存在的权限，无法分配");
        }

        sysRoleMapper.deleteRolePermissions(roleId);
        if (!permissionIds.isEmpty()
                && sysRoleMapper.insertRolePermissions(roleId, permissionIds) != permissionIds.size()) {
            throw BusinessException.of(CommonCode.ROLE_OPERATION_FAILED, "角色权限保存失败");
        }
    }

    /** 去重并校验权限 ID，避免联合唯一键冲突。 */
    private List<Long> normalizeIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        if (ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "权限ID必须大于0");
        }
        return new ArrayList<>(new LinkedHashSet<>(ids));
    }

    /** 查询必须存在的角色，不存在时返回明确的业务错误。 */
    private SysRoleEntity getRequiredRole(Long id) {
        SysRoleEntity role = sysRoleMapper.selectById(id);
        if (role == null) {
            throw BusinessException.of(CommonCode.ROLE_NOT_FOUND);
        }
        return role;
    }

    /** 更新请求传入编码或名称时，不允许只传空白字符。 */
    private void validateRequiredText(String value, String message) {
        if (value != null && !StringUtils.hasText(value)) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, message);
        }
    }

    /** 将数据库实体转换为对外响应对象。 */
    private SysRoleVo toVo(SysRoleEntity role) {
        SysRoleVo roleVo = new SysRoleVo();
        BeanUtils.copyProperties(role, roleVo);
        return roleVo;
    }
}
