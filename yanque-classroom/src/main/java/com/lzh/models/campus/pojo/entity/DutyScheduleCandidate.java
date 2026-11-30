package com.lzh.models.campus.pojo.entity;

import lombok.Data;

/** 某天需要排班的班级及校区候选项，来源于实际课表。 */
@Data
public class DutyScheduleCandidate {
    private Long classId;
    private Long campusId;
    private String classPeriod;
    private String campusLocation;
    private String scheduleType;
}
