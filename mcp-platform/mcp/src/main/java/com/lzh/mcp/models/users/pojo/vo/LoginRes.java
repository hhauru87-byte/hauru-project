package com.lzh.mcp.models.users.pojo.vo;

import lombok.Data;

import java.util.List;

/**
 * 管理后台登录响应。
 *
 * @author lzh
 */
@Data
public class LoginRes {

    private String token;
    private Long userId;
    private String username;
    private String displayName;
    private List<String> roleCodeList;
    private Boolean superAdmin;
}
