package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.time.LocalDate;

/** 值班分页筛选参数。 */
@Data
public class DutyQueryReq {
    private Long classId;
    private Long campusId;
    private Long teacherId;
    private String dutyType;
    private LocalDate startDate;
    private LocalDate endDate;
    @Min(value = 1, message = "页码不能小于1") private int pageNum = 1;
    @Min(value = 1, message = "每页条数不能小于1")
    @Max(value = 100, message = "每页条数不能超过100") private int pageSize = 10;
    public int getOffset() { return (pageNum - 1) * pageSize; }
}
