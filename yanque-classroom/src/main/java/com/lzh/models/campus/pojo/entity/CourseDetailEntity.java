package com.lzh.models.campus.pojo.entity;

import lombok.Data;

import java.util.Date;

/** 课程详情实体，对应 {@code sys_course_detail}。 */
@Data
public class CourseDetailEntity {
    private Long id;
    private Long courseId;
    private String stageName;
    private Integer dayNumber;
    private String classContent;
    private Date createdAt;
    private Date updatedAt;
}
