package com.lzh.models.campus.pojo.entity;

import lombok.Data;

import java.util.Date;

/** 课程主表实体，对应 {@code sys_course}。 */
@Data
public class CourseEntity {
    private Long id;
    private String courseName;
    private Integer courseDays;
    private String teachingMode;
    private String materialPath;
    /** 以下统计字段由列表 SQL 计算，不对应主表字段。 */
    private Long detailCount;
    private Long classCount;
    private Long teacherCount;
    private Date createdAt;
    private Date updatedAt;
}
