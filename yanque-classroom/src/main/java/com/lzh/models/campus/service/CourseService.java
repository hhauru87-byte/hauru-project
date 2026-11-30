package com.lzh.models.campus.service;

import com.lzh.models.campus.pojo.vo.reqvo.CourseCreateReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseDetailCreateReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseDetailPositionReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseDetailUpdateReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseQueryReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseUpdateReq;
import com.lzh.models.campus.pojo.vo.resvo.CourseClassVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseDetailVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseTeacherVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseVo;
import com.lzh.models.users.pojo.vo.resvo.PageResult;

import java.util.List;

/** 课程管理业务接口。 */
public interface CourseService {

    PageResult<CourseVo> queryCourses(CourseQueryReq query);

    CourseVo getCourse(Long id);

    Long createCourse(CourseCreateReq req);

    void updateCourse(Long id, CourseUpdateReq req);

    void deleteCourse(Long id);

    List<CourseDetailVo> listCourseDetails(Long courseId);

    CourseDetailVo getCourseDetail(Long courseId, Long detailId);

    Long createCourseDetail(Long courseId, CourseDetailCreateReq req);

    void updateCourseDetail(Long courseId, Long detailId, CourseDetailUpdateReq req);

    void moveCourseDetail(Long courseId, Long detailId, CourseDetailPositionReq req);

    void deleteCourseDetail(Long courseId, Long detailId);

    List<CourseClassVo> listCourseClasses(Long courseId);

    List<CourseTeacherVo> listCourseTeachers(Long courseId);

    byte[] exportSchedule(Long courseId);
}
