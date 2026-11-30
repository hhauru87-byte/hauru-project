package com.lzh.models.system.pojo.vo.reqvo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/** 动态配置分页查询条件。 */
@Data
public class SysConfigQueryReq {
    @Min(value = 1, message = "页码不能小于1")
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private Integer pageSize = 10;

    /** 同时模糊匹配配置 Key 和配置值。 */
    private String keyword;

    public int getOffset() {
        return (pageNum - 1) * pageSize;
    }
}
