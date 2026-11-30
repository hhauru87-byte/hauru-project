package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

/**
 * 创作空间动态工具响应。
 *
 * @author lzh
 */
@Data
public class StudioToolRes {

    private Long id;
    private String toolName;
    private String toolDescription;
    private String inputSchema;
    private String groovyScript;
    private String linkedRequestKeys;
    private String linkedDataSourceIds;
    private Long creatorId;
    private Integer enabled;
    private Integer publishStatus;
}
