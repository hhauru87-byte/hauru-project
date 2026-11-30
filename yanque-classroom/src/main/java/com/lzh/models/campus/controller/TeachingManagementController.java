package com.lzh.models.campus.controller;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.campus.pojo.vo.resvo.TeacherScheduleSlotVo;
import com.lzh.models.campus.pojo.vo.resvo.TeacherScheduleVo;
import com.lzh.models.campus.service.TeachingManagementService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** 老师视角教学课表 REST 接口。 */
@RestController
@RequestMapping("/api/teacher-schedules")
public class TeachingManagementController {
    private final TeachingManagementService teachingManagementService;

    public TeachingManagementController(TeachingManagementService teachingManagementService) {
        this.teachingManagementService = teachingManagementService;
    }

    /** 查询可分配课程槽位：GET /api/teacher-schedules/slots。 */
    @GetMapping("/slots")
    @RequirePermission(PermissionCodes.TEACHER_SCHEDULE_LIST)
    public ApiResponse<List<TeacherScheduleSlotVo>> listTeacherScheduleSlots(
            @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.success(teachingManagementService.listTeacherScheduleSlots(startDate, endDate));
    }

    /** 按日期范围查询老师课表：GET /api/teacher-schedules。 */
    @GetMapping
    @RequirePermission(PermissionCodes.TEACHER_SCHEDULE_LIST)
    public ApiResponse<List<TeacherScheduleVo>> listTeacherSchedules(
            @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.success(teachingManagementService.listTeacherSchedules(startDate, endDate));
    }
}
