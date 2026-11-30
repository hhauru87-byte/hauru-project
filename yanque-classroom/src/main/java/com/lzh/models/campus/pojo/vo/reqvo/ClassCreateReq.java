package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 新增班级请求。 */
@Data
public class ClassCreateReq {
    @NotBlank(message = "班级期数不能为空")
    @Size(max = 64, message = "班级期数不能超过64个字符")
    private String classPeriod;
    @NotNull(message = "班主任不能为空")
    private Long headTeacherId;
    @NotNull(message = "校区不能为空")
    private Long campusId;
    @NotNull(message = "课程不能为空")
    private Long courseId;
}
