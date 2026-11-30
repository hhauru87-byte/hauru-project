package com.lzh.models.campus.service;

import com.lzh.models.campus.pojo.vo.reqvo.ClassCreateReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassDutySaveReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassQueryReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassScheduleAdjustReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassScheduleGenerateReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassScheduleTeacherReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassStageTeacherBatchReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassStageTeacherReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassUpdateReq;
import com.lzh.models.campus.pojo.vo.reqvo.TemporaryLessonReq;
import com.lzh.models.campus.pojo.vo.resvo.ClassDutyVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassLecturerVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassOptionsVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassScheduleSummaryVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassScheduleVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassStageVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassVo;
import com.lzh.models.users.pojo.vo.resvo.PageResult;

import java.time.LocalDate;
import java.util.List;

/** 班级管理业务接口。 */
public interface ClassService {
    PageResult<ClassVo> queryClasses(ClassQueryReq query);
    ClassVo getClass(Long id);
    Long createClass(ClassCreateReq req);
    void updateClass(Long id, ClassUpdateReq req);
    void deleteClass(Long id);
    ClassOptionsVo getOptions();
    List<ClassLecturerVo> listLecturers(Long classId);
    List<ClassDutyVo> listDuties(Long classId, LocalDate dateFrom, LocalDate dateTo);
    Long createDuty(Long classId, ClassDutySaveReq req);
    void updateDuty(Long classId, Long dutyId, ClassDutySaveReq req);
    void deleteDuty(Long classId, Long dutyId);
    List<ClassScheduleVo> listSchedules(Long classId);
    ClassScheduleVo getSchedule(Long classId, LocalDate scheduleDate);
    ClassScheduleSummaryVo addTemporaryLesson(Long classId, LocalDate scheduleDate, TemporaryLessonReq req);
    ClassScheduleSummaryVo generateSchedules(Long classId, ClassScheduleGenerateReq req);
    ClassScheduleSummaryVo adjustSchedule(Long classId, LocalDate scheduleDate, ClassScheduleAdjustReq req);
    void deleteSchedules(Long classId);
    List<ClassStageVo> listStages(Long classId);
    void assignStageTeacher(Long classId, String stageName, ClassStageTeacherReq req);
    void assignStageTeachers(Long classId, ClassStageTeacherBatchReq req);
    void assignScheduleTeacher(Long classId, LocalDate scheduleDate, ClassScheduleTeacherReq req);
}
