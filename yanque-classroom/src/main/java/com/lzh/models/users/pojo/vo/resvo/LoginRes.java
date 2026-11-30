package com.lzh.models.users.pojo.vo.resvo;

import lombok.Data;

/**
 * 登录响应对象。
 */
@Data
public class LoginRes {
    /** JWT Token，后续请求放在 Authorization 请求头中。 */
    private String token;
    /** 请求签名密钥，前端用它生成 X-Sign。 */
    private String signSecret;
}
