package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

/** 日期排班面板槽位；没有安排时 id、teacherId、teacherName 为空。 */
@Data
public class DailyDutySlotVo {
    private Long id;
    private Long classId;
    private String classPeriod;
    private Long campusId;
    private String campusLocation;
    private Long teacherId;
    private String teacherName;
    private String scheduleType;
    private String dutyType;
    private String startTime;
    private String endTime;
    private String remark;
}
