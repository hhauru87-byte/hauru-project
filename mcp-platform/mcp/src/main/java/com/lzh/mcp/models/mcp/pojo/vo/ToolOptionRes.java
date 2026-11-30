package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

/**
 * MCP 工具选项响应。
 *
 * @author lzh
 */
@Data
public class ToolOptionRes {

    private String toolName;
    private String toolType;
    private String description;
    private String inputSchema;
    private Integer likeCount;
    private Boolean liked;
    private String likeTargetType;
    private String likeTargetKey;
}
