package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

import java.util.Map;

/**
 * 创作空间 Prompt 预览请求。
 *
 * @author lzh
 */
@Data
public class StudioPromptDebugReq {

    private Map<String, Object> arguments;
    private StudioPromptSaveReq prompt;
}
