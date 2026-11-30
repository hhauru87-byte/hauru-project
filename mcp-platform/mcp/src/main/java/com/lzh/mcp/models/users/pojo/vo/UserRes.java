package com.lzh.mcp.models.users.pojo.vo;

import lombok.Data;

import java.util.Date;

/**
 * 用户列表响应。
 *
 * @author lzh
 */
@Data
public class UserRes {

    private Long id;
    private String username;
    private String displayName;
    private Integer isEnabled;
    private Date createTime;
    private Date updateTime;
}
