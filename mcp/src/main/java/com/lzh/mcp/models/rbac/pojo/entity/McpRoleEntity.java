package com.lzh.mcp.models.rbac.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * MCP 角色实体，对应 mcp_role 表。
 *
 * @author lzh
 */
@Data
public class McpRoleEntity {

    private Long id;
    private String roleCode;
    private String roleName;
    private String description;
    private Integer isEnabled;
    private Date createTime;
    private Date updateTime;
}
