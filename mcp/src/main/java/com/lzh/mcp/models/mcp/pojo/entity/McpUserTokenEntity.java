package com.lzh.mcp.models.mcp.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * MCP Token 实体，对应 mcp_user_token 表。
 *
 * @author lzh
 */
@Data
public class McpUserTokenEntity {

    private Long id;
    private Long userId;
    private String tokenName;
    private String tokenHash;
    private String tokenPrefix;
    private String permissions;
    private Date expireTime;
    private Date lastUsedTime;
    private String lastUsedIp;
    private Integer isActive;
    private Date createTime;
    private Date updateTime;
}
