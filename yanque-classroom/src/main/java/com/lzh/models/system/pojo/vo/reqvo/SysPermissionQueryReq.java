package com.lzh.models.system.pojo.vo.reqvo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 权限分页查询条件。
 */
@Data
public class SysPermissionQueryReq {

    @Min(value = 1, message = "页码不能小于1")
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private Integer pageSize = 10;

    /** 同时模糊匹配权限编码和权限名称。 */
    private String keyword;

    /** 按父权限查询直接子节点。 */
    @Min(value = 0, message = "父权限ID不能小于0")
    private Long parentId;

    /** 按权限类型精确筛选。 */
    @Pattern(regexp = "API|MENU|BUTTON", message = "权限类型只能是API、MENU或BUTTON")
    private String permissionType;

    /** 按启用状态精确筛选。 */
    @Pattern(regexp = "ACTIVE|INACTIVE", message = "权限状态只能是ACTIVE或INACTIVE")
    private String status;

    /** 计算 MySQL LIMIT 使用的偏移量。 */
    public int getOffset() {
        return (pageNum - 1) * pageSize;
    }
}
