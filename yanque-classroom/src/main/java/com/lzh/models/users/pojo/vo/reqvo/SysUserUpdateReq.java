package com.lzh.models.users.pojo.vo.reqvo;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;

/**
 * 修改用户请求。
 *
 * <p>所有字段都是可选的，只更新实际传入的字段。
 */
@Data
public class SysUserUpdateReq {

    /** 新登录用户名；传入时不能为空白字符串。 */
    @Pattern(regexp = "\\S+", message = "用户名不能为空")
    private String username;

    /** 新登录密码；传入时不能为空白字符串。 */
    @Pattern(regexp = "\\S+", message = "密码不能为空")
    private String password;

    private String nickname;
    private String realName;
    private String phone;

    /** 新邮箱；传入时必须符合邮箱格式。 */
    @Email(message = "邮箱格式不正确")
    private String email;

    private String unionId;

    /** 新用户状态。 */
    @Pattern(regexp = "ACTIVE|INACTIVE", message = "用户状态只能是ACTIVE或INACTIVE")
    private String status;

    /** 用户修改后的完整角色集合；不传表示不调整角色，空数组表示清空角色。 */
    private List<Long> roleIds;

    /**
     * 判断请求中是否至少提供了一个可修改字段。
     */
    public boolean hasAnyField() {
        return username != null || password != null || nickname != null
                || realName != null || phone != null || email != null
                || unionId != null || status != null || roleIds != null;
    }
}
