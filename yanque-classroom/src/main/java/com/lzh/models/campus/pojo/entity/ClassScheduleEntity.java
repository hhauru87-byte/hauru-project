package com.lzh.models.campus.pojo.entity;

import lombok.Data;

import java.time.LocalDate;
import java.util.Date;

/** 班级课表实体，对应 {@code sys_class_schedule}。 */
@Data
public class ClassScheduleEntity {
    private Long id;
    private Long classId;
    private Long teacherId;
    private LocalDate scheduleDate;
    private Long courseDetailId;
    private String courseContent;
    private String classType;
    /** 查询课表时回填的课程阶段和讲师名称。 */
    private String stageName;
    private String teacherName;
    private Date createdAt;
    private Date updatedAt;
}
