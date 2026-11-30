package com.lzh.models.system.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * 系统权限实体，对应数据库表 {@code sys_permission}。
 */
@Data
public class SysPermissionEntity {

    /** 权限主键 ID。 */
    private Long id;

    /** 父权限 ID，0 表示根节点。 */
    private Long parentId;

    /** 系统内唯一的权限编码。 */
    private String permissionCode;

    /** 页面展示的权限名称。 */
    private String permissionName;

    /** 权限类型：API、MENU 或 BUTTON。 */
    private String permissionType;

    /** API 路径说明；后续注解鉴权不会依赖该字段进行路径匹配。 */
    private String apiPath;

    /** 同级权限排序值，数值越小越靠前。 */
    private Integer sortNum;

    /** 权限用途说明。 */
    private String description;

    /** 权限状态：ACTIVE 启用，INACTIVE 禁用。 */
    private String status;

    /** 创建时间。 */
    private Date createdAt;

    /** 最后更新时间。 */
    private Date updatedAt;
}
