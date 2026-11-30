package com.lzh.models.campus.mapper;

import com.lzh.models.campus.pojo.entity.CourseHomeworkTemplateEntity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 课程作业标准 Mapper，对应 CourseHomeworkTemplateMapper.xml。 */
public interface CourseHomeworkTemplateMapper {
    List<CourseHomeworkTemplateEntity> selectByCourseId(@Param("courseId") Long courseId);
    CourseHomeworkTemplateEntity selectById(@Param("id") Long id);
    long countDimension(@Param("template") CourseHomeworkTemplateEntity template,
                        @Param("excludeId") Long excludeId);
    int insert(CourseHomeworkTemplateEntity template);
    int update(CourseHomeworkTemplateEntity template);
    int deleteById(@Param("id") Long id);
}
