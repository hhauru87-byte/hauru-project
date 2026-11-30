package com.lzh.models.system.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * 系统角色实体，对应数据库表 {@code sys_role}。
 */
@Data
public class SysRoleEntity {

    /** 角色主键 ID。 */
    private Long id;

    /** 角色编码，系统内唯一，例如 SUPER_ADMIN。 */
    private String roleCode;

    /** 角色名称，例如超级管理员。 */
    private String roleName;

    /** 角色用途说明。 */
    private String description;

    /** 角色状态：ACTIVE 启用，INACTIVE 禁用。 */
    private String status;

    /** 角色绑定权限数量，由查询 SQL 计算，不对应 sys_role 实体列。 */
    private Long permissionCount;

    /** 创建时间。 */
    private Date createdAt;

    /** 最后更新时间。 */
    private Date updatedAt;
}
