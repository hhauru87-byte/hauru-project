package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

/**
 * Token 工具选择明细请求。
 *
 * @author lzh
 */
@Data
public class TokenToolSelectionItemReq {

    private String toolName;
    private String toolType;
    private Integer enabled;
}
