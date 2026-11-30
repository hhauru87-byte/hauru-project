package com.lzh.mcp.models.rbac.pojo.dto;

import lombok.Data;

/**
 * 角色保存请求。
 *
 * @author lzh
 */
@Data
public class RoleSaveReq {

    private String roleCode;
    private String roleName;
    private String description;
    private Integer isEnabled;
}
