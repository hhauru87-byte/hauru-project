package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

/**
 * Token Resource 选择响应。
 *
 * @author lzh
 */
@Data
public class TokenResourceSelectionRes {

    private Long id;
    private Long tokenId;
    private String resourceUri;
    private Integer enabled;
}
