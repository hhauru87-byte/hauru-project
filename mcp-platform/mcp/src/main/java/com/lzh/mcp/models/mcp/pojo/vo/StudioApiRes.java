package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

import java.util.Date;

/**
 * 创作空间 API 响应。
 *
 * @author lzh
 */
@Data
public class StudioApiRes {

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
    private Integer likeCount;
    private Boolean liked;
    private String likeTargetType;
    private String likeTargetKey;
    private Date createTime;
    private Date updateTime;
}
