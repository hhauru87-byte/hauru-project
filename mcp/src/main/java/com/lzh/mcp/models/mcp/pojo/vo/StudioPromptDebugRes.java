package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

/**
 * Prompt 预览响应。
 *
 * @author lzh
 */
@Data
public class StudioPromptDebugRes {

    private Boolean success;
    private String renderedContent;
    private String errorMessage;
    private Long durationMs;
}
