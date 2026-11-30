package com.lzh.mcp.models.mcp.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * 社区点赞实体，对应 mcp_community_like 表。
 *
 * @author lzh
 */
@Data
public class McpCommunityLikeEntity {

    private Long id;
    private String targetType;
    private String targetKey;
    private Long userId;
    private Date createTime;
}
