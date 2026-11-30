package com.lzh.models.users.pojo.vo.resvo;

import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 返回给前端的用户信息对象，与数据库实体分开，避免直接暴露持久化对象。
 */
@Data
public class SysUserVo {
    /** 用户 ID。 */
    private Long id;
    /** 登录用户名。 */
    private String username;
    /** 密码字段；Service 返回前会将其清空。 */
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
    /** 用户状态。 */
    private String status;
    /** 用户当前拥有的角色 ID，仅用户详情接口返回完整数据。 */
    private List<Long> roleIds;
    /** 用户角色名称摘要，供用户列表直接展示。 */
    private String roleNames;
    /** 创建时间。 */
    private Date createdAt;
    /** 最后更新时间。 */
    private Date updatedAt;
}
