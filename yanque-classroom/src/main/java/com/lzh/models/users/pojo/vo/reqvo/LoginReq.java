package com.lzh.models.users.pojo.vo.reqvo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 登录请求参数。
 */
@Data
public class LoginReq {

    /** 登录用户名；不能为空。 */
    @NotBlank(message = "用户名不能为空")
    private String username;

    /** 登录密码；不能为空。 */
    @NotBlank(message = "密码不能为空")
    private String password;
}
