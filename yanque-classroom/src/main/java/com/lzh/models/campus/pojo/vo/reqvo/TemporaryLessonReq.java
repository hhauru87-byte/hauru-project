package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 临时加课请求；日期由 RESTful 子资源路径提供。 */
@Data
public class TemporaryLessonReq {
    @NotBlank(message = "临时课程内容不能为空")
    @Size(max = 1000, message = "临时课程内容不能超过1000个字符")
    private String courseContent;

    @NotNull(message = "临时课程讲师不能为空")
    private Long teacherId;
}
