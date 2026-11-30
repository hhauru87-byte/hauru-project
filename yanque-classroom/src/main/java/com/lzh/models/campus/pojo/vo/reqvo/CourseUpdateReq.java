package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 修改课程请求；只更新实际传入的字段。 */
@Data
public class CourseUpdateReq {
    @Size(max = 128, message = "课程名称不能超过128个字符")
    private String courseName;
    @Min(value = 1, message = "课程天数不能小于1")
    @Max(value = 3650, message = "课程天数不能超过3650")
    private Integer courseDays;
    @Pattern(regexp = "ONLINE|OFFLINE", message = "上课方式只能是ONLINE或OFFLINE")
    private String teachingMode;
    @Size(max = 500, message = "资料路径不能超过500个字符")
    private String materialPath;

    public boolean hasAnyField() {
        return courseName != null || courseDays != null || teachingMode != null || materialPath != null;
    }
}
