package com.lzh.mcp.models.rbac.pojo.vo;

import lombok.Data;

import java.util.Date;

/**
 * 角色工具权限响应。
 *
 * @author lzh
 */
@Data
public class RoleToolRes {

    private Long id;
    private String roleCode;
    private String toolName;
    private Date createTime;
}
