package com.lzh.models.campus.service;

import com.lzh.models.campus.pojo.vo.reqvo.CourseHomeworkTemplateSaveReq;
import com.lzh.models.campus.pojo.vo.resvo.CourseHomeworkTemplateVo;

import java.util.List;

/** 课程作业标准业务。 */
public interface CourseHomeworkTemplateService {
    List<CourseHomeworkTemplateVo> list(Long courseId);
    CourseHomeworkTemplateVo get(Long courseId, Long templateId);
    Long create(Long courseId, CourseHomeworkTemplateSaveReq req);
    void update(Long courseId, Long templateId, CourseHomeworkTemplateSaveReq req);
    void delete(Long courseId, Long templateId);
}
