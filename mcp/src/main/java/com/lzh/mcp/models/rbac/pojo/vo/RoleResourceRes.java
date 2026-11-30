package com.lzh.mcp.models.rbac.pojo.vo;

import lombok.Data;

import java.util.Date;

/**
 * 角色 Resource 权限响应。
 *
 * @author lzh
 */
@Data
public class RoleResourceRes {

    private Long id;
    private String roleCode;
    private String resourceUri;
    private Date createTime;
}
