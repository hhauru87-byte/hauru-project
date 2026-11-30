package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/** 新增或完整修改班级值班请求；值班时间由 dutyType 自动决定。 */
@Data
public class ClassDutySaveReq {
    @NotNull(message = "值班讲师不能为空")
    private Long teacherId;
    @NotNull(message = "值班日期不能为空")
    private LocalDate dutyDate;
    @NotBlank(message = "值班类型不能为空")
    @Pattern(regexp = "EVENING_STUDY_CLASS|SELF_STUDY_CLASS",
            message = "班级值班类型只能是晚自习或自习日值班")
    private String dutyType;
    @Size(max = 255, message = "值班备注不能超过255个字符")
    private String remark;
}
