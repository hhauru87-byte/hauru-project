package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

import java.util.Date;

/** 返回给前端的课程详情。 */
@Data
public class CourseDetailVo {
    private Long id;
    private Long courseId;
    private String stageName;
    private Integer dayNumber;
    private String classContent;
    private Date createdAt;
    private Date updatedAt;
}
