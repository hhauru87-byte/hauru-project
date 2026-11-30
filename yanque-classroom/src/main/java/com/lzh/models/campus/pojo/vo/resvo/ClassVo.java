package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

import java.util.Date;

/** 班级主资料、关联名称和业务统计响应。 */
@Data
public class ClassVo {
    private Long id;
    private String classPeriod;
    private Long headTeacherId;
    private String headTeacherName;
    private Long campusId;
    private String campusLocation;
    private Long courseId;
    private String courseName;
    private String teachingMode;
    private Long scheduleCount;
    private Long lecturerCount;
    private Long dutyCount;
    private Date firstScheduleDate;
    private Date lastScheduleDate;
    private Date createdAt;
    private Date updatedAt;
}
