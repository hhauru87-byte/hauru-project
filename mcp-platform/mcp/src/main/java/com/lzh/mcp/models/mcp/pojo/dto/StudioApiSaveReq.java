package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

/**
 * 创作空间 API 保存请求。
 *
 * @author lzh
 */
@Data
public class StudioApiSaveReq {

    private String requestId;
    private String configKey;
    private String name;
    private String type;
    private String method;
    private String url;
    private String headers;
    private String bodyTemplate;
    private String paramsDefault;
    private Integer connectTimeoutMs;
    private Integer readTimeoutMs;
    private String serviceName;
    private String methodName;
    private String argsSchema;
    private Integer isEnabled;
    private Integer rateLimitPerMinute;
    private Integer publishStatus;
    private String description;
    private String category;
}
