package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

import java.util.Date;

/**
 * Prompt 模板列表响应。
 *
 * @author lzh
 */
@Data
public class PromptTemplateRes {

    private Long id;
    private String promptName;
    private String title;
    private String description;
    private String templateContent;
    private String argumentsSchema;
    private String linkedToolNames;
    private Long creatorId;
    private Integer enabled;
    private Integer isEnabled;
    private Integer publishStatus;
    private Integer likeCount;
    private Boolean liked;
    private String likeTargetType;
    private String likeTargetKey;
    private Date createTime;
    private Date updateTime;
}
