package com.lzh.models.campus.pojo.vo.resvo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/** 某一天班级值班与校区统一值班的完整面板。 */
@Data
@AllArgsConstructor
public class DailyDutyViewVo {
    private LocalDate dutyDate;
    private List<DailyDutySlotVo> classDutyList;
    private List<DailyDutySlotVo> campusDutyList;
}
