package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

/**
 * Token Prompt 选择响应。
 *
 * @author lzh
 */
@Data
public class TokenPromptSelectionRes {

    private Long id;
    private Long tokenId;
    private String promptName;
    private Integer enabled;
}
