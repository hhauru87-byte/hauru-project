package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 给班级某一天的正常上课日程分配讲师。 */
@Data
public class ClassScheduleTeacherReq {
    @NotNull(message = "讲师不能为空")
    private Long teacherId;
}
