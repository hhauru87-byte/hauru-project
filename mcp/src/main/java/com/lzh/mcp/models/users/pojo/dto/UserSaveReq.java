package com.lzh.mcp.models.users.pojo.dto;

import lombok.Data;

/**
 * 用户保存请求。
 *
 * @author lzh
 */
@Data
public class UserSaveReq {

    private String username;
    private String password;
    private String displayName;
    private Integer isEnabled;
}
