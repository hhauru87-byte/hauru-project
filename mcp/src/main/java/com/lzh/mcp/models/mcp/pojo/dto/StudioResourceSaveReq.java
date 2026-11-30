package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

/**
 * 创作空间 Resource 保存请求。
 *
 * @author lzh
 */
@Data
public class StudioResourceSaveReq {

    private String resourceUri;
    private String name;
    private String description;
    private String mimeType;
    private String objectKey;
    private String fileName;
    private Long fileSize;
    private Integer enabled;
    private Integer publishStatus;
}
