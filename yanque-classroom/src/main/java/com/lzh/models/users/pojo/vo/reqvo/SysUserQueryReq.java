package com.lzh.models.users.pojo.vo.reqvo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 用户分页查询参数。
 *
 * <p>除分页参数外，其余字段都可以不传；传入后会作为查询条件。
 */
@Data
public class SysUserQueryReq {

    /** 页码，从 1 开始。 */
    @Min(value = 1, message = "页码不能小于1")
    private Integer pageNum = 1;

    /** 每页数量，限制在 1 到 100 之间，避免一次查询过多数据。 */
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private Integer pageSize = 10;

    /** 用户名，支持模糊查询。 */
    private String username;

    /** 昵称，支持模糊查询。 */
    private String nickname;

    /** 手机号，支持模糊查询。 */
    private String phone;

    /** 用户状态，按 ACTIVE 或 INACTIVE 精确查询。 */
    private String status;

    /**
     * 将页码换算为 MySQL LIMIT 所需的起始偏移量。
     */
    public int getOffset() {
        return (pageNum - 1) * pageSize;
    }
}
