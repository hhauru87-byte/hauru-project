package com.lzh.models.users.pojo.vo.reqvo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.List;

/**
 * 用户角色分配请求。
 *
 * <p>传入空数组表示清空该用户的全部角色；角色 ID 会在业务层去重并校验。</p>
 */
@Data
public class UserRoleAssignReq {

    /** 用户需要拥有的完整角色 ID 集合。 */
    @NotNull(message = "角色ID列表不能为空")
    private List<@Positive(message = "角色ID必须大于0") Long> roleIds;
}
