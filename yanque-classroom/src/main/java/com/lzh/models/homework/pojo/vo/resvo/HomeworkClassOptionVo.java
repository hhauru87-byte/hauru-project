package com.lzh.models.homework.pojo.vo.resvo;

import lombok.Data;

import java.time.LocalDate;

/** 作业发布班级选项，同时带出课程与课表范围。 */
@Data
public class HomeworkClassOptionVo {
    private Long classId;
    private String classPeriod;
    private Long courseId;
    private String courseName;
    private String teachingMode;
    private Long campusId;
    private String campusLocation;
    private LocalDate firstScheduleDate;
    private LocalDate lastScheduleDate;
    private Long lessonCount;
}
