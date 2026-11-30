package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

import java.util.Date;

/** 返回给前端的课程主表资料和关联统计。 */
@Data
public class CourseVo {
    private Long id;
    private String courseName;
    private Integer courseDays;
    private String teachingMode;
    private String materialPath;
    private Long detailCount;
    private Long classCount;
    private Long teacherCount;
    private Date createdAt;
    private Date updatedAt;
}
