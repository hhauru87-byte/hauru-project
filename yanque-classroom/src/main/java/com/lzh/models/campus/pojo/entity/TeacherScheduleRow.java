package com.lzh.models.campus.pojo.entity;

import lombok.Data;

import java.time.LocalDate;

/** 老师课表联表查询行，只承载数据库查询结果。 */
@Data
public class TeacherScheduleRow {
    private Long teacherId;
    private String teacherName;
    private Long classId;
    private String classPeriod;
    private LocalDate teachingDate;
    private String courseContent;
}
