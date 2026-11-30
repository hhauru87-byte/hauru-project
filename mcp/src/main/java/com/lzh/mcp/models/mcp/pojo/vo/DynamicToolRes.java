package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

import java.util.Date;

/**
 * 动态工具列表响应。
 *
 * @author lzh
 */
@Data
public class DynamicToolRes {

    private Long id;
    private String toolName;
    private String toolDescription;
    private String inputSchema;
    private String groovyScript;
    private String linkedRequestKeys;
    private String linkedDataSourceIds;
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
