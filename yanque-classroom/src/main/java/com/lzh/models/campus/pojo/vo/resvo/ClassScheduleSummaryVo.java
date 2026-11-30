package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

import java.time.LocalDate;

/** 课表生成结果及班级列表使用的课表统计。 */
@Data
public class ClassScheduleSummaryVo {
    private Long totalCount;
    private Long classCount;
    private Long selfStudyCount;
    private Long restCount;
    private Long holidayCount;
    private Long assignedCount;
    private LocalDate firstScheduleDate;
    private LocalDate lastScheduleDate;
}
