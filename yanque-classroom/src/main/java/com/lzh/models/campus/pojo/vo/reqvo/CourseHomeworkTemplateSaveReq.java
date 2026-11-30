package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 新增或修改课程作业标准请求。 */
@Data
public class CourseHomeworkTemplateSaveReq {
    /** 线上课程必填，必须存在于该课程详情中。 */
    @Size(max = 64, message = "课程阶段不能超过64个字符")
    private String stageName;
    /** 线下课程必填，必须存在于该课程详情中。 */
    @Min(value = 1, message = "课程天数不能小于1")
    private Integer dayNumber;
    /** TOS 对象 Key，只保存稳定 Key，不保存会过期的完整 URL。 */
    @NotBlank(message = "作业标准文件对象Key不能为空")
    @Size(max = 500, message = "作业标准文件对象Key不能超过500个字符")
    private String contentObjectKey;
    /** 用户选择文件时的原始名称。 */
    @NotBlank(message = "作业标准文件名不能为空")
    @Size(max = 255, message = "作业标准文件名不能超过255个字符")
    private String contentFileName;
    @NotBlank(message = "状态不能为空")
    @Pattern(regexp = "ACTIVE|INACTIVE", message = "状态只能是ACTIVE或INACTIVE")
    private String status;
    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}
