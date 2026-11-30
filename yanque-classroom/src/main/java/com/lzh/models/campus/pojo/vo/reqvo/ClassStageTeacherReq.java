package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 给班级某一课程阶段分配讲师的请求。 */
@Data
public class ClassStageTeacherReq {
    @NotNull(message = "讲师不能为空")
    private Long teacherId;
}
