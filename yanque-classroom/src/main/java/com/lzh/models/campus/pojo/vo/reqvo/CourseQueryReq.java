package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 课程分页查询条件。 */
@Data
public class CourseQueryReq {
    @Min(value = 1, message = "页码不能小于1")
    private Integer pageNum = 1;
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private Integer pageSize = 10;
    @Size(max = 500, message = "课程关键词不能超过500个字符")
    private String keyword;
    @Pattern(regexp = "ONLINE|OFFLINE", message = "上课方式只能是ONLINE或OFFLINE")
    private String teachingMode;

    public int getOffset() {
        return (pageNum - 1) * pageSize;
    }
}
