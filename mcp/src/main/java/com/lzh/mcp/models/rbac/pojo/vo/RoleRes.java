package com.lzh.mcp.models.rbac.pojo.vo;

import lombok.Data;

import java.util.Date;

/**
 * 角色列表响应。
 *
 * @author lzh
 */
@Data
public class RoleRes {

    private Long id;
    private String roleCode;
    private String roleName;
    private String description;
    private Integer isEnabled;
    private Date createTime;
    private Date updateTime;
}
