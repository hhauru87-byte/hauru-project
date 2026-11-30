package com.lzh.mcp.models.users.service;

import com.lzh.mcp.models.rbac.pojo.dto.CodeListReq;
import com.lzh.mcp.models.users.pojo.dto.LoginReq;
import com.lzh.mcp.models.users.pojo.dto.UserSaveReq;
import com.lzh.mcp.models.users.pojo.vo.LoginRes;
import com.lzh.mcp.models.users.pojo.vo.UserRes;

import java.util.List;

/**
 * MCP 用户业务接口。
 *
 * @author lzh
 */
public interface McpUserService {

    /**
     * 管理后台登录。
     *
     * @param req 登录请求
     * @return 登录响应
     */
    LoginRes login(LoginReq req);

    /**
     * 查询用户列表。
     *
     * @return 用户列表
     */
    List<UserRes> listUsers();

    /**
     * 创建用户。
     *
     * @param req 用户保存请求
     * @return 用户响应
     */
    UserRes createUser(UserSaveReq req);

    /**
     * 修改用户。
     *
     * @param id  用户ID
     * @param req 用户保存请求
     * @return 用户响应
     */
    UserRes updateUser(Long id, UserSaveReq req);

    /**
     * 删除用户。
     *
     * @param id 用户ID
     */
    void deleteUser(Long id);

    /**
     * 替换用户角色。
     *
     * @param userId 用户ID
     * @param req    角色编码列表请求
     */
    void replaceUserRoles(Long userId, CodeListReq req);
}
