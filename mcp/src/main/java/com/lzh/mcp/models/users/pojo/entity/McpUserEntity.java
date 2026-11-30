package com.lzh.mcp.models.users.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * MCP 用户实体，对应 mcp_user 表。
 *
 * @author lzh
 */
@Data
public class McpUserEntity {

    private Long id;
    private String username;
    private String passwordHash;
    private String displayName;
    private Integer isEnabled;
    private Date createTime;
    private Date updateTime;
}
