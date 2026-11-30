package com.lzh.mcp.models.rbac.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * 角色 Resource 权限实体，对应 mcp_role_resource 表。
 *
 * @author lzh
 */
@Data
public class McpRoleResourceEntity {

    private Long id;
    private String roleCode;
    private String resourceUri;
    private Date createTime;
}
