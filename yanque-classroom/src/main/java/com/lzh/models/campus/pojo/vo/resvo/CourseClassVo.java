package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

import java.util.Date;

/** 课程关联班级摘要，由 sys_class 及关联表回填。 */
@Data
public class CourseClassVo {
    private Long id;
    private String classPeriod;
    private Long campusId;
    private String campusLocation;
    private Long headTeacherId;
    private String headTeacherName;
    private Long scheduleCount;
    private Date firstScheduleDate;
    private Date lastScheduleDate;
}
