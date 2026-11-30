package com.lzh.mcp.models.rbac.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * 角色工具权限实体，对应 mcp_role_tool 表。
 *
 * @author lzh
 */
@Data
public class McpRoleToolEntity {

    private Long id;
    private String roleCode;
    private String toolName;
    private Date createTime;
}
