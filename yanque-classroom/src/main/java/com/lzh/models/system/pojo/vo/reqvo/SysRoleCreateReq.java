package com.lzh.models.system.pojo.vo.reqvo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 新增角色请求。
 */
@Data
public class SysRoleCreateReq {

    /** 角色编码，作为程序中稳定的角色标识。 */
    @NotBlank(message = "角色编码不能为空")
    @Size(max = 64, message = "角色编码不能超过64个字符")
    private String roleCode;

    /** 页面展示的角色名称。 */
    @NotBlank(message = "角色名称不能为空")
    @Size(max = 64, message = "角色名称不能超过64个字符")
    private String roleName;

    /** 角色说明，可以不传。 */
    @Size(max = 255, message = "角色描述不能超过255个字符")
    private String description;

    /** 不传时由业务层设置为 ACTIVE。 */
    @Pattern(regexp = "ACTIVE|INACTIVE", message = "角色状态只能是ACTIVE或INACTIVE")
    private String status;

    /** 角色初始拥有的权限 ID；空数组表示创建空角色。 */
    private List<Long> permissionIds;
}
