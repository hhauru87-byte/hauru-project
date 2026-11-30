package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

import java.util.Map;

/**
 * 创作空间动态工具调试请求。
 *
 * @author lzh
 */
@Data
public class StudioToolDebugReq {

    private Map<String, Object> params;
    private StudioToolSaveReq tool;
}
