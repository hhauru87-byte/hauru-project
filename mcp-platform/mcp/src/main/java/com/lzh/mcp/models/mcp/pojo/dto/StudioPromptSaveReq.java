package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

/**
 * 创作空间 Prompt 保存请求。
 *
 * @author lzh
 */
@Data
public class StudioPromptSaveReq {

    private String promptName;
    private String title;
    private String description;
    private String argumentsSchema;
    private String templateContent;
    private String linkedToolNames;
    private Integer enabled;
    private Integer publishStatus;
}
