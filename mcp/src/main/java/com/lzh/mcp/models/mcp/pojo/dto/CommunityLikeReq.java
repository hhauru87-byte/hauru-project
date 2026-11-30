package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

/**
 * 社区点赞请求。
 *
 * @author lzh
 */
@Data
public class CommunityLikeReq {

    private String targetType;
    private String targetKey;
}
