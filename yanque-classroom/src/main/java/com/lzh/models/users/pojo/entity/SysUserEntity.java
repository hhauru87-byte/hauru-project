package com.lzh.models.users.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * 系统用户实体，对应 sys_user 表。
 */
@Data
public class SysUserEntity {
    /** 用户 ID，对应 sys_user.id。 */
    private Long id;
    /** 登录用户名。 */
    private String username;
    /** 登录密码；当前参考项目为明文存储。 */
    private String password;
    /** 页面展示昵称。 */
    private String nickname;
    /** 用户真实姓名。 */
    private String realName;
    /** 手机号。 */
    private String phone;
    /** 邮箱。 */
    private String email;
    /** 飞书 union_id。 */
    private String unionId;
    /** 用户状态，ACTIVE 表示启用，INACTIVE 表示禁用。 */
    private String status;
    /** 关联角色名称摘要，由用户查询 SQL 计算，不对应 sys_user 实体列。 */
    private String roleNames;
    /** 创建时间。 */
    private Date createdAt;
    /** 最后更新时间。 */
    private Date updatedAt;
}
