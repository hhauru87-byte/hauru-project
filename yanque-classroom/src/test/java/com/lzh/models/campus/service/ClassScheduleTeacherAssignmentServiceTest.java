package com.lzh.models.campus.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.ClassMapper;
import com.lzh.models.campus.mapper.CourseMapper;
import com.lzh.models.campus.pojo.entity.ClassEntity;
import com.lzh.models.campus.pojo.entity.ClassScheduleEntity;
import com.lzh.models.campus.pojo.vo.reqvo.ClassScheduleTeacherReq;
import com.lzh.models.campus.service.impl.ClassServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 单日课程讲师分配规则测试。 */
@ExtendWith(MockitoExtension.class)
class ClassScheduleTeacherAssignmentServiceTest {
    @Mock private ClassMapper classMapper;
    @Mock private CourseMapper courseMapper;
    @InjectMocks private ClassServiceImpl classService;

    /** 正常上课日可分配有效讲师。 */
    @Test
    void shouldAssignTeacherToClassScheduleDate() {
        LocalDate date = LocalDate.of(2026, 9, 8);
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz());
        when(classMapper.selectClassSchedules(1L)).thenReturn(List.of(schedule(date, "CLASS")));
        when(classMapper.countActiveUserRole(9L, "TEACHER")).thenReturn(1L);
        when(classMapper.assignScheduleTeacher(1L, date, 9L)).thenReturn(1);

        classService.assignScheduleTeacher(1L, date, request(9L));

        verify(classMapper).countScheduleTeacherConflict(1L, 9L, date);
        verify(classMapper).assignScheduleTeacher(1L, date, 9L);
    }

    /** 同一讲师同一天已经在其它班上课时必须拒绝。 */
    @Test
    void shouldRejectTeacherOccupiedByAnotherClassOnSameDate() {
        LocalDate date = LocalDate.of(2026, 9, 8);
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz());
        when(classMapper.selectClassSchedules(1L)).thenReturn(List.of(schedule(date, "CLASS")));
        when(classMapper.countActiveUserRole(9L, "TEACHER")).thenReturn(1L);
        when(classMapper.countScheduleTeacherConflict(1L, 9L, date)).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> classService.assignScheduleTeacher(1L, date, request(9L)));

        assertEquals(CommonCode.CLASS_TEACHER_SCHEDULE_CONFLICT.getCode(), exception.getCode());
    }

    private ClassEntity clazz() {
        ClassEntity entity = new ClassEntity();
        entity.setId(1L);
        return entity;
    }

    private ClassScheduleEntity schedule(LocalDate date, String type) {
        ClassScheduleEntity entity = new ClassScheduleEntity();
        entity.setClassId(1L);
        entity.setScheduleDate(date);
        entity.setClassType(type);
        return entity;
    }

    private ClassScheduleTeacherReq request(Long teacherId) {
        ClassScheduleTeacherReq req = new ClassScheduleTeacherReq();
        req.setTeacherId(teacherId);
        return req;
    }
}
