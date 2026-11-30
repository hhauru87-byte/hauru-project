package com.lzh.mcp.models.rbac.pojo.vo;

import lombok.Data;

import java.util.Date;

/**
 * 用户角色关联响应。
 *
 * @author lzh
 */
@Data
public class UserRoleRes {

    private Long id;
    private Long userId;
    private String roleCode;
    private Date createTime;
}
