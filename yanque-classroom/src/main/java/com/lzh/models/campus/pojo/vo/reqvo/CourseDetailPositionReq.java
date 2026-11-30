package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 调整课程详情顺序请求。 */
@Data
public class CourseDetailPositionReq {
    @NotNull(message = "目标天数不能为空")
    @Min(value = 1, message = "目标天数不能小于1")
    private Integer dayNumber;
}
