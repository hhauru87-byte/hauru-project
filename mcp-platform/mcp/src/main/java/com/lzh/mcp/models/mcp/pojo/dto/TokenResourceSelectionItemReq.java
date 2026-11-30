package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

/**
 * Token Resource 选择明细请求。
 *
 * @author lzh
 */
@Data
public class TokenResourceSelectionItemReq {

    private String resourceUri;
    private Integer enabled;
}
