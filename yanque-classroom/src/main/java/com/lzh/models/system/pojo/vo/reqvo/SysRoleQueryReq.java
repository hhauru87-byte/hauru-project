package com.lzh.models.system.pojo.vo.reqvo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 角色分页查询条件。
 */
@Data
public class SysRoleQueryReq {

    /** 页码，从 1 开始。 */
    @Min(value = 1, message = "页码不能小于1")
    private Integer pageNum = 1;

    /** 每页最多查询 100 条，避免一次加载过多数据。 */
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private Integer pageSize = 10;

    /** 同时模糊匹配角色编码和角色名称。 */
    private String keyword;

    /** 按角色状态精确筛选。 */
    @Pattern(regexp = "ACTIVE|INACTIVE", message = "角色状态只能是ACTIVE或INACTIVE")
    private String status;

    /**
     * 计算 MySQL LIMIT 使用的偏移量。
     */
    public int getOffset() {
        return (pageNum - 1) * pageSize;
    }
}
