package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 新增课程请求。 */
@Data
public class CourseCreateReq {
    @NotBlank(message = "课程名称不能为空")
    @Size(max = 128, message = "课程名称不能超过128个字符")
    private String courseName;
    @NotNull(message = "课程天数不能为空")
    @Min(value = 1, message = "课程天数不能小于1")
    @Max(value = 3650, message = "课程天数不能超过3650")
    private Integer courseDays;
    @NotBlank(message = "上课方式不能为空")
    @Pattern(regexp = "ONLINE|OFFLINE", message = "上课方式只能是ONLINE或OFFLINE")
    private String teachingMode;
    @NotBlank(message = "资料路径不能为空")
    @Size(max = 500, message = "资料路径不能超过500个字符")
    private String materialPath;
}
