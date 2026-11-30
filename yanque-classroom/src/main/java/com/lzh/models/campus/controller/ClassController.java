package com.lzh.models.campus.controller;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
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
import com.lzh.models.campus.service.ClassService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 班级管理 RESTful 接口。
 *
 * <p>班级值班、课表和课程阶段都是班级的子资源，统一挂载在
 * {@code /api/classes/{classId}} 下。</p>
 */
@RestController
@RequestMapping("/api/classes")
public class ClassController {

    private final ClassService classService;

    public ClassController(ClassService classService) {
        this.classService = classService;
    }

    /** 分页查询班级：GET /api/classes。 */
    @GetMapping
    @RequirePermission(PermissionCodes.CLASS_LIST)
    public ApiResponse<PageResult<ClassVo>> queryClasses(@Valid ClassQueryReq query) {
        return ApiResponse.success(classService.queryClasses(query));
    }

    /** 查询班级表单关联选项：GET /api/classes/options。 */
    @GetMapping("/options")
    @RequirePermission(PermissionCodes.CLASS_OPTIONS)
    public ApiResponse<ClassOptionsVo> getOptions() {
        return ApiResponse.success(classService.getOptions());
    }

    /** 查询班级详情：GET /api/classes/{id}。 */
    @GetMapping("/{id}")
    @RequirePermission(PermissionCodes.CLASS_DETAIL)
    public ApiResponse<ClassVo> getClass(@PathVariable("id") Long id) {
        return ApiResponse.success(classService.getClass(id));
    }

    /** 新增班级：POST /api/classes。 */
    @PostMapping
    @RequirePermission(PermissionCodes.CLASS_CREATE)
    public ApiResponse<Long> createClass(@Valid @RequestBody ClassCreateReq req) {
        return ApiResponse.success(classService.createClass(req));
    }

    /** 修改班级：PUT /api/classes/{id}。 */
    @PutMapping("/{id}")
    @RequirePermission(PermissionCodes.CLASS_UPDATE)
    public ApiResponse<Void> updateClass(@PathVariable("id") Long id,
                                         @Valid @RequestBody ClassUpdateReq req) {
        classService.updateClass(id, req);
        return ApiResponse.success();
    }

    /** 删除班级：DELETE /api/classes/{id}。 */
    @DeleteMapping("/{id}")
    @RequirePermission(PermissionCodes.CLASS_DELETE)
    public ApiResponse<Void> deleteClass(@PathVariable("id") Long id) {
        classService.deleteClass(id);
        return ApiResponse.success();
    }

    /** 查询班级实际讲师：GET /api/classes/{id}/teachers。 */
    @GetMapping("/{id}/teachers")
    @RequirePermission(PermissionCodes.CLASS_TEACHERS)
    public ApiResponse<List<ClassLecturerVo>> listLecturers(@PathVariable("id") Long id) {
        return ApiResponse.success(classService.listLecturers(id));
    }

    /** 查询班级值班：GET /api/classes/{id}/duties。 */
    @GetMapping("/{id}/duties")
    @RequirePermission(PermissionCodes.CLASS_DUTY_LIST)
    public ApiResponse<List<ClassDutyVo>> listDuties(
            @PathVariable("id") Long id,
            @RequestParam(value = "dateFrom", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(value = "dateTo", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return ApiResponse.success(classService.listDuties(id, dateFrom, dateTo));
    }

    /** 新增班级值班：POST /api/classes/{id}/duties。 */
    @PostMapping("/{id}/duties")
    @RequirePermission(PermissionCodes.CLASS_DUTY_CREATE)
    public ApiResponse<Long> createDuty(@PathVariable("id") Long id,
                                        @Valid @RequestBody ClassDutySaveReq req) {
        return ApiResponse.success(classService.createDuty(id, req));
    }

    /** 修改班级值班：PUT /api/classes/{id}/duties/{dutyId}。 */
    @PutMapping("/{id}/duties/{dutyId}")
    @RequirePermission(PermissionCodes.CLASS_DUTY_UPDATE)
    public ApiResponse<Void> updateDuty(@PathVariable("id") Long id,
                                        @PathVariable("dutyId") Long dutyId,
                                        @Valid @RequestBody ClassDutySaveReq req) {
        classService.updateDuty(id, dutyId, req);
        return ApiResponse.success();
    }

    /** 删除班级值班：DELETE /api/classes/{id}/duties/{dutyId}。 */
    @DeleteMapping("/{id}/duties/{dutyId}")
    @RequirePermission(PermissionCodes.CLASS_DUTY_DELETE)
    public ApiResponse<Void> deleteDuty(@PathVariable("id") Long id,
                                        @PathVariable("dutyId") Long dutyId) {
        classService.deleteDuty(id, dutyId);
        return ApiResponse.success();
    }

    /** 查询班级课表：GET /api/classes/{id}/schedules。 */
    @GetMapping("/{id}/schedules")
    @RequirePermission(PermissionCodes.CLASS_SCHEDULE_LIST)
    public ApiResponse<List<ClassScheduleVo>> listSchedules(@PathVariable("id") Long id) {
        return ApiResponse.success(classService.listSchedules(id));
    }

    /** 查询某天课程详情：GET /api/classes/{id}/schedules/{scheduleDate}。 */
    @GetMapping("/{id}/schedules/{scheduleDate}")
    @RequirePermission(PermissionCodes.CLASS_SCHEDULE_DETAIL)
    public ApiResponse<ClassScheduleVo> getSchedule(
            @PathVariable("id") Long id,
            @PathVariable("scheduleDate")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate scheduleDate) {
        return ApiResponse.success(classService.getSchedule(id, scheduleDate));
    }

    /** 临时加课并顺延原课程：POST /api/classes/{id}/schedules/{scheduleDate}/temporary-lessons。 */
    @PostMapping("/{id}/schedules/{scheduleDate}/temporary-lessons")
    @RequirePermission(PermissionCodes.CLASS_SCHEDULE_TEMPORARY)
    public ApiResponse<ClassScheduleSummaryVo> addTemporaryLesson(
            @PathVariable("id") Long id,
            @PathVariable("scheduleDate")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate scheduleDate,
            @Valid @RequestBody TemporaryLessonReq req) {
        return ApiResponse.success(classService.addTemporaryLesson(id, scheduleDate, req));
    }

    /** 生成或显式覆盖完整课表：PUT /api/classes/{id}/schedules。 */
    @PutMapping("/{id}/schedules")
    @RequirePermission(PermissionCodes.CLASS_SCHEDULE_GENERATE)
    public ApiResponse<ClassScheduleSummaryVo> generateSchedules(
            @PathVariable("id") Long id,
            @Valid @RequestBody ClassScheduleGenerateReq req) {
        return ApiResponse.success(classService.generateSchedules(id, req));
    }

    /**
     * 调整某一天的课表类型并动态重排后续课程：
     * PUT /api/classes/{id}/schedules/{scheduleDate}。
     */
    @PutMapping("/{id}/schedules/{scheduleDate}")
    @RequirePermission(PermissionCodes.CLASS_SCHEDULE_ADJUST)
    public ApiResponse<ClassScheduleSummaryVo> adjustSchedule(
            @PathVariable("id") Long id,
            @PathVariable("scheduleDate")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate scheduleDate,
            @Valid @RequestBody ClassScheduleAdjustReq req) {
        return ApiResponse.success(classService.adjustSchedule(id, scheduleDate, req));
    }
    /**
     * 给某一天的正常课程分配讲师：
     * PUT /api/classes/{id}/schedules/{scheduleDate}/teacher。
     */
    @PutMapping("/{id}/schedules/{scheduleDate}/teacher")
    @RequirePermission(PermissionCodes.TEACHER_SCHEDULE_ASSIGN)
    public ApiResponse<Void> assignScheduleTeacher(
            @PathVariable("id") Long id,
            @PathVariable("scheduleDate")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate scheduleDate,
            @Valid @RequestBody ClassScheduleTeacherReq req) {
        classService.assignScheduleTeacher(id, scheduleDate, req);
        return ApiResponse.success();
    }

    /** 清空班级课表：DELETE /api/classes/{id}/schedules。 */
    @DeleteMapping("/{id}/schedules")
    @RequirePermission(PermissionCodes.CLASS_SCHEDULE_DELETE)
    public ApiResponse<Void> deleteSchedules(@PathVariable("id") Long id) {
        classService.deleteSchedules(id);
        return ApiResponse.success();
    }

    /** 查询课表阶段和讲师分配：GET /api/classes/{id}/stages。 */
    @GetMapping("/{id}/stages")
    @RequirePermission(PermissionCodes.CLASS_STAGE_LIST)
    public ApiResponse<List<ClassStageVo>> listStages(@PathVariable("id") Long id) {
        return ApiResponse.success(classService.listStages(id));
    }

    /** 批量保存全部阶段讲师：PUT /api/classes/{id}/stages/teachers。 */
    @PutMapping("/{id}/stages/teachers")
    @RequirePermission(PermissionCodes.CLASS_STAGE_ASSIGN_TEACHER)
    public ApiResponse<Void> assignStageTeachers(@PathVariable("id") Long id,
                                                 @Valid @RequestBody ClassStageTeacherBatchReq req) {
        classService.assignStageTeachers(id, req);
        return ApiResponse.success();
    }

    /** 统一分配阶段讲师：PUT /api/classes/{id}/stages/{stageName}/teacher。 */
    @PutMapping("/{id}/stages/{stageName}/teacher")
    @RequirePermission(PermissionCodes.CLASS_STAGE_ASSIGN_TEACHER)
    public ApiResponse<Void> assignStageTeacher(@PathVariable("id") Long id,
                                                @PathVariable("stageName") String stageName,
                                                @Valid @RequestBody ClassStageTeacherReq req) {
        classService.assignStageTeacher(id, stageName, req);
        return ApiResponse.success();
    }
}
