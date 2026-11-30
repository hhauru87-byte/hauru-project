package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

/**
 * Token 工具选择响应。
 *
 * @author lzh
 */
@Data
public class TokenToolSelectionRes {

    private Long id;
    private Long tokenId;
    private String toolName;
    private String toolType;
    private Integer enabled;
}
