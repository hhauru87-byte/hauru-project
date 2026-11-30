package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

import java.util.List;

/**
 * Token Resource 选择保存请求。
 *
 * @author lzh
 */
@Data
public class TokenResourceSelectionSaveReq {

    private List<TokenResourceSelectionItemReq> resources;
}
