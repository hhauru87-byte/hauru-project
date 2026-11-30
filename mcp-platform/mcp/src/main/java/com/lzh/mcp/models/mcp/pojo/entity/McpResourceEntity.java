package com.lzh.mcp.models.mcp.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * MCP Resource 实体，对应 mcp_resource 表。
 *
 * @author lzh
 */
@Data
public class McpResourceEntity {

    private Long id;
    private String resourceUri;
    private String name;
    private String description;
    private String mimeType;
    private String objectKey;
    private String fileName;
    private Long fileSize;
    private Long creatorId;
    private String contentText;
    private Integer isEnabled;
    private Integer publishStatus;
    private Date createTime;
    private Date updateTime;
}
