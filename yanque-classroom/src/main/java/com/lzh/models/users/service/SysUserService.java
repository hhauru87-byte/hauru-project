package com.lzh.models.users.service;

import com.lzh.models.users.pojo.vo.reqvo.LoginReq;
import com.lzh.models.users.pojo.vo.reqvo.SysUserCreateReq;
import com.lzh.models.users.pojo.vo.reqvo.SysUserQueryReq;
import com.lzh.models.users.pojo.vo.reqvo.SysUserUpdateReq;
import com.lzh.models.users.pojo.vo.resvo.LoginRes;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import com.lzh.models.users.pojo.vo.resvo.SysUserVo;

import java.util.List;

/**
 * 系统用户业务接口，定义 Controller 可以调用的用户相关能力。
 */
public interface SysUserService {

    /**
     * 校验账号、生成登录凭证，并将凭证保存到 Redis。
     */
    LoginRes login(LoginReq req);

    /**
     * 按条件分页查询用户。
     */
    PageResult<SysUserVo> querySystemUserPage(SysUserQueryReq query);

    /**
     * 根据用户 ID 查询用户信息。
     */
    SysUserVo getByUid(Long id);

    /**
     * 新增用户。
     *
     * @return 新增用户的主键 ID
     */
    Long addSystemUser(SysUserCreateReq req);

    /**
     * 修改用户；请求中没有提供的字段保持原值。
     */
    void modifySystemUser(Long id, SysUserUpdateReq req);

    /**
     * 删除用户并清理其登录状态。
     */
    void removeSystemUser(Long id);

    /** 查询用户当前拥有的角色 ID。 */
    List<Long> getUserRoleIds(Long id);

    /** 使用完整角色集合替换用户原有角色。 */
    void assignUserRoles(Long id, List<Long> roleIds);
}
