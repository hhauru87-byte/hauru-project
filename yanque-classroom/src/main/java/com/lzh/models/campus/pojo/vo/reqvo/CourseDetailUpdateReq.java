package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 修改课程详情请求；dayNumber 变化时业务层自动移动其它课程日。 */
@Data
public class CourseDetailUpdateReq {
    @Size(max = 128, message = "课程阶段不能超过128个字符")
    private String stageName;
    @Min(value = 1, message = "课程天数位置不能小于1")
    private Integer dayNumber;
    @Size(max = 1000, message = "上课内容不能超过1000个字符")
    private String classContent;

    public boolean hasAnyField() {
        return stageName != null || dayNumber != null || classContent != null;
    }
}
