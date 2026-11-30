package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

import java.time.LocalDate;

/** 班级课表日程响应。 */
@Data
public class ClassScheduleVo {
    private Long id;
    private Long classId;
    private Long teacherId;
    private String teacherName;
    private LocalDate scheduleDate;
    private Long courseDetailId;
    private String stageName;
    private String courseContent;
    private String classType;
}
