package com.lzh.mcp.models.rbac.service;

import com.lzh.mcp.models.rbac.pojo.dto.CodeListReq;
import com.lzh.mcp.models.rbac.pojo.dto.RoleSaveReq;
import com.lzh.mcp.models.rbac.pojo.vo.RolePromptRes;
import com.lzh.mcp.models.rbac.pojo.vo.RoleRes;
import com.lzh.mcp.models.rbac.pojo.vo.RoleResourceRes;
import com.lzh.mcp.models.rbac.pojo.vo.RoleToolRes;
import com.lzh.mcp.models.rbac.pojo.vo.UserRoleRes;

import java.util.List;

/**
 * MCP 角色和权限业务接口。
 *
 * @author lzh
 */
public interface McpRoleService {

    /**
     * 查询角色列表。
     *
     * @return 角色列表
     */
    List<RoleRes> listRoles();

    /**
     * 创建角色。
     *
     * @param req 角色保存请求
     * @return 角色响应
     */
    RoleRes createRole(RoleSaveReq req);

    /**
     * 修改角色。
     *
     * @param roleCode 角色编码
     * @param req      角色保存请求
     * @return 角色响应
     */
    RoleRes updateRole(String roleCode, RoleSaveReq req);

    /**
     * 删除角色。
     *
     * @param roleCode 角色编码
     */
    void deleteRole(String roleCode);

    /**
     * 查询用户角色关系。
     *
     * @return 用户角色关系列表
     */
    List<UserRoleRes> listUserRoleRelations();

    /**
     * 查询角色工具权限。
     *
     * @return 角色工具权限列表
     */
    List<RoleToolRes> listRoleTools();

    /**
     * 查询角色 Prompt 权限。
     *
     * @return 角色 Prompt 权限列表
     */
    List<RolePromptRes> listRolePrompts();

    /**
     * 查询角色 Resource 权限。
     *
     * @return 角色 Resource 权限列表
     */
    List<RoleResourceRes> listRoleResources();

    /**
     * 替换角色工具权限。
     *
     * @param roleCode 角色编码
     * @param req      工具编码列表请求
     */
    void replaceRoleTools(String roleCode, CodeListReq req);

    /**
     * 替换角色 Prompt 权限。
     *
     * @param roleCode 角色编码
     * @param req      Prompt 编码列表请求
     */
    void replaceRolePrompts(String roleCode, CodeListReq req);

    /**
     * 替换角色 Resource 权限。
     *
     * @param roleCode 角色编码
     * @param req      Resource URI 列表请求
     */
    void replaceRoleResources(String roleCode, CodeListReq req);
}
