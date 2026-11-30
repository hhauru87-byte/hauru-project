package com.lzh.mcp.models.rbac.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * 用户角色关联实体，对应 mcp_user_role 表。
 *
 * @author lzh
 */
@Data
public class McpUserRoleEntity {

    private Long id;
    private Long userId;
    private String roleCode;
    private Date createTime;
}
