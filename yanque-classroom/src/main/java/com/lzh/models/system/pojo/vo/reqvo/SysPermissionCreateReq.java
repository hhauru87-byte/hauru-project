package com.lzh.models.system.pojo.vo.reqvo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增权限请求。
 */
@Data
public class SysPermissionCreateReq {

    /** 父权限 ID；不传时创建在根节点下。 */
    @Min(value = 0, message = "父权限ID不能小于0")
    private Long parentId = 0L;

    /** 权限编码，后续自定义鉴权注解将使用该值。 */
    @NotBlank(message = "权限编码不能为空")
    @Size(max = 100, message = "权限编码不能超过100个字符")
    private String permissionCode;

    /** 权限展示名称。 */
    @NotBlank(message = "权限名称不能为空")
    @Size(max = 100, message = "权限名称不能超过100个字符")
    private String permissionName;

    /** 权限类型，只允许 API、MENU、BUTTON。 */
    @NotBlank(message = "权限类型不能为空")
    @Pattern(regexp = "API|MENU|BUTTON", message = "权限类型只能是API、MENU或BUTTON")
    private String permissionType;

    /** API 路径备注；使用注解鉴权后该字段不参与实际权限判断。 */
    @Size(max = 255, message = "API路径不能超过255个字符")
    private String apiPath;

    /** 同级排序值；不传时默认为 0。 */
    @Min(value = 0, message = "排序值不能小于0")
    private Integer sortNum = 0;

    /** 权限说明。 */
    @Size(max = 255, message = "权限描述不能超过255个字符")
    private String description;

    /** 不传时由业务层设置为 ACTIVE。 */
    @Pattern(regexp = "ACTIVE|INACTIVE", message = "权限状态只能是ACTIVE或INACTIVE")
    private String status;
}
