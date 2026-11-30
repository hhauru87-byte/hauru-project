package com.lzh.models.system.pojo.vo.reqvo;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 修改角色请求；只更新实际传入的字段。
 */
@Data
public class SysRoleUpdateReq {

    @Size(max = 64, message = "角色编码不能超过64个字符")
    private String roleCode;

    @Size(max = 64, message = "角色名称不能超过64个字符")
    private String roleName;

    @Size(max = 255, message = "角色描述不能超过255个字符")
    private String description;

    @Pattern(regexp = "ACTIVE|INACTIVE", message = "角色状态只能是ACTIVE或INACTIVE")
    private String status;

    /** 修改后的完整权限集合；不传表示不调整权限，空数组表示清空权限。 */
    private List<Long> permissionIds;

    /**
     * 判断请求中是否至少包含一个可更新字段。
     */
    public boolean hasAnyField() {
        return roleCode != null || roleName != null || description != null
                || status != null || permissionIds != null;
    }
}
