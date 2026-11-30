package com.lzh.mcp.models.users.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 管理后台登录请求。
 *
 * @author lzh
 */
@Data
public class LoginReq {

    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;
}
