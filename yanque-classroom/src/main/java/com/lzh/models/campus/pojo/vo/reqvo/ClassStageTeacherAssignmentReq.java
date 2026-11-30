package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 批量分配中的一条“课程阶段—讲师”关系。 */
@Data
public class ClassStageTeacherAssignmentReq {
    @NotBlank(message = "课程阶段不能为空")
    private String stageName;

    @NotNull(message = "讲师不能为空")
    private Long teacherId;
}
