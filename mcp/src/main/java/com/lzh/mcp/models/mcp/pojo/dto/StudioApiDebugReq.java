package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

import java.util.Map;

/**
 * 创作空间 API 调试请求。
 *
 * @author lzh
 */
@Data
public class StudioApiDebugReq {

    private Map<String, Object> params;
}
