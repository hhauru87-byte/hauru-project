package com.lzh.mcp.models.mcp.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * Prompt 模板实体，对应 mcp_prompt_template 表。
 *
 * @author lzh
 */
@Data
public class McpPromptTemplateEntity {

    private Long id;
    private String promptName;
    private String title;
    private String description;
    private String argumentsSchema;
    private String templateContent;
    private String linkedToolNames;
    private Long creatorId;
    private Integer isEnabled;
    private Integer publishStatus;
    private Date createTime;
    private Date updateTime;
}
