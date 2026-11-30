package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

import java.util.List;

/**
 * Token 工具选择保存请求。
 *
 * @author lzh
 */
@Data
public class TokenToolSelectionSaveReq {

    private List<TokenToolSelectionItemReq> tools;
}
