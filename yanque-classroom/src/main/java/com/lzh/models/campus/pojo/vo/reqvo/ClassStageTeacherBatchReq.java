package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/** 一次保存班级全部课程阶段讲师的请求。 */
@Data
public class ClassStageTeacherBatchReq {
    @Valid
    @NotEmpty(message = "阶段讲师分配不能为空")
    private List<ClassStageTeacherAssignmentReq> assignments;
}
