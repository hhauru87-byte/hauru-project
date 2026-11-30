package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

/**
 * 社区点赞响应。
 *
 * @author lzh
 */
@Data
public class CommunityLikeRes {

    private String targetType;
    private String targetKey;
    private Integer likeCount;
    private Boolean liked;
}
