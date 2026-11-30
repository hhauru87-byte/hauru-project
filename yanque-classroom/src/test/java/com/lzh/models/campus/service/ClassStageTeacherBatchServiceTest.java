package com.lzh.models.campus.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.ClassMapper;
import com.lzh.models.campus.mapper.CourseMapper;
import com.lzh.models.campus.pojo.entity.ClassEntity;
import com.lzh.models.campus.pojo.vo.reqvo.ClassStageTeacherAssignmentReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassStageTeacherBatchReq;
import com.lzh.models.campus.service.impl.ClassServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 阶段讲师批量保存的事务前置校验测试。 */
@ExtendWith(MockitoExtension.class)
class ClassStageTeacherBatchServiceTest {
    @Mock private ClassMapper classMapper;
    @Mock private CourseMapper courseMapper;
    @InjectMocks private ClassServiceImpl classService;

    /** 所有阶段校验通过后才逐阶段写入。 */
    @Test
    void shouldSaveAllStageTeachersAfterValidation() {
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz());
        when(classMapper.countClassStage(1L, "基础阶段")).thenReturn(4L);
        when(classMapper.countClassStage(1L, "项目阶段")).thenReturn(3L);
        when(classMapper.countActiveUserRole(9L, "TEACHER")).thenReturn(1L);
        when(classMapper.countActiveUserRole(10L, "TEACHER")).thenReturn(1L);
        when(classMapper.assignStageTeacher(1L, "基础阶段", 9L)).thenReturn(4);
        when(classMapper.assignStageTeacher(1L, "项目阶段", 10L)).thenReturn(3);

        classService.assignStageTeachers(1L, request(
                assignment("基础阶段", 9L), assignment("项目阶段", 10L)));

        verify(classMapper).assignStageTeacher(1L, "基础阶段", 9L);
        verify(classMapper).assignStageTeacher(1L, "项目阶段", 10L);
    }

    /** 任一阶段存在跨班日期冲突时，一条更新都不能提前执行。 */
    @Test
    void shouldNotWriteAnyStageWhenOneAssignmentConflicts() {
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz());
        when(classMapper.countClassStage(1L, "基础阶段")).thenReturn(4L);
        when(classMapper.countClassStage(1L, "项目阶段")).thenReturn(3L);
        when(classMapper.countActiveUserRole(9L, "TEACHER")).thenReturn(1L);
        when(classMapper.countActiveUserRole(10L, "TEACHER")).thenReturn(1L);
        when(classMapper.countStageTeacherConflict(1L, "基础阶段", 9L)).thenReturn(0L);
        when(classMapper.countStageTeacherConflict(1L, "项目阶段", 10L)).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> classService.assignStageTeachers(1L, request(
                        assignment("基础阶段", 9L), assignment("项目阶段", 10L))));

        assertEquals(CommonCode.CLASS_TEACHER_SCHEDULE_CONFLICT.getCode(), exception.getCode());
        verify(classMapper, never()).assignStageTeacher(anyLong(), anyString(), anyLong());
    }

    private ClassEntity clazz() {
        ClassEntity entity = new ClassEntity();
        entity.setId(1L);
        return entity;
    }

    private ClassStageTeacherAssignmentReq assignment(String stageName, Long teacherId) {
        ClassStageTeacherAssignmentReq item = new ClassStageTeacherAssignmentReq();
        item.setStageName(stageName);
        item.setTeacherId(teacherId);
        return item;
    }

    private ClassStageTeacherBatchReq request(ClassStageTeacherAssignmentReq... assignments) {
        ClassStageTeacherBatchReq req = new ClassStageTeacherBatchReq();
        req.setAssignments(List.of(assignments));
        return req;
    }
}
