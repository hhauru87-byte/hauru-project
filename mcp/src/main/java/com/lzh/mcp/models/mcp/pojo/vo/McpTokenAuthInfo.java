package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

import java.util.List;

/**
 * MCP Token 鉴权结果。
 *
 * @author lzh
 */
@Data
public class McpTokenAuthInfo {

    private Long userId;
    private Long tokenId;
    private String username;
    private List<String> roleCodeList;
    private List<String> allowedToolList;
    private List<String> allowedPromptList;
    private List<String> allowedResourceList;
}
