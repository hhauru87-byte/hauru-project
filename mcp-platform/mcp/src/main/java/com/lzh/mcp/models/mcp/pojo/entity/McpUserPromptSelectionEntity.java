package com.lzh.mcp.models.mcp.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * Token Prompt 选择实体，对应 mcp_user_prompt_selection 表。
 *
 * @author lzh
 */
@Data
public class McpUserPromptSelectionEntity {

    private Long id;
    private Long tokenId;
    private String promptName;
    private Integer isEnabled;
    private Date createTime;
}
