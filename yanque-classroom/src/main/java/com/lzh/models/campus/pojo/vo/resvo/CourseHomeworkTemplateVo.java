package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

import java.util.Date;

/** 课程作业标准响应。 */
@Data
public class CourseHomeworkTemplateVo {
    private Long id;
    private Long courseId;
    private String teachingMode;
    private String stageName;
    private Integer dayNumber;
    private String contentObjectKey;
    private String contentFileName;
    private String status;
    private String remark;
    private Date createdAt;
    private Date updatedAt;
}
