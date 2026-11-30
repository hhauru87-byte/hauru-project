package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 按日期覆盖保存完整排班结果。 */
@Data
public class DailyDutySaveReq {
    @NotNull(message = "值班日期不能为空") private LocalDate dutyDate;
    @Valid private List<DailyDutyItemReq> classDutyList = new ArrayList<>();
    @Valid private List<DailyDutyItemReq> campusDutyList = new ArrayList<>();
}
