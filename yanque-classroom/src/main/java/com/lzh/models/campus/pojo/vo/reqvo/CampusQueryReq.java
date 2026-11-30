package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 校区分页查询条件。
 */
@Data
public class CampusQueryReq {

    /** 页码，从 1 开始。 */
    @Min(value = 1, message = "页码不能小于1")
    private Integer pageNum = 1;

    /** 单页最多查询 100 条，避免一次读取过多数据。 */
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private Integer pageSize = 10;

    /** 按校区地点模糊查询。 */
    @Size(max = 255, message = "校区地点查询条件不能超过255个字符")
    private String campusLocation;

    /** 按负责人姓名模糊查询。 */
    @Size(max = 64, message = "负责人查询条件不能超过64个字符")
    private String managerName;

    /** 按负责人电话模糊查询。 */
    @Size(max = 32, message = "联系电话查询条件不能超过32个字符")
    private String managerPhone;

    /** 计算 MySQL LIMIT 使用的偏移量。 */
    public int getOffset() {
        return (pageNum - 1) * pageSize;
    }
}
