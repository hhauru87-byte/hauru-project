package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

/**
 * 创作空间 API 调试响应。
 *
 * @author lzh
 */
@Data
public class StudioApiDebugRes {

    private Boolean success;
    private Object result;
    private String errorMessage;
    private Long durationMs;
}
