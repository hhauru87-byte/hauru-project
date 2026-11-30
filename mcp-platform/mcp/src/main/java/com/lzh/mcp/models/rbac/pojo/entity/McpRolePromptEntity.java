package com.lzh.mcp.models.rbac.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * 角色 Prompt 权限实体，对应 mcp_role_prompt 表。
 *
 * @author lzh
 */
@Data
public class McpRolePromptEntity {

    private Long id;
    private String roleCode;
    private String promptName;
    private Date createTime;
}
