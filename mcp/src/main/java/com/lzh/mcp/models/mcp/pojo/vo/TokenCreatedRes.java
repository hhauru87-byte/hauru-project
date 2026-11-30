package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

/**
 * MCP Token 创建响应。
 *
 * @author lzh
 */
@Data
public class TokenCreatedRes {

    private TokenRes token;
    private String rawToken;
}
