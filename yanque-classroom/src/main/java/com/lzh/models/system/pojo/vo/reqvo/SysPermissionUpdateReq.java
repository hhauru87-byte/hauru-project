package com.lzh.models.system.pojo.vo.reqvo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改权限请求；只更新实际传入的字段。
 */
@Data
public class SysPermissionUpdateReq {

    @Min(value = 0, message = "父权限ID不能小于0")
    private Long parentId;

    @Size(max = 100, message = "权限编码不能超过100个字符")
    private String permissionCode;

    @Size(max = 100, message = "权限名称不能超过100个字符")
    private String permissionName;

    @Pattern(regexp = "API|MENU|BUTTON", message = "权限类型只能是API、MENU或BUTTON")
    private String permissionType;

    @Size(max = 255, message = "API路径不能超过255个字符")
    private String apiPath;

    @Min(value = 0, message = "排序值不能小于0")
    private Integer sortNum;

    @Size(max = 255, message = "权限描述不能超过255个字符")
    private String description;

    @Pattern(regexp = "ACTIVE|INACTIVE", message = "权限状态只能是ACTIVE或INACTIVE")
    private String status;

    /** 判断请求中是否至少包含一个可修改字段。 */
    public boolean hasAnyField() {
        return parentId != null || permissionCode != null || permissionName != null
                || permissionType != null || apiPath != null || sortNum != null
                || description != null || status != null;
    }
}
