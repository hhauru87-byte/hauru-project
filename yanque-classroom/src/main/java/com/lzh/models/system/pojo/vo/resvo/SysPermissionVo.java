package com.lzh.models.system.pojo.vo.resvo;

import lombok.Data;

import java.util.Date;

/**
 * 返回给前端的权限信息。
 */
@Data
public class SysPermissionVo {

    private Long id;
    private Long parentId;
    private String permissionCode;
    private String permissionName;
    private String permissionType;
    private String apiPath;
    private Integer sortNum;
    private String description;
    private String status;
    private Date createdAt;
    private Date updatedAt;
}
