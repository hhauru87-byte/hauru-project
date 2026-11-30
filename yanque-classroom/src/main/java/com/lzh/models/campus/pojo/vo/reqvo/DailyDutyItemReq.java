package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 日期排班面板中的一个最终值班选择。 */
@Data
public class DailyDutyItemReq {
    private Long classId;
    private Long campusId;
    @NotNull(message = "值班讲师不能为空") private Long teacherId;
    @NotBlank(message = "值班类型不能为空") private String dutyType;
    @Size(max = 255, message = "值班备注不能超过255个字符") private String remark;
}
