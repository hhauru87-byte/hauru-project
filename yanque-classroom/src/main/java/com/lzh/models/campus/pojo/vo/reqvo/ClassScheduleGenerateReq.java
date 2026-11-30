package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/** 创建或覆盖班级课表请求。 */
@Data
public class ClassScheduleGenerateReq {
    @NotNull(message = "第一天上课日期不能为空")
    private LocalDate firstClassDate;
    /** 已有课表时必须显式传 true，防止误覆盖讲师分配。 */
    private Boolean overwrite = false;
}
