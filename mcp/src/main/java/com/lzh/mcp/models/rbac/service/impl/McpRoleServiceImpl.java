package com.lzh.mcp.models.rbac.service.impl;

import com.lzh.mcp.common.apires.CommonErrorCode;
import com.lzh.mcp.common.exception.BusinessException;
import com.lzh.mcp.common.security.AdminAccessService;
import com.lzh.mcp.models.rbac.mapper.McpRoleMapper;
import com.lzh.mcp.models.rbac.mapper.McpRolePromptMapper;
import com.lzh.mcp.models.rbac.mapper.McpRoleResourceMapper;
import com.lzh.mcp.models.rbac.mapper.McpRoleToolMapper;
import com.lzh.mcp.models.rbac.mapper.McpUserRoleMapper;
import com.lzh.mcp.models.rbac.pojo.dto.CodeListReq;
import com.lzh.mcp.models.rbac.pojo.dto.RoleSaveReq;
import com.lzh.mcp.models.rbac.pojo.entity.McpRoleEntity;
import com.lzh.mcp.models.rbac.pojo.entity.McpRolePromptEntity;
import com.lzh.mcp.models.rbac.pojo.entity.McpRoleResourceEntity;
import com.lzh.mcp.models.rbac.pojo.entity.McpRoleToolEntity;
import com.lzh.mcp.models.rbac.pojo.entity.McpUserRoleEntity;
import com.lzh.mcp.models.rbac.pojo.vo.RolePromptRes;
import com.lzh.mcp.models.rbac.pojo.vo.RoleRes;
import com.lzh.mcp.models.rbac.pojo.vo.RoleResourceRes;
import com.lzh.mcp.models.rbac.pojo.vo.RoleToolRes;
import com.lzh.mcp.models.rbac.pojo.vo.UserRoleRes;
import com.lzh.mcp.models.rbac.service.McpRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * MCP 角色和权限业务实现类。
 *
 * @author lzh
 */
@Service
public class McpRoleServiceImpl implements McpRoleService {

    @Autowired
    private McpRoleMapper roleMapper;

    @Autowired
    private McpUserRoleMapper userRoleMapper;

    @Autowired
    private McpRoleToolMapper roleToolMapper;

    @Autowired
    private McpRolePromptMapper rolePromptMapper;

    @Autowired
    private McpRoleResourceMapper roleResourceMapper;

    @Autowired
    private AdminAccessService adminAccessService;

    /**
     * 查询角色列表。
     *
     * @return 角色列表
     */
    @Override
    public List<RoleRes> listRoles() {
        adminAccessService.requireCurrentUserSuperAdmin();

        // 1、查询角色实体列表。
        List<McpRoleEntity> entityList = roleMapper.selectAll();

        // 2、转换成前端响应列表。
        List<RoleRes> resList = new ArrayList<RoleRes>();
        for (McpRoleEntity entity : entityList) {
            resList.add(convertToRoleRes(entity));
        }
        return resList;
    }

    /**
     * 创建角色。
     *
     * @param req 角色保存请求
     * @return 角色响应
     */
    @Override
    public RoleRes createRole(RoleSaveReq req) {
        adminAccessService.requireCurrentUserSuperAdmin();

        // 1、校验角色保存请求。
        validateRoleSaveReq(req);

        // 2、校验角色编码不能重复。
        McpRoleEntity oldRole = roleMapper.selectByRoleCode(req.getRoleCode());
        if (oldRole != null) {
            BusinessException.of(400, "角色编码已存在");
        }

        // 3、保存角色。
        McpRoleEntity entity = new McpRoleEntity();
        entity.setRoleCode(req.getRoleCode().trim());
        entity.setRoleName(req.getRoleName().trim());
        entity.setDescription(req.getDescription());
        entity.setIsEnabled(req.getIsEnabled() == null ? 1 : req.getIsEnabled());
        roleMapper.insert(entity);
        return convertToRoleRes(roleMapper.selectByRoleCode(entity.getRoleCode()));
    }

    /**
     * 修改角色。
     *
     * @param roleCode 角色编码
     * @param req      角色保存请求
     * @return 角色响应
     */
    @Override
    public RoleRes updateRole(String roleCode, RoleSaveReq req) {
        adminAccessService.requireCurrentUserSuperAdmin();

        // 1、校验角色是否存在。
        McpRoleEntity oldRole = roleMapper.selectByRoleCode(roleCode);
        if (oldRole == null) {
            BusinessException.of(CommonErrorCode.NOT_FOUND);
        }

        // 2、校验保存请求。
        validateRoleSaveReq(req);

        // 3、保存修改，路径中的 roleCode 是真正要修改的角色。
        McpRoleEntity entity = new McpRoleEntity();
        entity.setRoleCode(roleCode);
        entity.setRoleName(req.getRoleName().trim());
        entity.setDescription(req.getDescription());
        entity.setIsEnabled(req.getIsEnabled() == null ? 1 : req.getIsEnabled());
        roleMapper.updateByRoleCode(entity);
        return convertToRoleRes(roleMapper.selectByRoleCode(roleCode));
    }

    /**
     * 删除角色。
     *
     * @param roleCode 角色编码
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRole(String roleCode) {
        adminAccessService.requireCurrentUserSuperAdmin();

        // 1、确认角色存在。
        checkRoleExists(roleCode);

        // 2、清理角色下的用户关系和能力授权关系。
        userRoleMapper.deleteByRoleCode(roleCode);
        roleToolMapper.deleteByRoleCode(roleCode);
        rolePromptMapper.deleteByRoleCode(roleCode);
        roleResourceMapper.deleteByRoleCode(roleCode);

        // 3、删除角色主表。
        roleMapper.deleteByRoleCode(roleCode);
    }

    /**
     * 查询用户角色关系。
     *
     * @return 用户角色关系列表
     */
    @Override
    public List<UserRoleRes> listUserRoleRelations() {
        adminAccessService.requireCurrentUserSuperAdmin();

        List<McpUserRoleEntity> entityList = userRoleMapper.selectAll();
        List<UserRoleRes> resList = new ArrayList<UserRoleRes>();
        for (McpUserRoleEntity entity : entityList) {
            UserRoleRes res = new UserRoleRes();
            res.setId(entity.getId());
            res.setUserId(entity.getUserId());
            res.setRoleCode(entity.getRoleCode());
            res.setCreateTime(entity.getCreateTime());
            resList.add(res);
        }
        return resList;
    }

    /**
     * 查询角色工具权限。
     *
     * @return 角色工具权限列表
     */
    @Override
    public List<RoleToolRes> listRoleTools() {
        adminAccessService.requireCurrentUserSuperAdmin();

        List<McpRoleToolEntity> entityList = roleToolMapper.selectAll();
        List<RoleToolRes> resList = new ArrayList<RoleToolRes>();
        for (McpRoleToolEntity entity : entityList) {
            RoleToolRes res = new RoleToolRes();
            res.setId(entity.getId());
            res.setRoleCode(entity.getRoleCode());
            res.setToolName(entity.getToolName());
            res.setCreateTime(entity.getCreateTime());
            resList.add(res);
        }
        return resList;
    }

    /**
     * 查询角色 Prompt 权限。
     *
     * @return 角色 Prompt 权限列表
     */
    @Override
    public List<RolePromptRes> listRolePrompts() {
        adminAccessService.requireCurrentUserSuperAdmin();

        List<McpRolePromptEntity> entityList = rolePromptMapper.selectAll();
        List<RolePromptRes> resList = new ArrayList<RolePromptRes>();
        for (McpRolePromptEntity entity : entityList) {
            RolePromptRes res = new RolePromptRes();
            res.setId(entity.getId());
            res.setRoleCode(entity.getRoleCode());
            res.setPromptName(entity.getPromptName());
            res.setCreateTime(entity.getCreateTime());
            resList.add(res);
        }
        return resList;
    }

    /**
     * 查询角色 Resource 权限。
     *
     * @return 角色 Resource 权限列表
     */
    @Override
    public List<RoleResourceRes> listRoleResources() {
        adminAccessService.requireCurrentUserSuperAdmin();

        List<McpRoleResourceEntity> entityList = roleResourceMapper.selectAll();
        List<RoleResourceRes> resList = new ArrayList<RoleResourceRes>();
        for (McpRoleResourceEntity entity : entityList) {
            RoleResourceRes res = new RoleResourceRes();
            res.setId(entity.getId());
            res.setRoleCode(entity.getRoleCode());
            res.setResourceUri(entity.getResourceUri());
            res.setCreateTime(entity.getCreateTime());
            resList.add(res);
        }
        return resList;
    }

    /**
     * 替换角色工具权限。
     *
     * @param roleCode 角色编码
     * @param req      工具编码列表请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceRoleTools(String roleCode, CodeListReq req) {
        adminAccessService.requireCurrentUserSuperAdmin();

        // 1、校验角色存在。
        checkRoleExists(roleCode);

        // 2、删除旧工具权限。
        roleToolMapper.deleteByRoleCode(roleCode);

        // 3、插入新工具权限。
        if (req == null || req.getCodes() == null) {
            return;
        }
        for (String toolName : req.getCodes()) {
            if (toolName != null && !toolName.trim().isEmpty()) {
                roleToolMapper.insert(roleCode, toolName.trim());
            }
        }
    }

    /**
     * 替换角色 Prompt 权限。
     *
     * @param roleCode 角色编码
     * @param req      Prompt 编码列表请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceRolePrompts(String roleCode, CodeListReq req) {
        adminAccessService.requireCurrentUserSuperAdmin();

        checkRoleExists(roleCode);
        rolePromptMapper.deleteByRoleCode(roleCode);
        if (req == null || req.getCodes() == null) {
            return;
        }
        for (String promptName : req.getCodes()) {
            if (promptName != null && !promptName.trim().isEmpty()) {
                rolePromptMapper.insert(roleCode, promptName.trim());
            }
        }
    }

    /**
     * 替换角色 Resource 权限。
     *
     * @param roleCode 角色编码
     * @param req      Resource URI 列表请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceRoleResources(String roleCode, CodeListReq req) {
        adminAccessService.requireCurrentUserSuperAdmin();

        checkRoleExists(roleCode);
        roleResourceMapper.deleteByRoleCode(roleCode);
        if (req == null || req.getCodes() == null) {
            return;
        }
        for (String resourceUri : req.getCodes()) {
            if (resourceUri != null && !resourceUri.trim().isEmpty()) {
                roleResourceMapper.insert(roleCode, resourceUri.trim());
            }
        }
    }

    /**
     * 校验角色保存请求。
     *
     * @param req 角色保存请求
     */
    private void validateRoleSaveReq(RoleSaveReq req) {
        if (req == null) {
            BusinessException.of(400, "角色请求不能为空");
        }
        if (req.getRoleCode() == null || req.getRoleCode().trim().isEmpty()) {
            BusinessException.of(400, "角色编码不能为空");
        }
        if (req.getRoleName() == null || req.getRoleName().trim().isEmpty()) {
            BusinessException.of(400, "角色名称不能为空");
        }
    }

    /**
     * 校验角色存在。
     *
     * @param roleCode 角色编码
     */
    private void checkRoleExists(String roleCode) {
        McpRoleEntity role = roleMapper.selectByRoleCode(roleCode);
        if (role == null) {
            BusinessException.of(CommonErrorCode.NOT_FOUND);
        }
    }

    /**
     * 把角色实体转换成角色响应。
     *
     * @param entity 角色实体
     * @return 角色响应
     */
    private RoleRes convertToRoleRes(McpRoleEntity entity) {
        RoleRes res = new RoleRes();
        res.setId(entity.getId());
        res.setRoleCode(entity.getRoleCode());
        res.setRoleName(entity.getRoleName());
        res.setDescription(entity.getDescription());
        res.setIsEnabled(entity.getIsEnabled());
        res.setCreateTime(entity.getCreateTime());
        res.setUpdateTime(entity.getUpdateTime());
        return res;
    }
}
