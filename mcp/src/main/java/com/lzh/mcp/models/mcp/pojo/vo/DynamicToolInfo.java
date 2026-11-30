package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

/**
 * MCP 运行时动态工具信息。
 *
 * @author lzh
 */
@Data
public class DynamicToolInfo {

    private String name;
    private String description;
    private String inputSchema;
}
