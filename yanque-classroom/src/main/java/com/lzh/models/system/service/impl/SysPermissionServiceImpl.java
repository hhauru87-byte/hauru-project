package com.lzh.models.system.service.impl;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.system.mapper.SysPermissionMapper;
import com.lzh.models.system.pojo.entity.SysPermissionEntity;
import com.lzh.models.system.pojo.vo.reqvo.SysPermissionCreateReq;
import com.lzh.models.system.pojo.vo.reqvo.SysPermissionQueryReq;
import com.lzh.models.system.pojo.vo.reqvo.SysPermissionUpdateReq;
import com.lzh.models.system.pojo.vo.resvo.SysPermissionVo;
import com.lzh.models.system.service.SysPermissionService;
import com.lzh.models.system.service.UserAccessService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 系统权限业务实现，负责权限编码唯一性和权限树结构校验。
 */
@Service
public class SysPermissionServiceImpl implements SysPermissionService {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final long ROOT_PERMISSION_ID = 0L;

    private final SysPermissionMapper sysPermissionMapper;
    private final UserAccessService userAccessService;

    public SysPermissionServiceImpl(SysPermissionMapper sysPermissionMapper,
                                    UserAccessService userAccessService) {
        this.sysPermissionMapper = sysPermissionMapper;
        this.userAccessService = userAccessService;
    }

    @Override
    public PageResult<SysPermissionVo> queryPermissions(SysPermissionQueryReq query) {
        long total = sysPermissionMapper.countByCondition(query);
        if (total == 0) {
            return new PageResult<>(query.getPageNum(), query.getPageSize(), 0L, List.of());
        }

        List<SysPermissionVo> permissions = sysPermissionMapper
                .selectByCondition(query, query.getOffset(), query.getPageSize())
                .stream()
                .map(this::toVo)
                .toList();
        return new PageResult<>(query.getPageNum(), query.getPageSize(), total, permissions);
    }

    @Override
    public SysPermissionVo getPermission(Long id) {
        return toVo(getRequiredPermission(id));
    }

    /**
     * 新增权限前校验编码唯一，并确认父权限真实存在且层级没有异常循环。
     */
    @Override
    public Long createPermission(SysPermissionCreateReq req) {
        String permissionCode = req.getPermissionCode().trim();
        if (sysPermissionMapper.selectByCode(permissionCode) != null) {
            throw BusinessException.of(CommonCode.PERMISSION_CODE_EXISTS);
        }

        Long parentId = req.getParentId() == null ? ROOT_PERMISSION_ID : req.getParentId();
        validateParentChain(parentId, null);

        SysPermissionEntity permission = new SysPermissionEntity();
        BeanUtils.copyProperties(req, permission);
        permission.setParentId(parentId);
        permission.setPermissionCode(permissionCode);
        permission.setPermissionName(req.getPermissionName().trim());
        permission.setPermissionType(req.getPermissionType().trim());
        if (!StringUtils.hasText(permission.getStatus())) {
            permission.setStatus(STATUS_ACTIVE);
        }
        if (permission.getSortNum() == null) {
            permission.setSortNum(0);
        }

        try {
            if (sysPermissionMapper.insert(permission) != 1) {
                throw BusinessException.of(CommonCode.PERMISSION_OPERATION_FAILED, "新增权限失败");
            }
        } catch (DuplicateKeyException exception) {
            throw BusinessException.of(CommonCode.PERMISSION_CODE_EXISTS);
        }
        return permission.getId();
    }

    @Override
    public void updatePermission(Long id, SysPermissionUpdateReq req) {
        getRequiredPermission(id);
        if (!req.hasAnyField()) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "至少传入一个需要修改的权限字段");
        }
        validateRequiredText(req.getPermissionCode(), "权限编码不能为空");
        validateRequiredText(req.getPermissionName(), "权限名称不能为空");

        if (req.getParentId() != null) {
            validateParentChain(req.getParentId(), id);
        }

        SysPermissionEntity permission = new SysPermissionEntity();
        BeanUtils.copyProperties(req, permission);
        permission.setId(id);

        if (req.getPermissionCode() != null) {
            String permissionCode = req.getPermissionCode().trim();
            SysPermissionEntity sameCodePermission = sysPermissionMapper.selectByCode(permissionCode);
            if (sameCodePermission != null && !id.equals(sameCodePermission.getId())) {
                throw BusinessException.of(CommonCode.PERMISSION_CODE_EXISTS);
            }
            permission.setPermissionCode(permissionCode);
        }
        if (req.getPermissionName() != null) {
            permission.setPermissionName(req.getPermissionName().trim());
        }

        try {
            if (sysPermissionMapper.updateById(permission) != 1) {
                throw BusinessException.of(CommonCode.PERMISSION_OPERATION_FAILED, "修改权限失败");
            }
        } catch (DuplicateKeyException exception) {
            throw BusinessException.of(CommonCode.PERMISSION_CODE_EXISTS);
        }

        // 权限编码或启停状态可能改变鉴权结果，修改成功后立即清理关联用户缓存。
        userAccessService.evictPermissionUsersAccessCache(id);
    }

    /**
     * 权限存在子节点或仍被角色引用时拒绝删除，避免破坏权限树和角色授权关系。
     */
    @Override
    public void deletePermission(Long id) {
        getRequiredPermission(id);
        if (sysPermissionMapper.countChildren(id) > 0) {
            throw BusinessException.of(CommonCode.PERMISSION_HAS_CHILDREN);
        }
        if (sysPermissionMapper.countRoleRelations(id) > 0) {
            throw BusinessException.of(CommonCode.PERMISSION_IN_USE);
        }
        if (sysPermissionMapper.deleteById(id) != 1) {
            throw BusinessException.of(CommonCode.PERMISSION_OPERATION_FAILED, "删除权限失败");
        }
    }

    /**
     * 沿父节点向根节点检查，确保父权限存在，并阻止把节点移动到自身或自身后代下。
     */
    private void validateParentChain(Long parentId, Long currentPermissionId) {
        if (parentId == null || parentId == ROOT_PERMISSION_ID) {
            return;
        }

        Set<Long> visitedIds = new HashSet<>();
        Long cursor = parentId;
        while (cursor != null && cursor != ROOT_PERMISSION_ID) {
            if (currentPermissionId != null && currentPermissionId.equals(cursor)) {
                throw BusinessException.of(CommonCode.PERMISSION_PARENT_INVALID,
                        "不能将权限设置到自身或自身子节点下");
            }
            if (!visitedIds.add(cursor)) {
                throw BusinessException.of(CommonCode.PERMISSION_PARENT_INVALID,
                        "权限层级存在循环引用");
            }

            SysPermissionEntity parent = sysPermissionMapper.selectById(cursor);
            if (parent == null) {
                throw BusinessException.of(CommonCode.PERMISSION_PARENT_INVALID,
                        "父权限不存在");
            }
            cursor = parent.getParentId();
        }
    }

    /** 查询必须存在的权限。 */
    private SysPermissionEntity getRequiredPermission(Long id) {
        SysPermissionEntity permission = sysPermissionMapper.selectById(id);
        if (permission == null) {
            throw BusinessException.of(CommonCode.PERMISSION_NOT_FOUND);
        }
        return permission;
    }

    /** 更新请求传入编码或名称时，不允许只传空白字符。 */
    private void validateRequiredText(String value, String message) {
        if (value != null && !StringUtils.hasText(value)) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, message);
        }
    }

    /** 将数据库实体转换为对外响应对象。 */
    private SysPermissionVo toVo(SysPermissionEntity permission) {
        SysPermissionVo permissionVo = new SysPermissionVo();
        BeanUtils.copyProperties(permission, permissionVo);
        return permissionVo;
    }
}
