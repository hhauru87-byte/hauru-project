package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 班级分页筛选参数。 */
@Data
public class ClassQueryReq {
    @Min(value = 1, message = "页码不能小于1")
    private Integer pageNum = 1;
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private Integer pageSize = 10;
    @Size(max = 64, message = "班级关键词不能超过64个字符")
    private String keyword;
    private Long headTeacherId;
    private Long campusId;
    private Long courseId;

    public int getOffset() {
        return (pageNum - 1) * pageSize;
    }
}
