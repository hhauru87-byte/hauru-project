package com.lzh.models.users.pojo.vo.reqvo;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;

import java.util.List;

/**
 * 新增用户请求。
 */
@Data
public class SysUserCreateReq {

    /** 登录用户名，在系统中必须唯一。 */
    @NotBlank(message = "用户名不能为空")
    private String username;

    /** 登录密码；当前项目沿用参考实现的明文存储方式。 */
    @NotBlank(message = "密码不能为空")
    private String password;

    /** 页面展示昵称。 */
    private String nickname;

    /** 用户真实姓名。 */
    private String realName;

    /** 手机号。 */
    private String phone;

    /** 邮箱；不为空时必须符合邮箱格式。 */
    @Email(message = "邮箱格式不正确")
    private String email;

    /** 飞书 union_id。 */
    private String unionId;

    /** 用户状态；不传时业务层默认设置为 ACTIVE。 */
    @Pattern(regexp = "ACTIVE|INACTIVE", message = "用户状态只能是ACTIVE或INACTIVE")
    private String status;

    /** 新用户初始角色；空数组表示创建一个暂未授权的账号。 */
    private List<Long> roleIds;
}
