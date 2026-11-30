package com.lzh.models.campus.pojo.entity;

import lombok.Data;

import java.util.Date;

/** 课程作业标准实体，对应 course_homework_template。 */
@Data
public class CourseHomeworkTemplateEntity {
    private Long id;
    private Long courseId;
    private String teachingMode;
    /** 线上课程按阶段配置。 */
    private String stageName;
    /** 线下课程按第几天配置。 */
    private Integer dayNumber;
    private String contentObjectKey;
    private String contentFileName;
    private String status;
    private String remark;
    private Date createdAt;
    private Date updatedAt;
}
