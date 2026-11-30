package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

import java.util.Date;

/**
 * MCP Token 保存请求。
 *
 * @author lzh
 */
@Data
public class TokenSaveReq {

    private Long userId;
    private String tokenName;
    private String permissions;
    private Date expireTime;
    private Integer isActive;
}
