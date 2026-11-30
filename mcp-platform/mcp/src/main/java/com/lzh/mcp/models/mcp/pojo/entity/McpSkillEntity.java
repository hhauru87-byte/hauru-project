package com.lzh.mcp.models.mcp.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * MCP Skill 实体，对应 mcp_skill 表。
 *
 * @author lzh
 */
@Data
public class McpSkillEntity {

    private Long id;
    private String skillCode;
    private String name;
    private String description;
    private String category;
    private String objectKey;
    private String fileName;
    private Long fileSize;
    private Long creatorId;
    private Integer isEnabled;
    private Integer publishStatus;
    private Date createTime;
    private Date updateTime;
}
