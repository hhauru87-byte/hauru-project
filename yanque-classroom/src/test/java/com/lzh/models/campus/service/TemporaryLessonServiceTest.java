package com.lzh.models.campus.service;

import com.lzh.models.campus.mapper.ClassMapper;
import com.lzh.models.campus.mapper.CourseMapper;
import com.lzh.models.campus.pojo.entity.ClassEntity;
import com.lzh.models.campus.pojo.entity.ClassScheduleEntity;
import com.lzh.models.campus.pojo.vo.reqvo.TemporaryLessonReq;
import com.lzh.models.campus.pojo.vo.resvo.ClassScheduleSummaryVo;
import com.lzh.models.campus.service.impl.ClassServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 临时加课对外行为测试。 */
@ExtendWith(MockitoExtension.class)
class TemporaryLessonServiceTest {
    @Mock private ClassMapper classMapper;
    @Mock private CourseMapper courseMapper;
    @InjectMocks private ClassServiceImpl classService;

    /** 临时课程占用所选日期，原当天及后续课程按规则整体顺延。 */
    @Test
    void shouldInsertTemporaryLessonAndPushOriginalCoursesBackward() {
        LocalDate lessonDate = LocalDate.of(2026, 9, 4);
        List<ClassScheduleEntity> current = List.of(
                schedule(lessonDate, "CLASS", 11L, "原第一课"),
                schedule(LocalDate.of(2026, 9, 5), "SELF_STUDY", null, "自习"),
                schedule(LocalDate.of(2026, 9, 6), "REST", null, "休息"),
                schedule(LocalDate.of(2026, 9, 7), "CLASS", 12L, "原第二课"));
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz());
        when(classMapper.selectClassSchedules(1L)).thenReturn(current);
        when(classMapper.countActiveUserRole(9L, "TEACHER")).thenReturn(1L);
        when(classMapper.selectConfigValue("teaching.schedule.rule")).thenReturn(
                "{\"classDays\":[1,2,3,4,5],\"selfStudyDays\":[6],\"restDays\":[7],\"holidayRest\":true}");
        when(classMapper.insertClassSchedules(anyList())).thenAnswer(invocation ->
                ((List<?>) invocation.getArgument(0)).size());
        when(classMapper.selectScheduleSummary(1L)).thenReturn(new ClassScheduleSummaryVo());
        TemporaryLessonReq req = new TemporaryLessonReq();
        req.setCourseContent("临时加课：项目答疑"); req.setTeacherId(9L);

        classService.addTemporaryLesson(1L, lessonDate, req);

        ArgumentCaptor<List<ClassScheduleEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(classMapper).insertClassSchedules(captor.capture());
        List<ClassScheduleEntity> rebuilt = captor.getValue();
        assertEquals(List.of("临时加课：项目答疑", "自习", "休息", "原第一课", "原第二课"),
                rebuilt.stream().map(ClassScheduleEntity::getCourseContent).toList());
        assertEquals(9L, rebuilt.get(0).getTeacherId());
        assertEquals(LocalDate.of(2026, 9, 8), rebuilt.get(4).getScheduleDate());
    }

    private ClassEntity clazz() {
        ClassEntity entity = new ClassEntity(); entity.setId(1L);
        entity.setCampusId(2L); entity.setCourseId(7L); return entity;
    }

    private ClassScheduleEntity schedule(LocalDate date, String type, Long detailId, String content) {
        ClassScheduleEntity entity = new ClassScheduleEntity(); entity.setClassId(1L);
        entity.setScheduleDate(date); entity.setClassType(type);
        entity.setCourseDetailId(detailId); entity.setCourseContent(content); return entity;
    }
}
