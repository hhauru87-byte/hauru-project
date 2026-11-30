package com.lzh.models.campus.service.impl;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.TeachingManagementMapper;
import com.lzh.models.campus.pojo.entity.TeacherScheduleRow;
import com.lzh.models.campus.pojo.vo.resvo.TeacherScheduleDetailVo;
import com.lzh.models.campus.pojo.vo.resvo.TeacherScheduleSlotVo;
import com.lzh.models.campus.pojo.vo.resvo.TeacherScheduleVo;
import com.lzh.models.campus.service.TeachingManagementService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 老师课表查询实现。 */
@Service
public class TeachingManagementServiceImpl implements TeachingManagementService {
    private static final long MAX_RANGE_DAYS = 45;
    private final TeachingManagementMapper teachingManagementMapper;

    public TeachingManagementServiceImpl(TeachingManagementMapper teachingManagementMapper) {
        this.teachingManagementMapper = teachingManagementMapper;
    }

    /** 校验日期窗口后，把数据库行稳定聚合为老师维度。 */
    @Override
    public List<TeacherScheduleVo> listTeacherSchedules(LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);

        Map<Long, TeacherScheduleVo> grouped = new LinkedHashMap<>();
        for (TeacherScheduleRow row : teachingManagementMapper.selectTeacherScheduleRows(startDate, endDate)) {
            TeacherScheduleVo teacher = grouped.computeIfAbsent(row.getTeacherId(), id ->
                    new TeacherScheduleVo(id, row.getTeacherName(), new ArrayList<>()));
            teacher.getTeacherDetailList().add(new TeacherScheduleDetailVo(
                    row.getClassId(), row.getClassPeriod(), row.getTeachingDate(), row.getCourseContent()));
        }
        return List.copyOf(grouped.values());
    }

    /** 查询同一日期窗口内全部正常课程，供页面进行单日讲师分配。 */
    @Override
    public List<TeacherScheduleSlotVo> listTeacherScheduleSlots(LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        return teachingManagementMapper.selectTeacherScheduleSlots(startDate, endDate);
    }

    /** 查询和分配面板共用同一套 45 天边界，避免两个接口规则漂移。 */
    private void validateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "老师课表日期范围不合法");
        }
        if (ChronoUnit.DAYS.between(startDate, endDate) + 1 > MAX_RANGE_DAYS) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "老师课表最多查询45天");
        }
    }
}
