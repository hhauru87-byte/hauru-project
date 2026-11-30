package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

import java.util.Date;

/**
 * Resource 列表响应。
 *
 * @author lzh
 */
@Data
public class ResourceRes {

    private Long id;
    private String resourceUri;
    private String resourceName;
    private String name;
    private String description;
    private String contentType;
    private String mimeType;
    private String objectKey;
    private String fileName;
    private Long fileSize;
    private Long creatorId;
    private Integer enabled;
    private Integer isEnabled;
    private Integer publishStatus;
    private Integer likeCount;
    private Boolean liked;
    private String likeTargetType;
    private String likeTargetKey;
    private Date createTime;
    private Date updateTime;
}
