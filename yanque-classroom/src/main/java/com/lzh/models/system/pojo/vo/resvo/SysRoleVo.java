package com.lzh.models.system.pojo.vo.resvo;

import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 返回给前端的角色信息。
 */
@Data
public class SysRoleVo {

    private Long id;
    private String roleCode;
    private String roleName;
    private String description;
    private String status;
    /** 角色当前绑定的权限 ID，仅角色详情接口返回完整数据。 */
    private List<Long> permissionIds;
    /** 角色已绑定权限数量，供角色列表快速识别空角色。 */
    private Long permissionCount;
    private Date createdAt;
    private Date updatedAt;
}
