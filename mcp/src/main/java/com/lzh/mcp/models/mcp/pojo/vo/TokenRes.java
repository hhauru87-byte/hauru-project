package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

import java.util.Date;

/**
 * MCP Token 列表响应。
 *
 * @author lzh
 */
@Data
public class TokenRes {

    private Long id;
    private Long userId;
    private String tokenName;
    private String tokenPrefix;
    private String permissions;
    private Date expireTime;
    private Date lastUsedTime;
    private String lastUsedIp;
    private Integer isActive;
    private Date createTime;
}
