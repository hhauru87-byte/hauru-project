package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

import java.util.List;

/**
 * Token Prompt 选择保存请求。
 *
 * @author lzh
 */
@Data
public class TokenPromptSelectionSaveReq {

    private List<TokenPromptSelectionItemReq> prompts;
}
