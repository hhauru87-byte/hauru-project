package com.lzh.mcp.models.mcp.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * API 请求配置实体，对应 mcp_request_config 表。
 *
 * @author lzh
 */
@Data
public class McpRequestConfigEntity {

    private Long id;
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
    private Long creatorId;
    private Integer isEnabled;
    private Integer rateLimitPerMinute;
    private Integer publishStatus;
    private String description;
    private String category;
    private Date createTime;
    private Date updateTime;
}
