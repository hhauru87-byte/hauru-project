package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Map;

/**
 * 创作空间未保存 API 调试请求。
 *
 * @author lzh
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class StudioApiTemporaryDebugReq extends StudioApiSaveReq {

    private Map<String, Object> params;
}
