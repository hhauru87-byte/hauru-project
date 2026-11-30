package com.lzh.models.campus.pojo.entity;

import lombok.Data;

import java.util.Date;

/** 班级实体及列表查询统计字段，对应 {@code sys_class}。 */
@Data
public class ClassEntity {
    private Long id;
    private String classPeriod;
    private Long headTeacherId;
    private Long campusId;
    private Long courseId;
    /** 以下名称和统计由关联查询生成，不对应 sys_class 主表字段。 */
    private String headTeacherName;
    private String campusLocation;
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
