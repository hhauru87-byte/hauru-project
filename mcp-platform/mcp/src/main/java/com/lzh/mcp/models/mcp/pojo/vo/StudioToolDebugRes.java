package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

/**
 * 创作空间动态工具调试响应。
 *
 * @author lzh
 */
@Data
public class StudioToolDebugRes {

    private Boolean success;
    private Object result;
    private String errorMessage;
    private Long durationMs;
}
