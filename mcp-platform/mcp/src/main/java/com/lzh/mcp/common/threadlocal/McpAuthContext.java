package com.lzh.mcp.common.threadlocal;

import lombok.Data;

import java.util.List;

/**
 * MCP 当前请求认证上下文。
 *
 * @author lzh
 */
@Data
public class McpAuthContext {

    private Long userId;
    private Long tokenId;
    private String username;
    private List<String> roleCodeList;
    private List<String> allowedToolList;
    private List<String> allowedPromptList;
    private List<String> allowedResourceList;
    private String sessionId;
    private String clientIp;
}
