package com.lzh.mcp.models.mcp.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * 动态工具实体，对应 mcp_dynamic_tool 表。
 *
 * @author lzh
 */
@Data
public class McpDynamicToolEntity {

    private Long id;
    private String toolName;
    private String toolDescription;
    private String inputSchema;
    private String groovyScript;
    private String linkedRequestKeys;
    private String linkedDataSourceIds;
    private Long creatorId;
    private Integer isEnabled;
    private Integer publishStatus;
    private Date createTime;
    private Date updateTime;
}
