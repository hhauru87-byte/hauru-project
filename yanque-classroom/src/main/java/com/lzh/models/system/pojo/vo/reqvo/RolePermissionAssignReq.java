package com.lzh.models.system.pojo.vo.reqvo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.List;

/**
 * 角色权限分配请求。
 *
 * <p>传入空数组表示清空角色权限；权限 ID 会在业务层去重并校验。</p>
 */
@Data
public class RolePermissionAssignReq {

    /** 角色需要拥有的完整权限 ID 集合。 */
    @NotNull(message = "权限ID列表不能为空")
    private List<@Positive(message = "权限ID必须大于0") Long> permissionIds;
}
