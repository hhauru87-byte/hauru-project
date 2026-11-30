package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

/**
 * 创作空间动态工具保存请求。
 *
 * @author lzh
 */
@Data
public class StudioToolSaveReq {

    private String toolName;
    private String toolDescription;
    private String inputSchema;
    private String groovyScript;
    private String linkedRequestKeys;
    private String linkedDataSourceIds;
    private Integer enabled;
    private Integer publishStatus;
}
