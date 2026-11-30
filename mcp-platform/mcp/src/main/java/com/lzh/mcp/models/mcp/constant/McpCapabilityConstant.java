package com.lzh.mcp.models.mcp.constant;

/**
 * MCP 能力状态与社区对象类型常量。
 *
 * @author lzh
 */
public final class McpCapabilityConstant {

    public static final Integer DISABLED = 0;
    public static final Integer ENABLED = 1;
    public static final Integer PUBLISH_STATUS_DRAFT = 0;

    public static final String LIKE_TARGET_SKILL = "SKILL";
    public static final String LIKE_TARGET_PROMPT = "PROMPT";
    public static final String LIKE_TARGET_RESOURCE = "RESOURCE";
    public static final String LIKE_TARGET_DYNAMIC_TOOL = "DYNAMIC_TOOL";
    public static final String LIKE_TARGET_BUILTIN_TOOL = "BUILTIN_TOOL";
    public static final String LIKE_TARGET_API = "API";

    private McpCapabilityConstant() {
    }
}
