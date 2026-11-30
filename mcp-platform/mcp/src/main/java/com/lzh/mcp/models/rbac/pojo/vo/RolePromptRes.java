package com.lzh.mcp.models.rbac.pojo.vo;

import lombok.Data;

import java.util.Date;

/**
 * 角色 Prompt 权限响应。
 *
 * @author lzh
 */
@Data
public class RolePromptRes {

    private Long id;
    private String roleCode;
    private String promptName;
    private Date createTime;
}
