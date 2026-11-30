package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/** 通用值班新增/修改请求。班级与校区字段按类型二选一。 */
@Data
public class DutySaveReq {
    private Long classId;
    private Long campusId;
    @NotNull(message = "值班讲师不能为空") private Long teacherId;
    @NotNull(message = "值班日期不能为空") private LocalDate dutyDate;
    @NotBlank(message = "值班类型不能为空") private String dutyType;
    @Size(max = 255, message = "值班备注不能超过255个字符") private String remark;
}
