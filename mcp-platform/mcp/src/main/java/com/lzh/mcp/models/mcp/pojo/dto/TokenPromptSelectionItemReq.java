package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

/**
 * Token Prompt 选择明细请求。
 *
 * @author lzh
 */
@Data
public class TokenPromptSelectionItemReq {

    private String promptName;
    private Integer enabled;
}
