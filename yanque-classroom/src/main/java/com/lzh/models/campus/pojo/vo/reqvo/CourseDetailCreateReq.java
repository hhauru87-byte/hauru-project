package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 新增课程详情请求。线下课程的 dayNumber 表示插入位置。 */
@Data
public class CourseDetailCreateReq {
    @NotBlank(message = "课程阶段不能为空")
    @Size(max = 128, message = "课程阶段不能超过128个字符")
    private String stageName;
    @Min(value = 1, message = "课程天数位置不能小于1")
    private Integer dayNumber;
    @Size(max = 1000, message = "上课内容不能超过1000个字符")
    private String classContent;
}
