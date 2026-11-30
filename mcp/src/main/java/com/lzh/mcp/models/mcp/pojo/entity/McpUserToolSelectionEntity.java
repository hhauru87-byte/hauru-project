package com.lzh.mcp.models.mcp.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * Token 工具选择实体，对应 mcp_user_tool_selection 表。
 *
 * @author lzh
 */
@Data
public class McpUserToolSelectionEntity {

    private Long id;
    private Long tokenId;
    private String toolName;
    private String toolType;
    private Integer isEnabled;
    private Date createTime;
}
