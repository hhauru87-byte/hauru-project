package com.lzh.models.campus.service;

import com.lzh.models.campus.pojo.vo.resvo.TeacherScheduleSlotVo;
import com.lzh.models.campus.pojo.vo.resvo.TeacherScheduleVo;

import java.time.LocalDate;
import java.util.List;

/** 跨班级教学视图业务接口。 */
public interface TeachingManagementService {
    List<TeacherScheduleVo> listTeacherSchedules(LocalDate startDate, LocalDate endDate);
    List<TeacherScheduleSlotVo> listTeacherScheduleSlots(LocalDate startDate, LocalDate endDate);
}
